package com.rentix.service;

import com.rentix.dto.ReportSummary;
import com.rentix.model.Car;
import com.rentix.model.CarCategory;
import com.rentix.model.CarStatus;
import com.rentix.model.FuelType;
import com.rentix.model.Reservation;
import com.rentix.model.ReservationStatus;
import com.rentix.model.Role;
import com.rentix.model.Transmission;
import com.rentix.model.User;
import com.rentix.repository.CarRepository;
import com.rentix.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportServiceTest {

    private CarRepository carRepository;
    private ReservationRepository reservationRepository;
    private ReportService reportService;
    private User customer;
    private Car egea;
    private Car corolla;
    private Car clio;
    private Car bmw;

    @BeforeEach
    void setUp() {
        carRepository = mock(CarRepository.class);
        reservationRepository = mock(ReservationRepository.class);
        reportService = new ReportService(carRepository, reservationRepository);

        customer = new User("musteri", "x", "Müşteri", "m@r.com",
                LocalDate.of(2000, 1, 1), LocalDate.of(2020, 1, 1), Role.MUSTERI);
        egea = car("Fiat", "Egea", "34 ABC 101", CarStatus.MUSAIT);
        corolla = car("Toyota", "Corolla", "34 ABC 103", CarStatus.MUSAIT);
        clio = car("Renault", "Clio", "34 ABC 102", CarStatus.KIRADA);
        bmw = car("BMW", "520i", "34 ABC 106", CarStatus.BAKIMDA);
    }

    private Car car(String brand, String model, String plate, CarStatus status) {
        Car car = new Car(brand, model, 2023, plate, CarCategory.ORTA, Transmission.OTOMATIK,
                FuelType.BENZIN, 1000, 10000);
        car.setStatus(status);
        return car;
    }

    private Reservation reservation(Car car, double total, ReservationStatus status) {
        LocalDate start = LocalDate.of(2027, 1, 10);
        Reservation reservation = new Reservation(customer, car, start, start.plusDays(3), false, false, total);
        reservation.setStatus(status);
        return reservation;
    }

    @Test
    void shouldCountCompletedReservationWithLateFee() {
        Reservation completed = reservation(egea, 3600, ReservationStatus.TAMAMLANDI);
        completed.setLateFee(1800.0);

        assertEquals(5400.0, reportService.calculateRevenue(completed), 0.01);
    }

    @Test
    void shouldCountOnlyKeptPartOfCancelledReservation() {
        Reservation cancelled = reservation(egea, 3600, ReservationStatus.IPTAL);
        cancelled.setRefundAmount(1800.0);

        assertEquals(1800.0, reportService.calculateRevenue(cancelled), 0.01);
    }

    @Test
    void shouldNotCountReservedReservationAsRevenue() {
        Reservation reserved = reservation(egea, 3600, ReservationStatus.REZERVE);

        assertEquals(0.0, reportService.calculateRevenue(reserved), 0.01);
    }

    @Test
    void shouldCreateSummary() {
        Reservation completed = reservation(egea, 3600, ReservationStatus.TAMAMLANDI);
        Reservation reserved = reservation(egea, 2400, ReservationStatus.REZERVE);
        Reservation cancelled = reservation(corolla, 4000, ReservationStatus.IPTAL);
        cancelled.setRefundAmount(4000.0);
        Reservation active = reservation(clio, 1000, ReservationStatus.AKTIF);

        when(carRepository.findAll()).thenReturn(List.of(egea, corolla, clio, bmw));
        when(reservationRepository.findAll()).thenReturn(List.of(completed, reserved, cancelled, active));

        ReportSummary summary = reportService.createSummary();
        long cancelledCount = summary.getReservationsByStatus().get(ReservationStatus.IPTAL);

        assertEquals(4, summary.getTotalCars());
        assertEquals(2, summary.getAvailableCars());
        assertEquals(1, summary.getRentedCars());
        assertEquals(1, summary.getMaintenanceCars());
        assertEquals(25.0, summary.getOccupancyRate(), 0.01);
        assertEquals(4, summary.getTotalReservations());
        assertEquals(1, cancelledCount);
        assertEquals(3600.0, summary.getTotalRevenue(), 0.01);
        assertEquals(2, summary.getTopCars().size());
        assertEquals("Fiat Egea (34 ABC 101)", summary.getTopCars().get(0).getCarName());
        assertEquals(2, summary.getTopCars().get(0).getCount());
    }
}