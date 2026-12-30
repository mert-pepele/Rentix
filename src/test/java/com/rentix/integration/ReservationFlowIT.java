package com.rentix.integration;

import com.rentix.model.Car;
import com.rentix.model.CarCategory;
import com.rentix.model.CarStatus;
import com.rentix.model.FuelType;
import com.rentix.model.Reservation;
import com.rentix.model.ReservationStatus;
import com.rentix.model.Transmission;
import com.rentix.repository.CarRepository;
import com.rentix.repository.ReservationRepository;
import com.rentix.service.DeliveryService;
import com.rentix.service.ReportService;
import com.rentix.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReservationFlowIT {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 5);
    private static final LocalDate START = LocalDate.of(2027, 1, 10);
    private static final LocalDate END = LocalDate.of(2027, 1, 13);

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private DeliveryService deliveryService;

    @Autowired
    private ReportService reportService;

    @Autowired
    private CarRepository carRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    private Car car;

    @BeforeEach
    void setUp() {
        car = carRepository.save(new Car("Test", "Araba", 2024, "99 IT 002", CarCategory.EKONOMIK,
                Transmission.MANUEL, FuelType.BENZIN, 1000, 5000));
    }

    @Test
    void shouldCompleteFullRentalFlowWithLateReturn() {
        Reservation reservation = reservationService.create("musteri", car.getId(), START, END,
                false, false, TODAY);
        assertEquals(ReservationStatus.REZERVE, reservation.getStatus());
        assertEquals(3000.0, reservation.getTotalPrice(), 0.01);

        deliveryService.pickup(reservation.getId(), START);
        assertEquals(CarStatus.KIRADA, carRepository.findById(car.getId()).orElseThrow().getStatus());

        Reservation returned = deliveryService.returnCar(reservation.getId(), 5600, END.plusDays(2));
        double lateFee = returned.getLateFee();
        Car carAfterReturn = carRepository.findById(car.getId()).orElseThrow();

        assertEquals(ReservationStatus.TAMAMLANDI, returned.getStatus());
        assertEquals(3000.0, lateFee, 0.01);
        assertEquals(CarStatus.MUSAIT, carAfterReturn.getStatus());
        assertEquals(5600, carAfterReturn.getMileage());
    }

    @Test
    void shouldRejectSecondReservationForOverlappingDates() {
        reservationService.create("musteri", car.getId(), START, END, false, false, TODAY);

        assertThrows(IllegalArgumentException.class,
                () -> reservationService.create("musteri", car.getId(), START.plusDays(1), END.plusDays(1),
                        false, false, TODAY));
    }

    @Test
    void shouldFreeDatesAfterCancellation() {
        Reservation first = reservationService.create("musteri", car.getId(), START, END, false, false, TODAY);
        reservationService.cancel(first.getId(), "musteri", TODAY);

        Reservation second = reservationService.create("musteri", car.getId(), START, END, false, false, TODAY);

        assertEquals(ReservationStatus.REZERVE, second.getStatus());
        assertEquals(ReservationStatus.IPTAL,
                reservationRepository.findById(first.getId()).orElseThrow().getStatus());
    }

    @Test
    void shouldAddCompletedRentalToReportRevenue() {
        double revenueBefore = reportService.createSummary().getTotalRevenue();

        Reservation reservation = reservationService.create("musteri", car.getId(), START, END,
                false, false, TODAY);
        deliveryService.pickup(reservation.getId(), START);
        deliveryService.returnCar(reservation.getId(), 5300, END);

        double revenueAfter = reportService.createSummary().getTotalRevenue();

        assertEquals(3000.0, revenueAfter - revenueBefore, 0.01);
    }
}