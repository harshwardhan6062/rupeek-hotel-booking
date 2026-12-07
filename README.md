# Hotel Booking System

Backend for a hotel booking platform, built for the Rupeek SDE-3 machine coding round.

Owners onboard properties, guests search for available properties and book them, pay for the booking, and can cancel it later.

## Tech stack

- Java 17, Spring Boot 3
- Lombok
- In-memory storage behind repository interfaces
- JUnit 5, Spring MockMvc

## How to run

```bash
mvn clean test          # run tests
mvn spring-boot:run     # starts the app on http://localhost:8080
```

If you use IntelliJ, enable annotation processing (Settings → Build → Compiler → Annotation Processors) for Lombok.

## APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/owners` | Onboard an owner with one or more properties |
| POST | `/api/owners/{ownerId}/properties` | Add a property to an existing owner |
| GET | `/api/owners/{ownerId}` | Get owner with their properties |
| GET | `/api/properties/search` | Search available properties |
| POST | `/api/bookings` | Create a booking (holds a room) |
| GET | `/api/bookings/{bookingId}` | Get booking details |
| POST | `/api/bookings/{bookingId}/payments` | Pay for a booking (201 on success, 402 if declined) |
| POST | `/api/bookings/{bookingId}/cancel` | Cancel a booking |

Errors return `{status, message, timestamp}`: 400 for invalid input, 404 for unknown ids, 409 for unavailable rooms or invalid state changes, 502 if the payment gateway fails a refund, 500 for anything unexpected.

### Sample requests

Onboard an owner (a standalone hotel is the same request with one property):

```bash
curl -X POST localhost:8080/api/owners -H 'Content-Type: application/json' -d '{
  "name": "Lakeside Group",
  "properties": [
    {
      "name": "Lakeside Indiranagar", "city": "Bengaluru", "locality": "Indiranagar", "starRating": 4,
      "amenities": ["WIFI", "POOL"],
      "roomTypes": [{"name": "Deluxe", "maxGuests": 2, "totalRooms": 3, "pricePerNight": 5000}]
    },
    {
      "name": "Lakeside Whitefield", "city": "Bengaluru", "locality": "Whitefield", "starRating": 3,
      "amenities": ["WIFI"],
      "roomTypes": [{"name": "Standard", "maxGuests": 3, "totalRooms": 5, "pricePerNight": 3000}]
    }
  ]
}'
```

Search (all filters except city, dates and guests are optional; use dates in the future):

```bash
curl 'localhost:8080/api/properties/search?city=Bengaluru&checkIn=2026-12-20&checkOut=2026-12-22&guests=2&locality=Indiranagar&amenities=WIFI,POOL&minStars=4&minPrice=1000&maxPrice=6000'
```

Book (use `propertyId` and `roomTypeId` from the search response):

```bash
curl -X POST localhost:8080/api/bookings -H 'Content-Type: application/json' -d '{
  "guestName": "Harsh", "propertyId": "<propertyId>", "roomTypeId": "<roomTypeId>",
  "checkIn": "2026-12-20", "checkOut": "2026-12-22", "guests": 2
}'
```

Pay. `method` is `CARD`, `UPI` or `WALLET`, and `details` holds that method's field:

```bash
curl -X POST localhost:8080/api/bookings/<bookingId>/payments -H 'Content-Type: application/json' -d '{
  "method": "UPI", "details": {"vpa": "harsh@okaxis"}
}'
# CARD:   "details": {"cardNumber": "4111111111111111"}
# WALLET: "details": {"walletId": "wallet-123"}
```

The mock gateway declines these test instruments, to try the failure path: card `4000000000000002`, UPI `fail@upi`, wallet `fail-wallet`.

Cancel:

```bash
curl -X POST localhost:8080/api/bookings/<bookingId>/cancel
```

## Project structure

```
controller/   REST controllers
dto/          request / response objects
model/        domain entities and enums
service/      business logic
repository/   repository interfaces, in-memory implementations in impl/
strategy/     payment strategies, cancellation policy, search filters
gateway/      payment gateway interface and mock implementation
exception/    custom exceptions and global exception handler
util/         date helpers and the lock manager
```

## Design decisions

- **Owners and properties**: every property belongs to an owner. A standalone property is just an owner with one property, so both cases go through the same onboarding flow.
- **Booking lifecycle**: `PENDING_PAYMENT -> CONFIRMED | PAYMENT_FAILED | EXPIRED | CANCELLED` and `CONFIRMED -> CANCELLED`. Allowed transitions live in `BookingStatus`, and the status can only be changed through methods on `Booking` (no setter, not settable through the builder). Invalid transitions return 409.
- **Availability and double booking**: booked rooms are tracked per room type per night, so overlapping stays are blocked and back-to-back stays share a room. A booking holds its room as soon as it is created. The availability check and the reservation run under one lock per room type (`ReentrantLock` via `LockManager`), so concurrent requests can't both take the last room.
- **Booking state changes**: payment, cancellation and expiry each take a per-booking lock, so they can't race each other (for example, paying while the booking is being cancelled). `BookingService` owns all booking state changes, and there is one method through which a booking gives up its room, so the room is always released.
- **Unpaid holds**: a booking left unpaid for `booking.payment-hold-minutes` (default 15) expires and frees its room. A scheduled job sweeps these, and a payment attempt after the hold window is rejected straight away (409) without waiting for the job.
- **Search filters**: each filter (locality, amenities, star rating, price, guest capacity) implements `SearchFilter`. Spring injects all of them into `SearchService`, so a new filter is one new class. Results only include room types with a free room on every night of the stay, with the number of rooms left and the total price.
- **Payments**: Strategy pattern. Each `PaymentStrategy` (card, UPI, wallet) validates its own `details` and calls `PaymentGateway`, which is mocked. `PaymentStrategyFactory` picks the strategy by method name, so a new method (e.g. NetBanking) is one new class. A payment is saved as `INITIATED` before the gateway call, so a crash mid-call leaves a record to reconcile. Success confirms the booking; a decline marks it `PAYMENT_FAILED` and frees the room. Partial refunds are tracked (`PARTIALLY_REFUNDED`).
- **Cancellation**: `CancellationPolicy` decides whether a confirmed booking can be cancelled and how much is refunded. The default allows cancelling until the day before check-in, with a full refund at 48+ hours' notice and 50% otherwise. An unpaid hold can always be released, with no refund. If the gateway fails the refund, the booking stays confirmed and the room stays held.
- **Time**: a `Clock` bean is injected wherever "now" matters, so tests run against a fixed clock.
- **API responses**: bookings and payments are returned as response DTOs (the gateway transaction id is not exposed). Properties are returned as-is since they are immutable catalog data with nothing internal on them.

## Assumptions

- One booking = one room. Number of guests must fit the room type's max guests.
- Prices are per room per night (INR). The price filter applies to the per night price.
- Cancellation notice is measured to the start of the check-in date, in the server's timezone.
- A declined payment closes the booking and frees the room; the guest books again to retry.

## What I would do with more time

- Idempotency key on the payment API, plus a job to reconcile `INITIATED` payments with the gateway.
- Pluggable pricing (weekend / demand based) behind a `PricingStrategy`.
- Real database: per-night inventory rows with a conditional update (`booked < total`) or row locks instead of in-memory locks, and optimistic locking on bookings so it works across multiple instances. The lock map in `LockManager` also grows with the number of bookings, which a database would remove.
- Per-property timezone and check-in time for the cancellation window.
- Swagger / OpenAPI docs.
