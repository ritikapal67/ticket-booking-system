# Ticket Booking System

A full-stack event ticket booking app that **never double-books a seat**, even when many people try to book the same seat at the same moment. Users sign up and log in with **JWT authentication**, so every booking belongs to a real account.

Built with **Java, Spring Boot, Spring Security, PostgreSQL, React, HTML and CSS**.

**Live demo:** https://ticket-booking-xlz3.onrender.com

It runs on Render's free plan, so after a while without visitors it goes to sleep. The first visit then takes about a minute to load.

## Features

- Browse events and see a live seat map (available / booked).
- Create an account and log in. Passwords are stored as BCrypt hashes.
- Book a seat while logged in. The server takes the user from the login token, so nobody can book in someone else's name.
- See your own bookings under **My bookings**, and cancel one to free the seat again.
- **Admins** create events and add seats from an admin panel in the app. Normal users can't.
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

## Admins

Only admins can create events and add seats. Everyone else gets `403 Only admins can do this`.

- Admins are the email addresses in the `ADMIN_EMAILS` setting (comma separated).
- When the backend starts, those accounts get the `ADMIN` role and every other account gets `USER`. A new account with one of those emails becomes an admin when it registers.
- The role is checked on the server for every request. The admin panel in the React app is only shown to admins, but hiding it is not what protects the API.
- After changing `ADMIN_EMAILS`, restart the backend and log in again.

## Proof it works

An automated test starts 10 threads that all try to book the **same seat at the same instant**.

Result: **exactly 1 succeeds and 9 are refused.**

```
SUCCESS = 1, REFUSED = 9
Tests run: 14, Failures: 0, Errors: 0
```

The tests also check security: no login gives `401`, a normal user creating an event gets `403`, an admin gets `200`, plus register, login, wrong password and duplicate email.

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
- **Run anywhere:** Docker, Docker Compose, nginx

## Database tables

| Table | Purpose |
|---|---|
| `users` | people who book: name, email, BCrypt password hash and role (`USER` or `ADMIN`) |
| `events` | shows or concerts |
| `seats` | seats of each event, with status and version |
| `bookings` | which user booked which seat |

## API endpoints

| Method | Endpoint | Login needed | What it does |
|---|---|---|---|
| POST | `/api/auth/register` | no | create an account (`{"name","email","password"}`) and get a token |
| POST | `/api/auth/login` | no | log in (`{"email","password"}`) and get a token |
| GET | `/api/auth/me` | yes | the logged-in user, including their role |
| GET | `/api/events` | no | list all events |
| GET | `/api/events/{eventId}/seats` | no | list the seats of an event |
| POST | `/api/events` | admin | create an event (`{"name","venue","eventDate"}`) |
| POST | `/api/events/{eventId}/seats` | admin | add seats (`[{"seatNumber":"A1","price":500}]`) |
| POST | `/api/bookings` | yes | book a seat for the logged-in user (`{"seatId":1}`) |
| GET | `/api/bookings` | yes | the logged-in user's bookings |
| DELETE | `/api/bookings/{bookingId}` | yes | cancel your own booking; the seat becomes available again (`204`, or `403` for someone else's booking) |

Register and login reply with:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "user": { "id": 1, "name": "Ritika", "email": "ritika@example.com", "role": "USER" }
}
```

API errors come back as `{"error": "..."}`, for example `401 Invalid email or password`, `409 An account with this email already exists`, `409 Seat is already booked`, `403 You can only cancel your own bookings`, or `403 Only admins can do this`.

## Run it locally

### 1. Requirements

- JDK 21 or newer
- PostgreSQL
- Node.js (for the React app)

### 2. Database

Create a database named `ticketdb`.

### 3. Settings

The app reads three settings from environment variables:

| Variable | What it is |
|---|---|
| `DB_PASSWORD` | your PostgreSQL password (user `postgres`) |
| `JWT_SECRET` | secret key that signs login tokens, at least 32 characters |
| `ADMIN_EMAILS` | email(s) of the admin accounts, comma separated |

Set them once (Windows PowerShell), then open a new terminal so they take effect:

```powershell
setx DB_PASSWORD "your_password"
setx JWT_SECRET "a-long-random-secret-of-at-least-32-characters"
setx ADMIN_EMAILS "you@example.com"
```

If `JWT_SECRET` is not set, the app still starts but uses a random key, so everyone is logged out each time the backend restarts.

Optional settings, mostly for Docker and hosting:

| Variable | Default | What it is |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/ticketdb` | where the database is (or give `DB_HOST`, `DB_PORT` and `DB_NAME`) |
| `DB_USERNAME` | `postgres` | database user |
| `CORS_ORIGINS` | `http://localhost:5173` (on Render: the app's own address) | website address(es) allowed to call the API, comma separated |
| `PORT` | `8080` | backend port |
| `SHOW_SQL` | `true` | print every SQL query in the log |
| `VITE_API_URL` | `http://localhost:8080/api` | frontend only, read when building: where the API is |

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

Open `http://localhost:5173`, create an account and book a seat. Register with an email from `ADMIN_EMAILS` to get the admin panel and create your own events.

## Run with Docker

One command starts the database, the backend and the frontend. You only need [Docker Desktop](https://www.docker.com/products/docker-desktop/); Java, Node and PostgreSQL are not needed.

1. Give it the settings. Either use the ones you already set with `setx`, or copy `.env.example` to `.env` and fill it in:

   ```
   DB_PASSWORD=choose-a-database-password
   JWT_SECRET=a-long-random-secret-of-at-least-32-characters
   ADMIN_EMAILS=you@example.com
   ```

2. Start everything:

   ```
   docker compose up --build
   ```

3. Open `http://localhost:3000`.

How it fits together:

| Container | What it does |
|---|---|
| `db` | PostgreSQL 17. Data is kept in the `db-data` volume, so it survives restarts. |
| `backend` | the Spring Boot app, built from `Dockerfile` |
| `frontend` | nginx serving the built React app, built from `frontend/Dockerfile`. It passes `/api` calls on to the backend, so the site and the API share one address. |

Docker uses its own database, separate from the one on your computer, so you start with no events: register with an email from `ADMIN_EMAILS` and create them in the admin panel.

Stop with `Ctrl+C`, or `docker compose down`. `docker compose down -v` also deletes the database.

## Deploy online

The repository has a [Render](https://render.com) Blueprint (`render.yaml`) that sets everything up. On Render the backend also serves the website (`Dockerfile.render`), so the whole app is **one web service plus a database, at one address**.

1. Sign in to Render and choose **New → Blueprint**.
2. Pick this GitHub repository. Render reads `render.yaml` and shows:
   - `ticket-booking-db`: a free PostgreSQL database
   - `ticket-booking`: the app, built from `Dockerfile.render`
3. Enter your email for `ADMIN_EMAILS` and click **Apply**. The database settings are filled in automatically, and Render generates a random `JWT_SECRET`.
4. When the deploy finishes, open the address Render shows (like `https://ticket-booking.onrender.com`) and register with your admin email.

Free plans have limits: the app goes to sleep when nobody uses it (the first visit after that takes about a minute), and the free database is temporary. Check Render's current limits.

## Planned improvements

- Edit or delete events and seats from the admin panel
- Automatic tests and deploys on every push (GitHub Actions)
