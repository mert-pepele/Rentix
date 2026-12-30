package com.rentix.integration;

import com.rentix.model.Car;
import com.rentix.model.CarCategory;
import com.rentix.model.FuelType;
import com.rentix.model.Reservation;
import com.rentix.model.ReservationStatus;
import com.rentix.model.Transmission;
import com.rentix.model.User;
import com.rentix.repository.CarRepository;
import com.rentix.repository.ReservationRepository;
import com.rentix.repository.UserRepository;
import com.rentix.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReservationRepositoryIT {

    private static final LocalDate START = LocalDate.of(2027, 1, 10);
    private static final LocalDate END = LocalDate.of(2027, 1, 15);

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private CarRepository carRepository;

    @Autowired
    private UserRepository userRepository;

    private User customer;
    private Car car;
    private Reservation existing;

    @BeforeEach
    void setUp() {
        customer = userRepository.findByUsername("musteri").orElseThrow();
        car = carRepository.save(new Car("Test", "Araba", 2024, "99 IT 001", CarCategory.EKONOMIK,
                Transmission.MANUEL, FuelType.BENZIN, 1000, 5000));
        existing = reservationRepository.save(new Reservation(customer, car, START, END, false, false, 5000));
    }

    private long overlaps(LocalDate start, LocalDate end) {
        return reservationRepository.countOverlapping(car.getId(), start, end, ReservationService.ACTIVE_STATUSES);
    }

    @Test
    void shouldFindOverlapWhenNewReservationStartsInside() {
        assertEquals(1, overlaps(START.plusDays(2), END.plusDays(3)));
    }

    @Test
    void shouldFindOverlapWhenNewReservationEndsInside() {
        assertEquals(1, overlaps(START.minusDays(2), START.plusDays(1)));
    }

    @Test
    void shouldFindOverlapWhenNewReservationCoversExisting() {
        assertEquals(1, overlaps(START.minusDays(1), END.plusDays(1)));
    }

    @Test
    void shouldAllowReservationStartingOnEndDate() {
        assertEquals(0, overlaps(END, END.plusDays(5)));
    }

    @Test
    void shouldAllowReservationEndingOnStartDate() {
        assertEquals(0, overlaps(START.minusDays(5), START));
    }

    @Test
    void shouldIgnoreCancelledReservations() {
        existing.setStatus(ReservationStatus.IPTAL);
        reservationRepository.save(existing);

        assertEquals(0, overlaps(START, END));
    }

    @Test
    void shouldNotCountReservationsOfOtherCars() {
        Car otherCar = carRepository.save(new Car("Test", "Diger", 2024, "99 IT 009", CarCategory.EKONOMIK,
                Transmission.MANUEL, FuelType.BENZIN, 1000, 5000));

        assertEquals(0, reservationRepository.countOverlapping(otherCar.getId(), START, END,
                ReservationService.ACTIVE_STATUSES));
    }

    @Test
    void shouldListCustomerReservationsNewestFirst() {
        Reservation later = reservationRepository.save(new Reservation(customer, car,
                START.plusMonths(1), END.plusMonths(1), false, false, 5000));

        List<Reservation> list = reservationRepository.findByCustomerUsernameOrderByStartDateDesc("musteri");

        assertEquals(2, list.size());
        assertEquals(later.getId(), list.get(0).getId());
    }

    @Test
    void shouldDetectCarWithReservations() {
        assertTrue(reservationRepository.existsByCarId(car.getId()));
    }
}