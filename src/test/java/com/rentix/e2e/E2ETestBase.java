package com.rentix.e2e;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:rentix_e2e;DB_CLOSE_DELAY=-1",
                "logging.level.org.openqa.selenium=ERROR"
        }
)
public abstract class E2ETestBase {

    @LocalServerPort
    private int port;

    protected WebDriver driver;
    protected WebDriverWait wait;

    @BeforeEach
    void setUpDriver() {
        ChromeOptions options = new ChromeOptions();
        if (!"false".equals(System.getProperty("headless"))) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=1920,1080");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-features=PasswordLeakDetection");

        Map<String, Object> prefs = new HashMap<>();
        prefs.put("credentials_enable_service", false);
        prefs.put("profile.password_manager_enabled", false);
        prefs.put("profile.password_manager_leak_detection", false);
        options.setExperimentalOption("prefs", prefs);

        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    @AfterEach
    void tearDownDriver() {
        if (driver != null) {
            driver.quit();
        }
    }

    protected void pause() {
        long millis = Long.getLong("slowMotion", 0L);
        if (millis > 0) {
            try {
                Thread.sleep(millis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    protected void open(String path) {
        driver.get("http://localhost:" + port + path);
        pause();
    }

    protected WebElement byId(String id) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.id(id)));
    }

    protected void type(String id, String text) {
        WebElement element = byId(id);
        element.clear();
        element.sendKeys(text);
        pause();
    }

    protected void click(String id) {
        click(By.id(id));
    }

    protected void click(By by) {
        wait.until(ExpectedConditions.elementToBeClickable(by)).click();
        pause();
    }

    protected void setDate(String id, LocalDate date) {
        WebElement element = byId(id);
        ((JavascriptExecutor) driver).executeScript("arguments[0].value = arguments[1];", element, date.toString());
        pause();
    }

    protected void acceptConfirm() {
        wait.until(ExpectedConditions.alertIsPresent()).accept();
        pause();
    }

    protected void waitForText(String id, String text) {
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.id(id), text));
    }

    protected void login(String username, String password) {
        open("/login");
        type("username", username);
        type("password", password);
        click("login-button");
    }

    protected void logout() {
        click("logout-button");
        wait.until(ExpectedConditions.urlContains("/login"));
    }

    protected void openCarDetail(String keyword) {
        open("/araclar");
        type("keyword", keyword);
        click("filter-button");
        waitForText("result-count", "1 ");
        click(By.cssSelector("#cars-table a[id^='car-detail-']"));
        waitForText("page-title", keyword);
    }

    protected void reserve(LocalDate start, LocalDate end) {
        setDate("startDate", start);
        setDate("endDate", end);
        click("calculate-button");
        byId("price-total");
        click("reserve-button");
        wait.until(ExpectedConditions.urlContains("/rezervasyon/listem"));
    }
}