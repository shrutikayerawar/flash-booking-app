# Coldplay VIP Flash Sale - QA Automation & Manual Testing Portfolio

## Live Application Under Test (SUT)
- Cloud URL: https://flash-booking-app.onrender.com

## QA Architecture & Tech Stack
- UI Automation: Selenium WebDriver + TestNG + Page Object Model (pages/BookingPage.java)
- API & Concurrency Testing: Java HttpClient + TestNG (tests/BookingTestNGSuite.java)
- Manual QA Artifacts: Functional, Boundary, Negative Test Cases & Defect Report (qa-docs/TestCases_and_BugReport.md)

## Automated Test Coverage
1. testApiResetAndStatus - Verifies REST API state & health (GET /api/status, POST /api/reset).
2. testValidTicketBookingUI - End-to-end Selenium POM test for valid VIP ticket booking.
3. testSoldOutBoundaryUI - Boundary validation verifying 'Sorry, Sold Out!' error when seats reach 0.
4. testApiConflictWhenSoldOut - Validates HTTP 409 Conflict & thread-safe race-condition lock protection.

## Run Automation Suite
./mvnw test -Dtest=BookingTestNGSuite