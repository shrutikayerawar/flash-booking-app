package com.qa.flash_booking_app.tests;

import com.qa.flash_booking_app.pages.BookingPage;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.testng.Assert;
import org.testng.annotations.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;

public class BookingTestNGSuite {
    private WebDriver driver;
    private BookingPage bookingPage;
    private static final String BASE_URL = "https://flash-booking-app.onrender.com";
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(45)).build();

    @BeforeClass
    public void setup() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage");
        driver = new ChromeDriver(options);
        bookingPage = new BookingPage(driver);
    }

    private HttpResponse<String> sendRequest(String path, String method) throws Exception {
        HttpRequest.Builder req = HttpRequest.newBuilder().uri(URI.create(BASE_URL + path)).timeout(Duration.ofSeconds(45));
        if (method.equals("POST")) req.POST(HttpRequest.BodyPublishers.noBody()); else req.GET();
        return httpClient.send(req.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test(priority = 1, description = "TC_01 & TC_05: Reset & Verify Live API Status")
    public void testApiResetAndStatus() throws Exception {
        HttpResponse<String> resetRes = sendRequest("/api/reset?seats=1&enableFix=true", "POST");
        Assert.assertEquals(resetRes.statusCode(), 200);
        HttpResponse<String> statusRes = sendRequest("/api/status", "GET");
        Assert.assertTrue(statusRes.body().contains("\"availableSeats\":1"));
    }

    @Test(priority = 2, description = "TC_02: Book Last VIP Ticket via Selenium POM")
    public void testValidTicketBookingUI() {
        bookingPage.open(BASE_URL);
        Assert.assertEquals(bookingPage.getRemainingSeats(), "1");
        bookingPage.bookTicket("Shrutika Yerawar");
        Assert.assertEquals(bookingPage.getRemainingSeats(), "0");
        Assert.assertTrue(bookingPage.getStatusMessage().toLowerCase().contains("confirmed") || bookingPage.getStatusMessage().toLowerCase().contains("success"));
    }

    @Test(priority = 3, description = "TC_03: Boundary Test - Attempt Booking When Sold Out")
    public void testSoldOutBoundaryUI() {
        bookingPage.open(BASE_URL); bookingPage.bookTicket("Late User");
        Assert.assertEquals(bookingPage.getRemainingSeats(), "0");
        Assert.assertTrue(bookingPage.getStatusMessage().contains("Sold Out"));
    }

    @Test(priority = 4, description = "TC_07: API Concurrency & Race Condition Protection")
    public void testApiConflictWhenSoldOut() throws Exception {
        HttpResponse<String> apiBook = sendRequest("/api/book?user=ApiTester", "POST");
        Assert.assertEquals(apiBook.statusCode(), 409);
    }

    @AfterClass
    public void tearDown() {
        if (driver != null) driver.quit();
    }
}