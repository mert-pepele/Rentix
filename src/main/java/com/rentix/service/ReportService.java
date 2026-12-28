package com.rentix.service;

import com.rentix.dto.CarRentalCount;
import com.rentix.dto.ReportSummary;
import com.rentix.model.Car;
import com.rentix.model.CarStatus;
import com.rentix.model.Reservation;
import com.rentix.model.ReservationStatus;
import com.rentix.repository.CarRepository;
import com.rentix.repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final CarRepository carRepository;
    private final ReservationRepository reservationRepository;

    public ReportService(CarRepository carRepository, ReservationRepository reservationRepository) {
        this.carRepository = carRepository;
        this.reservationRepository = reservationRepository;
    }

    public ReportSummary createSummary() {
        List<Car> cars = carRepository.findAll();
        List<Reservation> reservations = reservationRepository.findAll();

        long totalCars = cars.size();
        long availableCars = countCars(cars, CarStatus.MUSAIT);
        long rentedCars = countCars(cars, CarStatus.KIRADA);
        long maintenanceCars = countCars(cars, CarStatus.BAKIMDA);

        double occupancyRate = 0;
        if (totalCars > 0) {
            occupancyRate = round(rentedCars * 100.0 / totalCars);
        }

        Map<ReservationStatus, Long> byStatus = new EnumMap<>(ReservationStatus.class);
        for (ReservationStatus status : ReservationStatus.values()) {
            byStatus.put(status, reservations.stream().filter(r -> r.getStatus() == status).count());
        }

        double totalRevenue = round(reservations.stream().mapToDouble(this::calculateRevenue).sum());

        List<CarRentalCount> topCars = reservations.stream()
                .filter(r -> r.getStatus() != ReservationStatus.IPTAL)
                .collect(Collectors.groupingBy(this::carName, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(3)
                .map(e -> new CarRentalCount(e.getKey(), e.getValue()))
                .toList();

        return new ReportSummary(totalCars, availableCars, rentedCars, maintenanceCars, occupancyRate,
                reservations.size(), byStatus, totalRevenue, topCars);
    }

    public double calculateRevenue(Reservation reservation) {
        if (reservation.getStatus() == ReservationStatus.TAMAMLANDI) {
            double lateFee = reservation.getLateFee() == null ? 0 : reservation.getLateFee();
            return reservation.getTotalPrice() + lateFee;
        }

        if (reservation.getStatus() == ReservationStatus.IPTAL) {
            double refund = reservation.getRefundAmount() == null ? 0 : reservation.getRefundAmount();
            return reservation.getTotalPrice() - refund;
        }

        return 0;
    }

    private long countCars(List<Car> cars, CarStatus status) {
        return cars.stream().filter(c -> c.getStatus() == status).count();
    }

    private String carName(Reservation reservation) {
        Car car = reservation.getCar();
        return car.getBrand() + " " + car.getModel() + " (" + car.getPlate() + ")";
    }

    private double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}