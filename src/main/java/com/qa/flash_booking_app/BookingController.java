package com.qa.flash_booking_app;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.util.Map;

@RestController
public class BookingController {

    private int availableSeats = 1;
    private int totalOrders = 0;
    private boolean safeLockEnabled = false;

    @PostMapping("/api/book")
    public ResponseEntity<Map<String, Object>> book() {
        if (safeLockEnabled) {
            synchronized (this) {
                return runBooking();
            }
        }
        return runBooking();
    }

    private ResponseEntity<Map<String, Object>> runBooking() {
        HttpServletRequest req = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String u = req.getParameter("user");
        if (u == null || u.isBlank()) {
            u = "User";
        }
        if (availableSeats > 0) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException ignored) {
            }
            availableSeats--;
            totalOrders++;
            return ResponseEntity.ok(Map.of(
                    "status", "SUCCESS",
                    "message", "Booking Confirmed for " + u,
                    "seatsLeft", availableSeats
            ));
        }
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "status", "SOLD_OUT",
                "message", "Sorry, Sold Out!",
                "seatsLeft", availableSeats
        ));
    }

    @PostMapping("/api/reset")
    public Map<String, Object> reset() {
        HttpServletRequest req = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String s = req.getParameter("seats");
        String f = req.getParameter("enableFix");
        availableSeats = (s != null) ? Integer.parseInt(s) : 1;
        totalOrders = 0;
        safeLockEnabled = Boolean.parseBoolean(f);
        return Map.of(
                "message", "Reset complete",
                "availableSeats", availableSeats,
                "safeLockEnabled", safeLockEnabled
        );
    }

    @GetMapping("/api/status")
    public Map<String, Object> status() {
        return Map.of(
                "availableSeats", availableSeats,
                "totalOrders", totalOrders,
                "safeLockEnabled", safeLockEnabled
        );
    }
}
