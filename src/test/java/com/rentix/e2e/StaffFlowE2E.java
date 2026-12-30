package com.rentix.e2e;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertTrue;

class StaffFlowE2E extends E2ETestBase {

    @Test
    void staffCanPickupAndReturnCar() {
        login("musteri", "musteri123");
        wait.until(ExpectedConditions.urlContains("/panel"));
        openCarDetail("Clio");
        reserve(LocalDate.now(), LocalDate.now().plusDays(2));
        logout();

        login("personel", "personel123");
        wait.until(ExpectedConditions.urlContains("/panel"));
        open("/personel");

        click(By.xpath("//table[@id='pickups-table']//tr[td[contains(., 'Clio')]]//button"));
        waitForText("personel-success", "teslim edildi");

        WebElement mileageInput = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//table[@id='returns-table']//tr[td[contains(., 'Clio')]]//input[@name='returnMileage']")));
        int pickupMileage = Integer.parseInt(mileageInput.getDomProperty("value"));
        mileageInput.clear();
        mileageInput.sendKeys(String.valueOf(pickupMileage + 250));
        pause();

        click(By.xpath("//table[@id='returns-table']//tr[td[contains(., 'Clio')]]//button"));
        waitForText("personel-success", "iade alındı");

        open("/araclar?keyword=Clio");
        assertTrue(byId("cars-table").getText().contains("MUSAIT"));
    }
}