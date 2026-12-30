package com.rentix.e2e;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminCarE2E extends E2ETestBase {

    @BeforeEach
    void loginAsAdmin() {
        login("admin", "admin123");
        wait.until(ExpectedConditions.urlContains("/panel"));
    }

    private void fillCarForm(String plate, String dailyPrice) {
        open("/admin/cars/new");
        type("brand", "Opel");
        type("model", "Astra");
        type("modelYear", "2024");
        type("plate", plate);
        new Select(byId("category")).selectByVisibleText("ORTA");
        new Select(byId("transmission")).selectByVisibleText("OTOMATIK");
        type("dailyPrice", dailyPrice);
        type("mileage", "12000");
        click("save-car-button");
    }

    @Test
    void adminCanAddAndDeleteCar() {
        fillCarForm("06 E2E 01", "1600");

        waitForText("cars-success", "Araç eklendi");
        assertTrue(byId("admin-cars-table").getText().contains("06 E2E 01"));

        click(By.xpath("//tr[td[text()='06 E2E 01']]//button[contains(@id, 'delete-car-')]"));
        acceptConfirm();

        waitForText("cars-success", "Araç silindi");
        assertFalse(byId("admin-cars-table").getText().contains("06 E2E 01"));
    }

    @Test
    void carFormShowsErrorForZeroPrice() {
        fillCarForm("06 E2E 02", "0");

        assertTrue(byId("car-form-error").getText().contains("Günlük fiyat"));
    }
}