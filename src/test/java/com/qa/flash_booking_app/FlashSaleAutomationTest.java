package com.qa.flash_booking_app;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class FlashSaleAutomationTest {

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> sendPost(String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private String sendGet(String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET()
                .build();
        return client.send(req, HttpResponse.BodyHandlers.ofString()).body();
    }

    private int extractInt(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*(\\d+)").matcher(json);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        throw new RuntimeException("Key not found: " + key + " in " + json);
    }

    @Test
    @Order(1)
    public void test1_UiTicketBookingFlow() throws Exception {
        sendPost("/api/reset?seats=1&enableFix=true");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");

        WebDriver driver = new ChromeDriver(options);
        try {
            driver.get("http://localhost:" + port + "/");
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));

            driver.findElement(By.id("username")).sendKeys("Shrutika");
            driver.findElement(By.id("book-btn")).click();

            wait.until(ExpectedConditions.textToBePresentInElementLocated(By.id("status-msg"), "Booking Confirmed for Shrutika"));
            assertEquals("0", driver.findElement(By.id("seat-count")).getText());

            driver.findElement(By.id("username")).clear();
            driver.findElement(By.id("username")).sendKeys("Rahul");
            driver.findElement(By.id("book-btn")).click();

            wait.until(ExpectedConditions.textToBePresentInElementLocated(By.id("status-msg"), "Sorry, Sold Out!"));
        } finally {
            driver.quit();
        }
    }

    @Test
    @Order(2)
    public void test2_ConcurrencyRaceConditionBug() throws Exception {
        sendPost("/api/reset?seats=1&enableFix=false");

        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            final String user = "User-" + i;
            executor.submit(() -> {
                try {
                    readyLatch.countDown();
                    startLatch.await();
                    HttpResponse<String> res = sendPost("/api/book?user=" + user);
                    if (res.statusCode() == 200) {
                        successCount.incrementAndGet();
                    }
                } catch (Exception ignored) {
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        readyLatch.await(5, TimeUnit.SECONDS);
        startLatch.countDown();
        doneLatch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        String statusJson = sendGet("/api/status");
        int totalOrders = extractInt(statusJson, "totalOrders");
        System.out.println("[BUG DETECTED] Available Seats: 1, but total booked orders = " + totalOrders);
        assertTrue(totalOrders > 1, "Expected overselling race condition bug when lock is disabled");
    }

    @Test
    @Order(3)
    public void test3_ConcurrencyFixVerification() throws Exception {
        sendPost("/api/reset?seats=1&enableFix=true");

        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger soldOutCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            final String user = "User-" + i;
            executor.submit(() -> {
                try {
                    readyLatch.countDown();
                    startLatch.await();
                    HttpResponse<String> res = sendPost("/api/book?user=" + user);
                    if (res.statusCode() == 200) {
                        successCount.incrementAndGet();
                    } else if (res.statusCode() == 409) {
                        soldOutCount.incrementAndGet();
                    }
                } catch (Exception ignored) {
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        readyLatch.await(5, TimeUnit.SECONDS);
        startLatch.countDown();
        doneLatch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        String statusJson = sendGet("/api/status");
        int totalOrders = extractInt(statusJson, "totalOrders");
        int remainingSeats = extractInt(statusJson, "availableSeats");
        System.out.println("[FIX VERIFIED] Total orders: " + totalOrders + ", Remaining seats: " + remainingSeats);

        assertEquals(1, totalOrders);
        assertEquals(0, remainingSeats);
        assertEquals(1, successCount.get());
        assertEquals(19, soldOutCount.get());
    }
}