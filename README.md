# Ticket Booking System

A backend for booking event tickets that **never double-books a seat**, even when many people try to book the same seat at the same moment.

Built with **Java, Spring Boot, Spring Data JPA and PostgreSQL**.

## The problem

If two people click the same seat at the same instant, both requests can read "seat is available" before either one saves, and both get the ticket. This project prevents that.

## How double booking is prevented

1. **Status check:** a seat that is already `BOOKED` is refused with `409 Conflict`.
2. **Optimistic locking:** each seat has a `@Version` field. If two requests change the same seat at once, only the first one can save. The other fails.
3. **Database constraint:** the `bookings` table has a unique rule on `seat_id`, so the database itself refuses a second booking for the same seat.
4. **Clean error handling:** when a lock refuses a booking, the API replies with a clear `409` message instead of a server crash.

## Proof it works

An automated test starts 10 threads that all try to book the **same seat at the same instant**.

Result: **exactly 1 succeeds and 9 are refused.**

```
SUCCESS = 1, REFUSED = 9
Tests run: 2, Failures: 0, Errors: 0
```

Run it yourself:

```
./mvnw test
```

## Tech stack

- Java 17+
- Spring Boot, Spring Web, Spring Data JPA
- PostgreSQL
- JUnit 5
- Maven

## Database tables

| Table | Purpose |
|---|---|
| `users` | people who book |
| `events` | shows or concerts |
| `seats` | seats of each event, with status and version |
| `bookings` | which user booked which seat |

## API endpoints

| Method | Endpoint | What it does |
|---|---|---|
| POST | `/api/events` | create an event |
| GET | `/api/events` | list all events |
| POST | `/api/events/{eventId}/seats` | add seats to an event |
| GET | `/api/events/{eventId}/seats` | list the seats of an event |
| POST | `/api/users` | create a user |
| GET | `/api/users` | list all users |
| POST | `/api/bookings` | book a seat (`{"userId":1,"seatId":1}`) |
| GET | `/api/bookings` | list all bookings |

## Run it locally

1. Install JDK 17 or newer and PostgreSQL.
2. Create a database named `ticketdb`.
3. Set your database password as an environment variable:
   ```
   setx DB_PASSWORD "your_password"
   ```
4. Start the app:
   ```
   ./mvnw spring-boot:run
   ```
5. Open `http://localhost:8080/api/events`.

## Planned improvements

- Login with Spring Security and JWT
- Seat holds that expire after a few minutes
- Docker setup