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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeliveryServiceTest {

    private static final LocalDate START = LocalDate.of(2027, 1, 10);
    private static final LocalDate END = START.plusDays(3);

    private ReservationRepository reservationRepository;
    private CarRepository carRepository;
    private DeliveryService deliveryService;
    private User customer;
    private Car car;

    @BeforeEach
    void setUp() {
        reservationRepository = mock(ReservationRepository.class);
        carRepository = mock(CarRepository.class);
        deliveryService = new DeliveryService(reservationRepository, carRepository, new PriceCalculator());

        customer = new User("musteri", "x", "Müşteri Kullanıcı", "m@r.com",
                LocalDate.of(2000, 3, 15), LocalDate.of(2020, 4, 1), Role.MUSTERI);
        car = new Car("Fiat", "Egea", 2022, "34 ABC 101", CarCategory.EKONOMIK,
                Transmission.MANUEL, FuelType.DIZEL, 1200, 45000);

        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Reservation reservation(ReservationStatus status) {
        Reservation reservation = new Reservation(customer, car, START, END, false, false, 3600);
        reservation.setId(1L);
        reservation.setStatus(status);
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(reservation));
        return reservation;
    }

    @Test
    void shouldPickupCarOnStartDate() {
        reservation(ReservationStatus.REZERVE);

        Reservation result = deliveryService.pickup(1L, START);
        int pickupMileage = result.getPickupMileage();

        assertEquals(ReservationStatus.AKTIF, result.getStatus());
        assertEquals(45000, pickupMileage);
        assertEquals(CarStatus.KIRADA, car.getStatus());
        verify(carRepository).save(car);
    }

    @Test
    void shouldNotPickupBeforeStartDate() {
        reservation(ReservationStatus.REZERVE);

        assertThrows(IllegalArgumentException.class, () -> deliveryService.pickup(1L, START.minusDays(1)));
    }

    @Test
    void shouldNotPickupWhenCarIsInMaintenance() {
        reservation(ReservationStatus.REZERVE);
        car.setStatus(CarStatus.BAKIMDA);

        assertThrows(IllegalArgumentException.class, () -> deliveryService.pickup(1L, START));
    }

    @Test
    void shouldNotPickupCompletedReservation() {
        reservation(ReservationStatus.TAMAMLANDI);

        assertThrows(IllegalArgumentException.class, () -> deliveryService.pickup(1L, START));
    }

    @Test
    void shouldReturnCarOnTimeWithoutLateFee() {
        Reservation active = reservation(ReservationStatus.AKTIF);
        active.setPickupMileage(45000);
        car.setStatus(CarStatus.KIRADA);

        Reservation result = deliveryService.returnCar(1L, 45400, END);
        double lateFee = result.getLateFee();

        assertEquals(ReservationStatus.TAMAMLANDI, result.getStatus());
        assertEquals(0.0, lateFee, 0.01);
        assertEquals(45400, car.getMileage());
        assertEquals(CarStatus.MUSAIT, car.getStatus());
    }

    @Test
    void shouldChargeLateFeeForLateReturn() {
        Reservation active = reservation(ReservationStatus.AKTIF);
        active.setPickupMileage(45000);

        Reservation result = deliveryService.returnCar(1L, 45400, END.plusDays(2));
        double lateFee = result.getLateFee();

        assertEquals(3600.0, lateFee, 0.01);
    }

    @Test
    void shouldRejectReturnMileageLowerThanPickupMileage() {
        Reservation active = reservation(ReservationStatus.AKTIF);
        active.setPickupMileage(45000);

        assertThrows(IllegalArgumentException.class, () -> deliveryService.returnCar(1L, 44000, END));
    }

    @Test
    void shouldNotReturnReservationThatIsNotActive() {
        reservation(ReservationStatus.REZERVE);

        assertThrows(IllegalArgumentException.class, () -> deliveryService.returnCar(1L, 45400, END));
    }
}