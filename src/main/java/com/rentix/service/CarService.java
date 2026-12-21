package com.rentix.service;

import com.rentix.model.Car;
import com.rentix.model.CarStatus;
import com.rentix.repository.CarRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Year;
import java.util.List;
import java.util.Locale;

@Service
public class CarService {

    public static final int MIN_YEAR = 2000;

    private final CarRepository carRepository;

    public CarService(CarRepository carRepository) {
        this.carRepository = carRepository;
    }

    public List<Car> findAll() {
        return carRepository.findAll(Sort.by("id"));
    }

    public Car findById(Long id) {
        return carRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Araç bulunamadı: " + id));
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

        carRepository.delete(car);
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