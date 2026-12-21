package com.rentix.repository;

import com.rentix.model.Car;
import com.rentix.model.CarStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CarRepository extends JpaRepository<Car, Long> {

    boolean existsByPlate(String plate);

    List<Car> findByStatus(CarStatus status);
}