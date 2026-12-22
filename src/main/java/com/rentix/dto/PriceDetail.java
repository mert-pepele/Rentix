package com.rentix.dto;

public class PriceDetail {

    private final long days;
    private final double basePrice;
    private final double discountRate;
    private final double discountAmount;
    private final double extrasPrice;
    private final double totalPrice;

    public PriceDetail(long days, double basePrice, double discountRate,
                       double discountAmount, double extrasPrice, double totalPrice) {
        this.days = days;
        this.basePrice = basePrice;
        this.discountRate = discountRate;
        this.discountAmount = discountAmount;
        this.extrasPrice = extrasPrice;
        this.totalPrice = totalPrice;
    }

    public long getDays() {
        return days;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public double getDiscountRate() {
        return discountRate;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public double getExtrasPrice() {
        return extrasPrice;
    }

    public double getTotalPrice() {
        return totalPrice;
    }
}