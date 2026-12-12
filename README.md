# CineBook — BookMyShow Clone (Spring Boot Backend + Clean Web UI)

A comprehensive **BookMyShow-style** ticket booking platform engineered with **Spring Boot 3.4**, **Java 21**, **Spring Data JPA**, and **Spring Security (JWT)**, paired with a clean web UI served directly by Spring Boot.

## BookMyShow Backend Features Implemented
- **Movies, Formats & Discovery**: `NOW_SHOWING` vs `COMING_SOON`, formats (`2D`, `3D`, `IMAX`, `4DX`), cast/director metadata, multi-criteria filtering (`search`, `genre`, `language`, `format`), and theater-level showtime lookup.
- **Concurrency-Safe Seat Locking**: Two-phase seat hold (`LOCKED` -> `CONFIRMED`) using `PESSIMISTIC_WRITE` row locks ordered by seat ID to prevent deadlocks + `@Version` optimistic locking.
- **Automatic Lock Expiration (`@Scheduled`)**: `SeatLockCleanupScheduler` expires abandoned `PENDING` bookings and frees seats every 30 seconds.
- **Food & Beverages (F&B) Add-ons**: Attach popcorn, beverages, and combos (`POST /api/v1/bookings/{id}/snacks`) with automatic subtotal recalculation.
- **Promo Code & Discount Engine**: Percentage (with max cap) and flat discounts, minimum order checks, validity windows, and atomic usage-count increments (`POST /api/v1/offers/validate` and checkout redemption).
- **Taxes, Refunds & Digital M-Tickets**: 5% convenience fee + 18% GST calculation, time-based cancellation refund policy (100% > 4h before showtime, 75% within 4h), and QR payload generation (`mTicketQrPayload`).
- **CineBook Wallet & Ledger**: Top-up, atomic `PESSIMISTIC_WRITE` balance debits for bookings, automatic refunds back to wallet, and transaction ledger (`GET /api/v1/wallet`).
- **Live Events (Concerts, Comedy, Sports, Theater)**: Tiered ticketing (`Silver`, `Gold`, `VIP`) with atomic capacity decrement (`PESSIMISTIC_WRITE`) and pass cancellation.
- **Reviews & Watchlist**: User ratings (`1–10`) that recalculate movie average rating & review count, plus user movie watchlists.
- **Email & SMS Notification Audit Logs**: Automatic simulated confirmation and cancellation notifications persisted per user (`GET /api/v1/wallet/notifications`).
- **Admin Studio & OpenAPI**: Role-based endpoints (`/api/v1/admin/**`) and full Swagger UI at `/swagger-ui.html`.

## Quick Start

```powershell
mvn spring-boot:run
```

- **Web App**: http://localhost:8080
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **H2 Console**: http://localhost:8080/h2-console (`jdbc:h2:mem:cinebook`, user `sa`, blank password)

### Demo Accounts (Seeded on Startup)
- **User** (with ₹1,500 Wallet balance): `user@cinebook.com` / `User@123`
- **Admin**: `admin@cinebook.com` / `Admin@123`

### Sample Promo Codes
- `BMSFIRST` (25% off up to ₹150, min ₹200)
- `WEEKEND20` (20% off up to ₹120, min ₹400)
- `FLAT100` (₹100 off, min ₹500)

### Switch to MySQL 8
```powershell
$env:MYSQL_USER="root"
$env:MYSQL_PASSWORD="your_password"
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

## Running Tests
```powershell
mvn test
```
Includes `BookingFlowIntegrationTest`, `ConcurrentSeatLockTest`, and `BookMyShowFeaturesIntegrationTest`.

## Deploy Publicly (Docker / Render / Railway)
This repository includes a production multi-stage `Dockerfile` and `render.yaml` Blueprint (`server.port=${PORT:8080}`):
- **Render (Free Tier)**: Go to [Render Dashboard](https://dashboard.render.com) -> **New +** -> **Blueprint** (or **Web Service**) -> connect `prajyotsolankure/MovieBooking` -> Render auto-detects `render.yaml` / `Dockerfile`, builds the JAR, and exposes a public `https://...onrender.com` URL.
- **Railway**: Connect `prajyotsolankure/MovieBooking` in Railway; Railway automatically builds `Dockerfile` and assigns a public URL.
