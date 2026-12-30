# Phase 1: APIs, transactions and the double-booking problem

## Read the code in this order

1. `booking-service/src/main/resources/db/migration/V1__create_bookings.sql`
2. `BookingService.create()`: the most important method in the project
3. `Booking.java` and `BookedSeat.java`
4. `BookingController.java`, then `ApiErrors.java`
5. `EventClient.java`

The event service follows the same layout and is simpler.

## Five ideas to take away

**1. Let the database enforce the critical rule.**
The obvious code is "check the seat is free, then save". Two requests can both check before either
saves, and both succeed. Instead we just save, and a unique index lets only one win. This still works
with ten copies of the service running, which a Java `synchronized` block would not.

**2. A transaction is all or nothing.**
If you ask for two seats and one is taken, you get neither. `savesNothingWhenOneOfTheSeatsIsTaken`
proves it.

**3. Do not make network calls inside a transaction.**
Each open transaction holds a database connection, and there are only 10 by default. If the event
service became slow, waiting requests would use them all up. So `create()` calls it first, then saves.

**4. Take locks in a consistent order.**
If request X holds seat 1 and wants seat 2, while Y holds 2 and wants 1, neither can continue.
Sorting the seats before saving prevents this deadlock.

**5. Never trust the client with a price.**
The booking request has no price field. The server looks it up.

## Status codes we use

| Code | Meaning here |
|---|---|
| 201 | Created; the `Location` header says where |
| 400 | The request is malformed |
| 404 | It does not exist |
| 409 | Valid request, but someone else has the seat |
| 422 | Well-formed, but breaks a rule, such as an event that has started |
| 503 | A service we depend on is down; try again |

## Your exercise: cancel a booking

Write `Booking.cancel()`; the comment above it lists the three steps. It takes about five lines.
Everything around it already exists, including `BookedSeat.release()`.

1. In `BookingApiTest`, delete the `@Disabled` line above `class Cancelling`.
2. Run `.\mvnw.cmd test` in `booking-service` and watch the three cancel tests fail.
3. Write the method and run them again until they pass.

Think about it: why must cancelling twice be harmless? Imagine a phone losing signal just after
sending the request, then retrying.

## Break it on purpose

Undo each change afterwards.

1. **Lose the deadlock protection.** Delete the `.sorted(...)` line in `BookingService.create()` and run
   the tests. Look for `deadlock detected`.
2. **Take down a dependency.** Run both services, stop the event service, then try to book. You should
   get a 503, not a hang or a 500.

## Interview questions

Answer in your own words, without looking at the code:

1. Two customers click "Book" on the same seat at the same moment. What happens, step by step?
2. Why is checking whether the seat is free before saving not enough?
3. Why is `create()` not marked `@Transactional`?
4. Why does `booked_seats` store the price when the event service already has it?
5. `bookings.event_id` has no foreign key. Why not, and what do we lose?

## Known gaps, on purpose

- No login: anyone can book as any `customerId` or cancel any booking (phases 2 and 3).
- Bookings are confirmed without payment (phases 5 and 6).
- A retried booking request gets a 409 rather than the original booking (idempotency, phase 6).
