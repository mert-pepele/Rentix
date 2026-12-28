package com.rentix.dto;

import com.rentix.model.ReservationStatus;

import java.util.List;
import java.util.Map;

public class ReportSummary {

    private final long totalCars;
    private final long availableCars;
    private final long rentedCars;
    private final long maintenanceCars;
    private final double occupancyRate;
    private final long totalReservations;
    private final Map<ReservationStatus, Long> reservationsByStatus;
    private final double totalRevenue;
    private final List<CarRentalCount> topCars;

    public ReportSummary(long totalCars, long availableCars, long rentedCars, long maintenanceCars,
                         double occupancyRate, long totalReservations,
                         Map<ReservationStatus, Long> reservationsByStatus,
                         double totalRevenue, List<CarRentalCount> topCars) {
        this.totalCars = totalCars;
        this.availableCars = availableCars;
        this.rentedCars = rentedCars;
        this.maintenanceCars = maintenanceCars;
        this.occupancyRate = occupancyRate;
        this.totalReservations = totalReservations;
        this.reservationsByStatus = reservationsByStatus;
        this.totalRevenue = totalRevenue;
        this.topCars = topCars;
    }

    public long getTotalCars() {
        return totalCars;
    }

    public long getAvailableCars() {
        return availableCars;
    }

    public long getRentedCars() {
        return rentedCars;
    }

    public long getMaintenanceCars() {
        return maintenanceCars;
    }

    public double getOccupancyRate() {
        return occupancyRate;
    }

    public long getTotalReservations() {
        return totalReservations;
    }

    public Map<ReservationStatus, Long> getReservationsByStatus() {
        return reservationsByStatus;
    }

    public double getTotalRevenue() {
        return totalRevenue;
    }

    public List<CarRentalCount> getTopCars() {
        return topCars;
    }
}