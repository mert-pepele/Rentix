package com.rentix.service;

import com.rentix.dto.PriceDetail;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Component
public class PriceCalculator {

    public static final int MAX_DAYS = 30;
    public static final double INSURANCE_PER_DAY = 250;
    public static final double CHILD_SEAT_PER_DAY = 100;
    public static final double LATE_FEE_RATE = 1.5;

    public long calculateDays(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Başlangıç ve bitiş tarihi seçilmelidir.");
        }

        long days = ChronoUnit.DAYS.between(startDate, endDate);

        if (days < 1) {
            throw new IllegalArgumentException("Bitiş tarihi başlangıç tarihinden sonra olmalı.");
        }

        if (days > MAX_DAYS) {
            throw new IllegalArgumentException("En fazla " + MAX_DAYS + " günlük kiralama yapılabilir.");
        }

        return days;
    }

    public double discountRate(long days) {
        if (days >= 14) {
            return 0.15;
        }
        if (days >= 7) {
            return 0.10;
        }
        return 0;
    }

    public PriceDetail calculate(double dailyPrice, LocalDate startDate, LocalDate endDate,
                                 boolean fullInsurance, boolean childSeat) {
        if (dailyPrice <= 0) {
            throw new IllegalArgumentException("Günlük fiyat 0'dan büyük olmalı.");
        }

        long days = calculateDays(startDate, endDate);

        double basePrice = dailyPrice * days;
        double rate = discountRate(days);
        double discountAmount = round(basePrice * rate);

        double extrasPerDay = 0;
        if (fullInsurance) {
            extrasPerDay += INSURANCE_PER_DAY;
        }
        if (childSeat) {
            extrasPerDay += CHILD_SEAT_PER_DAY;
        }
        double extrasPrice = extrasPerDay * days;

        double totalPrice = round(basePrice - discountAmount + extrasPrice);

        return new PriceDetail(days, round(basePrice), rate, discountAmount, extrasPrice, totalPrice);
    }

    public long calculateLateDays(LocalDate endDate, LocalDate returnDate) {
        long lateDays = ChronoUnit.DAYS.between(endDate, returnDate);
        return Math.max(lateDays, 0);
    }

    public double calculateLateFee(double dailyPrice, LocalDate endDate, LocalDate returnDate) {
        long lateDays = calculateLateDays(endDate, returnDate);
        return round(dailyPrice * lateDays * LATE_FEE_RATE);
    }

    private double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}