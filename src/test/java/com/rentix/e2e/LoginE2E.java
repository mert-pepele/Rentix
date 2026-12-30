package com.rentix.e2e;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginE2E extends E2ETestBase {

    @Test
    void adminCanLoginAndSeeAdminLinks() {
        login("admin", "admin123");
        wait.until(ExpectedConditions.urlContains("/panel"));

        assertEquals("Panel", byId("page-title").getText());
        assertEquals("admin", byId("current-user").getText());
        assertTrue(byId("admin-link").isDisplayed());
        assertTrue(byId("personel-link").isDisplayed());
    }

    @Test
    void customerDoesNotSeeAdminLinks() {
        login("musteri", "musteri123");
        wait.until(ExpectedConditions.urlContains("/panel"));

        assertTrue(byId("musteri-link").isDisplayed());
        assertTrue(driver.findElements(By.id("admin-link")).isEmpty());
        assertTrue(driver.findElements(By.id("personel-link")).isEmpty());
    }

    @Test
    void wrongPasswordShowsError() {
        login("admin", "yanlis");

        assertTrue(byId("login-error").getText().contains("hatalı"));
    }

    @Test
    void logoutShowsMessage() {
        login("personel", "personel123");
        wait.until(ExpectedConditions.urlContains("/panel"));

        logout();

        assertTrue(byId("logout-message").isDisplayed());
    }

    @Test
    void customerCannotOpenAdminPage() {
        login("musteri", "musteri123");
        wait.until(ExpectedConditions.urlContains("/panel"));

        open("/admin/cars");

        assertEquals("Erişim Yok", byId("page-title").getText());
    }
}