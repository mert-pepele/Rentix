package com.rentix.dto;

public class CarRentalCount {

    private final String carName;
    private final long count;

    public CarRentalCount(String carName, long count) {
        this.carName = carName;
        this.count = count;
    }

    public String getCarName() {
        return carName;
    }

    public long getCount() {
        return count;
    }
}