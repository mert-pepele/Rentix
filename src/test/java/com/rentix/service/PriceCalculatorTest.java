package com.rentix.service;

import com.rentix.dto.PriceDetail;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PriceCalculatorTest {

    private static final LocalDate START = LocalDate.of(2027, 1, 10);

    private PriceCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new PriceCalculator();
    }

    @Test
    void shouldCalculateDaysBetweenDates() {
        assertEquals(3, calculator.calculateDays(START, START.plusDays(3)));
    }

    @Test
    void shouldRejectSameStartAndEndDate() {
        assertThrows(IllegalArgumentException.class, () -> calculator.calculateDays(START, START));
    }

    @Test
    void shouldRejectEndDateBeforeStartDate() {
        assertThrows(IllegalArgumentException.class, () -> calculator.calculateDays(START, START.minusDays(1)));
    }

    @Test
    void shouldRejectMissingDates() {
        assertThrows(IllegalArgumentException.class, () -> calculator.calculateDays(null, START));
    }

    @Test
    void shouldAllowMaximumThirtyDays() {
        assertEquals(30, calculator.calculateDays(START, START.plusDays(30)));
    }

    @Test
    void shouldRejectMoreThanThirtyDays() {
        assertThrows(IllegalArgumentException.class, () -> calculator.calculateDays(START, START.plusDays(31)));
    }

    @ParameterizedTest
    @CsvSource({"1, 0.0", "6, 0.0", "7, 0.10", "13, 0.10", "14, 0.15", "30, 0.15"})
    void shouldApplyDiscountByDayCount(long days, double expectedRate) {
        assertEquals(expectedRate, calculator.discountRate(days), 0.0001);
    }

    @Test
    void shouldCalculatePriceWithoutDiscount() {
        PriceDetail detail = calculator.calculate(1200, START, START.plusDays(3), false, false);

        assertEquals(3, detail.getDays());
        assertEquals(3600.0, detail.getBasePrice(), 0.01);
        assertEquals(0.0, detail.getDiscountAmount(), 0.01);
        assertEquals(3600.0, detail.getTotalPrice(), 0.01);
    }

    @Test
    void shouldApplyTenPercentDiscountForSevenDays() {
        PriceDetail detail = calculator.calculate(1200, START, START.plusDays(7), false, false);

        assertEquals(8400.0, detail.getBasePrice(), 0.01);
        assertEquals(840.0, detail.getDiscountAmount(), 0.01);
        assertEquals(7560.0, detail.getTotalPrice(), 0.01);
    }

    @Test
    void shouldApplyFifteenPercentDiscountForFourteenDays() {
        PriceDetail detail = calculator.calculate(1200, START, START.plusDays(14), false, false);

        assertEquals(16800.0, detail.getBasePrice(), 0.01);
        assertEquals(2520.0, detail.getDiscountAmount(), 0.01);
        assertEquals(14280.0, detail.getTotalPrice(), 0.01);
    }

    @Test
    void shouldAddInsuranceAndChildSeat() {
        PriceDetail detail = calculator.calculate(1200, START, START.plusDays(3), true, true);

        assertEquals(1050.0, detail.getExtrasPrice(), 0.01);
        assertEquals(4650.0, detail.getTotalPrice(), 0.01);
    }

    @Test
    void shouldNotApplyDiscountToExtras() {
        PriceDetail detail = calculator.calculate(1200, START, START.plusDays(7), true, false);

        assertEquals(840.0, detail.getDiscountAmount(), 0.01);
        assertEquals(1750.0, detail.getExtrasPrice(), 0.01);
        assertEquals(9310.0, detail.getTotalPrice(), 0.01);
    }

    @Test
    void shouldRejectZeroDailyPrice() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(0, START, START.plusDays(3), false, false));
    }

    @Test
    void shouldNotChargeLateFeeWhenReturnedOnTime() {
        assertEquals(0.0, calculator.calculateLateFee(1200, START, START), 0.01);
    }

    @Test
    void shouldNotChargeLateFeeWhenReturnedEarly() {
        assertEquals(0.0, calculator.calculateLateFee(1200, START, START.minusDays(1)), 0.01);
    }

    @Test
    void shouldChargeLateFeeForEachLateDay() {
        assertEquals(2, calculator.calculateLateDays(START, START.plusDays(2)));
        assertEquals(3600.0, calculator.calculateLateFee(1200, START, START.plusDays(2)), 0.01);
    }
}