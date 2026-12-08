# QA Documentation - Coldplay VIP Flash Sale Booking App

## 1. Test Cases
| Test ID | Module | Test Scenario | Steps | Expected Result | Status |
|---|---|---|---|---|---|
| TC_01 | UI / Load | Verify home page loads on live URL | Open https://flash-booking-app.onrender.com | Title 'Coldplay VIP Ticket Sale', seat counter & input field visible | Pass |
| TC_02 | Functional | Book available VIP ticket with valid name | Reset seats to 1, enter 'Shrutika', click Book VIP Ticket | Seat count becomes 0, confirmation message shown | Pass |
| TC_03 | Boundary | Attempt booking when 0 seats remain | With 0 seats available, enter 'Rahul', click Book VIP Ticket | Booking rejected with 'Sorry, Sold Out!' message | Pass |
| TC_04 | Negative | Attempt booking with empty/blank name | Leave name blank and click Book VIP Ticket | Validation error shown, seat count unchanged | Pass |
| TC_05 | API | Verify GET /api/status returns JSON state | Send GET request to /api/status | HTTP 200 OK with remainingSeats and safeLockEnabled | Pass |
| TC_06 | Concurrency | 20 simultaneous users book last 1 seat (Fix OFF) | Reset with enableFix=false, send 20 parallel POST /api/book | BUG: Multiple users get 200 OK (Overselling occurs) | Fail |
| TC_07 | Concurrency | 20 simultaneous users book last 1 seat (Fix ON) | Reset with enableFix=true, send 20 parallel POST /api/book | Only 1 user gets 200 OK, 19 users get 409 Conflict | Pass |

## 2. Defect / Bug Report
- **Bug ID:** BUG_001
- **Title:** Race Condition allows multiple users to book the final remaining seat during flash sale
- **Severity:** Critical | **Priority:** High
- **Environment:** Spring Boot REST API + Chrome Browser
- **Steps to Reproduce:**
  1. Set available seats to 1 with synchronization lock disabled.
  2. Trigger 20 concurrent POST requests to /api/book.
- **Actual Result:** 19 bookings succeed for 1 available seat (overselling).
- **Expected Result:** Only 1 booking should succeed; remaining 19 should receive HTTP 409 (Sold Out).
- **Resolution:** Added thread-safe synchronization lock on booking critical section; verified via automated concurrency regression test.