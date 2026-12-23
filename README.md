# Ticket Booking System

A full-stack event ticket booking app that **never double-books a seat**, even when many people try to book the same seat at the same moment. Users sign up and log in with **JWT authentication**, so every booking belongs to a real account.

Built with **Java, Spring Boot, Spring Security, PostgreSQL, React, HTML and CSS**.

## Features

- Browse events and see a live seat map (available / booked).
- Create an account and log in. Passwords are stored as BCrypt hashes.
- Book a seat while logged in. The server takes the user from the login token, so nobody can book in someone else's name.
- See your own bookings under **My bookings**, and cancel one to free the seat again.
- Two people can never get the same seat (see below).

## The problem

If two people click the same seat at the same instant, both requests can read "seat is available" before either one saves, and both get the ticket. This project prevents that.

## How double booking is prevented

1. **Status check:** a seat that is already `BOOKED` is refused with `409 Conflict`.
2. **Optimistic locking:** each seat has a `@Version` field. If two requests change the same seat at once, only the first one can save. The other fails.
3. **Database constraint:** the `bookings` table has a unique rule on `seat_id`, so the database itself refuses a second booking for the same seat.
4. **Clean error handling:** when a lock refuses a booking, the API replies with a clear `409` message instead of a server crash.

## How login works

1. The user registers or logs in at `/api/auth/register` or `/api/auth/login`.
2. The server checks the password against the BCrypt hash and returns a signed **JWT** (valid for 60 minutes).
3. The React app keeps the token and sends it with each protected request as `Authorization: Bearer <token>`.
4. `JwtAuthFilter` checks the token's signature and expiry on every request. Without a valid token, protected endpoints reply `401` with `{"error":"Please log in first"}`.

The API is stateless: no server sessions or cookies, so CSRF protection is not needed.

## Proof it works

An automated test starts 10 threads that all try to book the **same seat at the same instant**.

Result: **exactly 1 succeeds and 9 are refused.**

```
SUCCESS = 1, REFUSED = 9
Tests run: 5, Failures: 0, Errors: 0
```

Run it yourself:

```
./mvnw test
```

## Tech stack

- **Backend:** Java 21, Spring Boot, Spring Web, Spring Data JPA, Spring Security, JJWT
- **Database:** PostgreSQL
- **Frontend:** React, Vite, HTML, CSS
- **Testing:** JUnit 5
- **Build:** Maven, npm

## Database tables

| Table | Purpose |
|---|---|
| `users` | people who book: name, email and BCrypt password hash |
| `events` | shows or concerts |
| `seats` | seats of each event, with status and version |
| `bookings` | which user booked which seat |

## API endpoints

| Method | Endpoint | Login needed | What it does |
|---|---|---|---|
| POST | `/api/auth/register` | no | create an account (`{"name","email","password"}`) and get a token |
| POST | `/api/auth/login` | no | log in (`{"email","password"}`) and get a token |
| GET | `/api/auth/me` | yes | the logged-in user |
| GET | `/api/events` | no | list all events |
| GET | `/api/events/{eventId}/seats` | no | list the seats of an event |
| POST | `/api/events` | yes | create an event |
| POST | `/api/events/{eventId}/seats` | yes | add seats to an event |
| POST | `/api/bookings` | yes | book a seat for the logged-in user (`{"seatId":1}`) |
| GET | `/api/bookings` | yes | the logged-in user's bookings |
| DELETE | `/api/bookings/{bookingId}` | yes | cancel your own booking; the seat becomes available again (`204`, or `403` for someone else's booking) |

Register and login reply with:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "user": { "id": 1, "name": "Ritika", "email": "ritika@example.com" }
}
```

API errors come back as `{"error": "..."}`, for example `401 Invalid email or password`, `409 An account with this email already exists`, `409 Seat is already booked`, or `403 You can only cancel your own bookings`.

## Run it locally

### 1. Requirements

- JDK 21 or newer
- PostgreSQL
- Node.js (for the React app)

### 2. Database

Create a database named `ticketdb`.

### 3. Settings

The app reads two settings from environment variables:

| Variable | What it is |
|---|---|
| `DB_PASSWORD` | your PostgreSQL password (user `postgres`) |
| `JWT_SECRET` | secret key that signs login tokens, at least 32 characters |

Set them once (Windows PowerShell), then open a new terminal so they take effect:

```powershell
setx DB_PASSWORD "your_password"
setx JWT_SECRET "a-long-random-secret-of-at-least-32-characters"
```

If `JWT_SECRET` is not set, the app still starts but uses a random key, so everyone is logged out each time the backend restarts.

### 4. Start the backend

```
./mvnw spring-boot:run
```

It runs at `http://localhost:8080`.

### 5. Start the frontend

In a second terminal:

```
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`, create an account and book a seat.

## Planned improvements

- Admin role, so only admins can create events and seats
- Tests for register, login and protected endpoints
- Deploy online with Docker
