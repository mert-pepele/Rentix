package com.rentix.integration;

import com.rentix.model.Car;
import com.rentix.model.CarCategory;
import com.rentix.model.FuelType;
import com.rentix.model.Reservation;
import com.rentix.model.ReservationStatus;
import com.rentix.model.Role;
import com.rentix.model.Transmission;
import com.rentix.model.User;
import com.rentix.repository.CarRepository;
import com.rentix.repository.ReservationRepository;
import com.rentix.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReservationWebIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CarRepository carRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    private Car car;
    private Reservation reservation;
    private LocalDate reservationStart;

    @BeforeEach
    void setUp() {
        User owner = userRepository.findByUsername("musteri").orElseThrow();
        userRepository.save(new User("musteri2", "x", "İkinci Müşteri", "m2@rentix.com",
                LocalDate.of(1998, 1, 1), LocalDate.of(2018, 1, 1), Role.MUSTERI));

        car = carRepository.save(new Car("Test", "Araba", 2024, "99 IT 003", CarCategory.EKONOMIK,
                Transmission.MANUEL, FuelType.BENZIN, 1000, 5000));

        reservationStart = LocalDate.now().plusDays(10);
        reservation = reservationRepository.save(new Reservation(owner, car, reservationStart,
                reservationStart.plusDays(3), false, false, 3000));
    }

    @Test
    @WithMockUser(username = "musteri", roles = "MUSTERI")
    void customerCanCreateReservationFromWebForm() throws Exception {
        LocalDate start = LocalDate.now().plusDays(20);

        mockMvc.perform(post("/rezervasyon").with(csrf())
                        .param("carId", car.getId().toString())
                        .param("startDate", start.toString())
                        .param("endDate", start.plusDays(2).toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rezervasyon/listem"));

        assertEquals(2, reservationRepository.findByCustomerUsernameOrderByStartDateDesc("musteri").size());
    }

    @Test
    @WithMockUser(username = "musteri", roles = "MUSTERI")
    void overlappingReservationFromWebFormShowsError() throws Exception {
        mockMvc.perform(post("/rezervasyon").with(csrf())
                        .param("carId", car.getId().toString())
                        .param("startDate", reservationStart.plusDays(1).toString())
                        .param("endDate", reservationStart.plusDays(2).toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("reservationError", "Araç seçilen tarihlerde dolu."));
    }

    @Test
    void carDetailWithPastDateShowsError() throws Exception {
        LocalDate today = LocalDate.now();

        mockMvc.perform(get("/araclar/" + car.getId())
                        .param("startDate", today.minusDays(2).toString())
                        .param("endDate", today.plusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("price"))
                .andExpect(content().string(containsString("Geçmiş bir tarih için rezervasyon yapılamaz.")));
    }

    @Test
    void carDetailWithFutureDateShowsPrice() throws Exception {
        LocalDate today = LocalDate.now();

        mockMvc.perform(get("/araclar/" + car.getId())
                        .param("startDate", today.plusDays(1).toString())
                        .param("endDate", today.plusDays(3).toString()))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("price"))
                .andExpect(content().string(not(containsString("Geçmiş bir tarih için rezervasyon yapılamaz."))));
    }

    @Test
    @WithMockUser(username = "musteri", roles = "MUSTERI")
    void customerSeesOwnReservations() throws Exception {
        mockMvc.perform(get("/rezervasyon/listem"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Test Araba")));
    }

    @Test
    @WithMockUser(username = "musteri2", roles = "MUSTERI")
    void customerCannotCancelSomeoneElsesReservation() throws Exception {
        mockMvc.perform(post("/rezervasyon/" + reservation.getId() + "/iptal").with(csrf()))
                .andExpect(redirectedUrl("/rezervasyon/listem"))
                .andExpect(flash().attribute("error", "Bu rezervasyon size ait değil."));

        assertEquals(ReservationStatus.REZERVE,
                reservationRepository.findById(reservation.getId()).orElseThrow().getStatus());
    }

    @Test
    @WithMockUser(username = "musteri", roles = "MUSTERI")
    void ownerCanCancelReservationWithFullRefund() throws Exception {
        mockMvc.perform(post("/rezervasyon/" + reservation.getId() + "/iptal").with(csrf()))
                .andExpect(redirectedUrl("/rezervasyon/listem"));

        Reservation cancelled = reservationRepository.findById(reservation.getId()).orElseThrow();
        double refund = cancelled.getRefundAmount();

        assertEquals(ReservationStatus.IPTAL, cancelled.getStatus());
        assertEquals(3000.0, refund, 0.01);
    }
}