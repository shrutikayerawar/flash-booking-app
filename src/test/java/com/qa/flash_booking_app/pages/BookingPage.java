package com.qa.flash_booking_app.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.time.Duration;

public class BookingPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By seatCount = By.id("seat-count");
    private final By usernameInput = By.id("username");
    private final By bookButton = By.tagName("button");
    private final By statusMessage = By.id("status-msg");

    public BookingPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(45));
    }

    public void open(String url) {
        driver.get(url);
        wait.until(d -> !d.findElement(seatCount).getText().trim().isEmpty());
    }

    public String getRemainingSeats() {
        return driver.findElement(seatCount).getText().trim();
    }

    public void bookTicket(String name) {
        driver.findElement(usernameInput).clear();
        driver.findElement(usernameInput).sendKeys(name);
        driver.findElement(bookButton).click();
        wait.until(ExpectedConditions.not(ExpectedConditions.textToBe(statusMessage, "")));
    }

    public String getStatusMessage() {
        return driver.findElement(statusMessage).getText().trim();
    }
}