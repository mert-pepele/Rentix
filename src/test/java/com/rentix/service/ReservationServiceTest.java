package com.rentix.service;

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
import com.rentix.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReservationServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 29);

    private ReservationRepository reservationRepository;
    private UserRepository userRepository;
    private ReservationService reservationService;
    private User customer;
    private Car car;

    @BeforeEach
    void setUp() {
        reservationRepository = mock(ReservationRepository.class);
        userRepository = mock(UserRepository.class);
        CarRepository carRepository = mock(CarRepository.class);
        reservationService = new ReservationService(reservationRepository, userRepository,
                carRepository, new PriceCalculator());

        customer = new User("musteri", "x", "Müşteri Kullanıcı", "m@r.com",
                LocalDate.of(2000, 3, 15), LocalDate.of(2020, 4, 1), Role.MUSTERI);
        customer.setId(3L);

        car = new Car("Fiat", "Egea", 2022, "34 ABC 101", CarCategory.EKONOMIK,
                Transmission.MANUEL, FuelType.DIZEL, 1200, 45000);
        car.setId(1L);

        when(userRepository.findByUsername("musteri")).thenReturn(Optional.of(customer));
        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Reservation existingReservation(Long id, LocalDate start, double total, ReservationStatus status) {
        Reservation reservation = new Reservation(customer, car, start, start.plusDays(3), false, false, total);
        reservation.setId(id);
        reservation.setStatus(status);
        when(reservationRepository.findById(id)).thenReturn(Optional.of(reservation));
        return reservation;
    }

    @Test
    void shouldCreateReservationWithCalculatedPrice() {
        Reservation reservation = reservationService.create("musteri", 1L,
                TODAY.plusDays(5), TODAY.plusDays(8), true, false, TODAY);

        assertEquals(4350.0, reservation.getTotalPrice(), 0.01);
        assertEquals(ReservationStatus.REZERVE, reservation.getStatus());
        assertEquals(customer, reservation.getCustomer());
    }

    @Test
    void shouldAllowReservationStartingToday() {
        Reservation reservation = reservationService.create("musteri", 1L,
                TODAY, TODAY.plusDays(2), false, false, TODAY);

        assertEquals(2400.0, reservation.getTotalPrice(), 0.01);
    }

    @Test
    void shouldRejectOverlappingReservation() {
        when(reservationRepository.countOverlapping(eq(1L), any(), any(), any())).thenReturn(1L);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> reservationService.create("musteri", 1L, TODAY.plusDays(5), TODAY.plusDays(8),
                        false, false, TODAY));

        assertEquals("Araç seçilen tarihlerde dolu.", exception.getMessage());
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void shouldRejectReservationByNonCustomer() {
        User admin = new User("admin", "x", "Admin", "a@r.com",
                LocalDate.of(1990, 1, 1), LocalDate.of(2010, 1, 1), Role.ADMIN);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));

        assertThrows(IllegalArgumentException.class,
                () -> reservationService.create("admin", 1L, TODAY.plusDays(5), TODAY.plusDays(8),
                        false, false, TODAY));
    }

    @Test
    void shouldRejectCarInMaintenance() {
        car.setStatus(CarStatus.BAKIMDA);

        assertThrows(IllegalArgumentException.class,
                () -> reservationService.create("musteri", 1L, TODAY.plusDays(5), TODAY.plusDays(8),
                        false, false, TODAY));
    }

    @Test
    void shouldRejectPastStartDate() {
        assertThrows(IllegalArgumentException.class,
                () -> reservationService.create("musteri", 1L, TODAY.minusDays(1), TODAY.plusDays(2),
                        false, false, TODAY));
    }

    @Test
    void shouldGiveFullRefundWhenCancelledTwoDaysBefore() {
        existingReservation(10L, TODAY.plusDays(2), 3600, ReservationStatus.REZERVE);

        Reservation cancelled = reservationService.cancel(10L, "musteri", TODAY);
        double refund = cancelled.getRefundAmount();

        assertEquals(ReservationStatus.IPTAL, cancelled.getStatus());
        assertEquals(3600.0, refund, 0.01);
    }

    @Test
    void shouldGiveHalfRefundWhenCancelledOneDayBefore() {
        existingReservation(10L, TODAY.plusDays(1), 3600, ReservationStatus.REZERVE);

        Reservation cancelled = reservationService.cancel(10L, "musteri", TODAY);
        double refund = cancelled.getRefundAmount();

        assertEquals(1800.0, refund, 0.01);
    }

    @Test
    void shouldNotCancelOtherCustomersReservation() {
        existingReservation(10L, TODAY.plusDays(5), 3600, ReservationStatus.REZERVE);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> reservationService.cancel(10L, "baskamusteri", TODAY));

        assertEquals("Bu rezervasyon size ait değil.", exception.getMessage());
    }

    @Test
    void shouldNotCancelActiveReservation() {
        existingReservation(10L, TODAY, 3600, ReservationStatus.AKTIF);

        assertThrows(IllegalArgumentException.class, () -> reservationService.cancel(10L, "musteri", TODAY));
    }
}