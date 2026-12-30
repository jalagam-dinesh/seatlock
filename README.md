# SeatLock

An event ticketing backend built around one rule: **a seat is never sold twice**.

Java 21 · Spring Boot 4 · PostgreSQL 18 · Flyway · Docker

| Service | Port | Owns |
|---|---|---|
| event-service | 8081 | Events, seats, prices |
| booking-service | 8082 | Bookings, and which seats are taken |

Each service has its own database. The booking service gets event data over HTTP.

## Status

Phase 1 of 8: event and booking APIs. There is **no login yet**, so do not expose this to the internet.

## Run without Docker

In two terminals, one in `event-service` and one in `booking-service`:

    .\mvnw.cmd spring-boot:test-run

This uses a temporary database that is erased when you press Ctrl+C.

## Run with Docker

    copy .env.example .env      (then change the passwords)
    docker compose up --build

## Test

In either service folder (Docker is not needed):

    .\mvnw.cmd test

## API

| Method | Path | Purpose |
|---|---|---|
| POST | `:8081/api/events` | Create an event with its seats |
| GET | `:8081/api/events?page=0&size=20` | List upcoming events |
| GET | `:8081/api/events/{id}` | One event |
| GET | `:8081/api/events/{id}/seats` | Its seats and prices |
| POST | `:8082/api/bookings` | Book 1 to 10 seats |
| GET | `:8082/api/bookings/{id}` | One booking |
| POST | `:8082/api/bookings/{id}/cancel` | Cancel a booking |
| GET | `:8082/api/bookings/taken-seats?eventId=` | Seats already taken |
