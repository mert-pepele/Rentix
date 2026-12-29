package com.rentix.service;

import com.rentix.dto.CarSearchCriteria;
import com.rentix.model.Car;
import com.rentix.model.CarCategory;
import com.rentix.model.CarStatus;
import com.rentix.model.FuelType;
import com.rentix.model.Transmission;
import com.rentix.repository.CarRepository;
import com.rentix.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CarServiceTest {

    private CarRepository carRepository;
    private ReservationRepository reservationRepository;
    private CarService carService;
    private Car egea;
    private Car corolla;
    private Car bmw;

    @BeforeEach
    void setUp() {
        carRepository = mock(CarRepository.class);
        reservationRepository = mock(ReservationRepository.class);
        carService = new CarService(carRepository, reservationRepository);

        egea = car(1L, "Fiat", "Egea", "34 ABC 101", CarCategory.EKONOMIK, 1200, CarStatus.MUSAIT);
        corolla = car(2L, "Toyota", "Corolla", "34 ABC 103", CarCategory.ORTA, 1900, CarStatus.MUSAIT);
        bmw = car(3L, "BMW", "520i", "34 ABC 106", CarCategory.LUKS, 4500, CarStatus.BAKIMDA);

        when(carRepository.findAll(any(Sort.class))).thenReturn(List.of(egea, corolla, bmw));
    }

    private Car car(Long id, String brand, String model, String plate, CarCategory category,
                    double price, CarStatus status) {
        Car car = new Car(brand, model, 2023, plate, category, Transmission.OTOMATIK, FuelType.BENZIN, price, 10000);
        car.setId(id);
        car.setStatus(status);
        return car;
    }

    @Test
    void shouldReturnAllCarsWhenCriteriaIsEmpty() {
        assertEquals(3, carService.search(new CarSearchCriteria()).size());
    }

    @Test
    void shouldSearchByBrandIgnoringCase() {
        CarSearchCriteria criteria = new CarSearchCriteria();
        criteria.setKeyword("toYOTA");

        List<Car> result = carService.search(criteria);

        assertEquals(1, result.size());
        assertEquals("Corolla", result.get(0).getModel());
    }

    @Test
    void shouldSearchByModelName() {
        CarSearchCriteria criteria = new CarSearchCriteria();
        criteria.setKeyword("egea");

        assertEquals(List.of(egea), carService.search(criteria));
    }

    @Test
    void shouldFilterByCategory() {
        CarSearchCriteria criteria = new CarSearchCriteria();
        criteria.setCategory(CarCategory.LUKS);

        assertEquals(List.of(bmw), carService.search(criteria));
    }

    @Test
    void shouldFilterOnlyAvailableCars() {
        CarSearchCriteria criteria = new CarSearchCriteria();
        criteria.setOnlyAvailable(true);

        assertEquals(List.of(egea, corolla), carService.search(criteria));
    }

    @Test
    void shouldFilterByPriceRange() {
        CarSearchCriteria criteria = new CarSearchCriteria();
        criteria.setMinPrice(1000.0);
        criteria.setMaxPrice(2000.0);

        assertEquals(List.of(egea, corolla), carService.search(criteria));
    }

    @Test
    void shouldRejectMinPriceGreaterThanMaxPrice() {
        CarSearchCriteria criteria = new CarSearchCriteria();
        criteria.setMinPrice(3000.0);
        criteria.setMaxPrice(1000.0);

        assertThrows(IllegalArgumentException.class, () -> carService.search(criteria));
    }

    @Test
    void shouldRejectNegativePrice() {
        CarSearchCriteria criteria = new CarSearchCriteria();
        criteria.setMinPrice(-5.0);

        assertThrows(IllegalArgumentException.class, () -> carService.search(criteria));
    }

    @Test
    void shouldSaveNewCarWithNormalizedPlate() {
        when(carRepository.save(any(Car.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Car clio = new Car("Renault", "Clio", 2024, " 06 xyz 42 ", CarCategory.EKONOMIK,
                Transmission.MANUEL, FuelType.BENZIN, 1400, 0);

        Car saved = carService.create(clio);

        assertEquals("06 XYZ 42", saved.getPlate());
        assertEquals(CarStatus.MUSAIT, saved.getStatus());
    }

    @Test
    void shouldRejectDuplicatePlateIgnoringCaseAndSpaces() {
        when(carRepository.existsByPlate("34 ABC 101")).thenReturn(true);
        Car copy = new Car("Fiat", "Egea", 2023, " 34 abc 101 ", CarCategory.EKONOMIK,
                Transmission.MANUEL, FuelType.DIZEL, 1200, 0);

        assertThrows(IllegalArgumentException.class, () -> carService.create(copy));
        verify(carRepository, never()).save(any(Car.class));
    }

    @Test
    void shouldRejectModelYearBefore2000() {
        Car old = new Car("Tofaş", "Şahin", 1999, "35 TS 001", CarCategory.EKONOMIK,
                Transmission.MANUEL, FuelType.BENZIN, 500, 300000);

        assertThrows(IllegalArgumentException.class, () -> carService.create(old));
    }

    @Test
    void shouldRejectZeroDailyPrice() {
        Car free = new Car("Fiat", "Linea", 2020, "35 FL 002", CarCategory.EKONOMIK,
                Transmission.MANUEL, FuelType.DIZEL, 0, 50000);

        assertThrows(IllegalArgumentException.class, () -> carService.create(free));
    }

    @Test
    void shouldNotDeleteRentedCar() {
        egea.setStatus(CarStatus.KIRADA);
        when(carRepository.findById(1L)).thenReturn(Optional.of(egea));

        assertThrows(IllegalArgumentException.class, () -> carService.delete(1L));
        verify(carRepository, never()).delete(any(Car.class));
    }

    @Test
    void shouldNotDeleteCarWithReservations() {
        when(carRepository.findById(1L)).thenReturn(Optional.of(egea));
        when(reservationRepository.existsByCarId(1L)).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> carService.delete(1L));
        verify(carRepository, never()).delete(any(Car.class));
    }

    @Test
    void shouldDeleteCarWithoutReservations() {
        when(carRepository.findById(1L)).thenReturn(Optional.of(egea));

        carService.delete(1L);

        verify(carRepository).delete(egea);
    }
}