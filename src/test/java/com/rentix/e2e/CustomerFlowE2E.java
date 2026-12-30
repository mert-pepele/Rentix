package com.rentix.e2e;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerFlowE2E extends E2ETestBase {

    private void fillRegisterForm(String username, LocalDate birthDate) {
        open("/register");
        type("fullName", "E2E Müşteri");
        type("email", username + "@rentix.com");
        type("username", username);
        type("password", "sifre123");
        type("passwordConfirm", "sifre123");
        setDate("birthDate", birthDate);
        setDate("licenseDate", LocalDate.now().minusYears(5));
        click("register-button");
    }

    @Test
    void newCustomerCanRegisterReserveAndCancel() {
        String username = "e2e" + System.currentTimeMillis();

        fillRegisterForm(username, LocalDate.now().minusYears(25));
        assertTrue(byId("register-success").isDisplayed());

        login(username, "sifre123");
        wait.until(ExpectedConditions.urlContains("/panel"));

        openCarDetail("Corolla");

        LocalDate start = LocalDate.now().plusDays(30);
        setDate("startDate", start);
        setDate("endDate", start.plusDays(3));
        click("calculate-button");

        String total = byId("price-total").getText().replaceAll("[^0-9]", "");
        assertEquals("570000", total);

        click("reserve-button");
        wait.until(ExpectedConditions.urlContains("/rezervasyon/listem"));
        assertTrue(byId("my-reservations-success").getText().contains("Rezervasyon oluşturuldu"));

        click(By.cssSelector("button[id^='cancel-button-']"));
        acceptConfirm();

        waitForText("my-reservations-success", "iptal edildi");
        String status = driver.findElement(By.cssSelector("td[id^='reservation-status-']")).getText();
        assertEquals("IPTAL", status);
    }

    @Test
    void registrationRejectsCustomerUnder21() {
        fillRegisterForm("genc" + System.currentTimeMillis(), LocalDate.now().minusYears(18));

        assertTrue(byId("register-error").getText().contains("21"));
    }
}