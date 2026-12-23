package com.rentix.service;

import com.rentix.dto.CarSearchCriteria;
import com.rentix.model.Car;
import com.rentix.model.CarStatus;
import com.rentix.repository.CarRepository;
import com.rentix.repository.ReservationRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Year;
import java.util.List;
import java.util.Locale;

@Service
public class CarService {

    public static final int MIN_YEAR = 2000;

    private final CarRepository carRepository;
    private final ReservationRepository reservationRepository;

    public CarService(CarRepository carRepository, ReservationRepository reservationRepository) {
        this.carRepository = carRepository;
        this.reservationRepository = reservationRepository;
    }

    public List<Car> findAll() {
        return carRepository.findAll(Sort.by("id"));
    }

    public Car findById(Long id) {
        return carRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Araç bulunamadı: " + id));
    }

    public List<Car> search(CarSearchCriteria criteria) {
        Double minPrice = criteria.getMinPrice();
        Double maxPrice = criteria.getMaxPrice();

        if ((minPrice != null && minPrice < 0) || (maxPrice != null && maxPrice < 0)) {
            throw new IllegalArgumentException("Fiyat negatif olamaz.");
        }

        if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
            throw new IllegalArgumentException("En düşük fiyat en yüksek fiyattan büyük olamaz.");
        }

        return findAll().stream()
                .filter(car -> matchesKeyword(car, criteria.getKeyword()))
                .filter(car -> criteria.getCategory() == null || car.getCategory() == criteria.getCategory())
                .filter(car -> criteria.getTransmission() == null || car.getTransmission() == criteria.getTransmission())
                .filter(car -> criteria.getFuelType() == null || car.getFuelType() == criteria.getFuelType())
                .filter(car -> minPrice == null || car.getDailyPrice() >= minPrice)
                .filter(car -> maxPrice == null || car.getDailyPrice() <= maxPrice)
                .filter(car -> !criteria.isOnlyAvailable() || car.getStatus() == CarStatus.MUSAIT)
                .toList();
    }

    public Car create(Car car) {
        validate(car);

        String plate = normalizePlate(car.getPlate());
        if (carRepository.existsByPlate(plate)) {
            throw new IllegalArgumentException("Bu plakaya sahip bir araç zaten var.");
        }

        car.setPlate(plate);
        car.setBrand(car.getBrand().trim());
        car.setModel(car.getModel().trim());
        if (car.getStatus() == null) {
            car.setStatus(CarStatus.MUSAIT);
        }

        return carRepository.save(car);
    }

    public Car update(Long id, Car form) {
        Car car = findById(id);
        validate(form);

        String plate = normalizePlate(form.getPlate());
        if (!car.getPlate().equals(plate) && carRepository.existsByPlate(plate)) {
            throw new IllegalArgumentException("Bu plakaya sahip bir araç zaten var.");
        }

        car.setBrand(form.getBrand().trim());
        car.setModel(form.getModel().trim());
        car.setModelYear(form.getModelYear());
        car.setPlate(plate);
        car.setCategory(form.getCategory());
        car.setTransmission(form.getTransmission());
        car.setFuelType(form.getFuelType());
        car.setDailyPrice(form.getDailyPrice());
        car.setMileage(form.getMileage());
        if (form.getStatus() != null) {
            car.setStatus(form.getStatus());
        }

        return carRepository.save(car);
    }

    public void delete(Long id) {
        Car car = findById(id);

        if (car.getStatus() == CarStatus.KIRADA) {
            throw new IllegalArgumentException("Kirada olan bir araç silinemez.");
        }

        if (reservationRepository.existsByCarId(id)) {
            throw new IllegalArgumentException("Rezervasyonu olan bir araç silinemez.");
        }

        carRepository.delete(car);
    }

    private boolean matchesKeyword(Car car, String keyword) {
        if (isBlank(keyword)) {
            return true;
        }

        String text = keyword.trim().toLowerCase(Locale.ROOT);
        return car.getBrand().toLowerCase(Locale.ROOT).contains(text)
                || car.getModel().toLowerCase(Locale.ROOT).contains(text);
    }

    private void validate(Car car) {
        if (isBlank(car.getBrand()) || isBlank(car.getModel()) || isBlank(car.getPlate())) {
            throw new IllegalArgumentException("Marka, model ve plaka boş olamaz.");
        }

        if (car.getCategory() == null || car.getTransmission() == null || car.getFuelType() == null) {
            throw new IllegalArgumentException("Kategori, vites ve yakıt tipi seçilmelidir.");
        }

        int maxYear = Year.now().getValue() + 1;
        if (car.getModelYear() < MIN_YEAR || car.getModelYear() > maxYear) {
            throw new IllegalArgumentException("Model yılı " + MIN_YEAR + " ile " + maxYear + " arasında olmalı.");
        }

        if (car.getDailyPrice() <= 0) {
            throw new IllegalArgumentException("Günlük fiyat 0'dan büyük olmalı.");
        }

        if (car.getMileage() < 0) {
            throw new IllegalArgumentException("Kilometre negatif olamaz.");
        }
    }

    private String normalizePlate(String plate) {
        return plate.trim().toUpperCase(Locale.ROOT);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}