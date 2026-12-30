CREATE TABLE bookings (
    id           UUID PRIMARY KEY,
    customer_id  UUID        NOT NULL,
    event_id     UUID        NOT NULL,   -- lives in the event service's database, so no foreign key
    status       VARCHAR(20) NOT NULL CHECK (status IN ('CONFIRMED', 'CANCELLED')),
    total_cents  BIGINT      NOT NULL CHECK (total_cents > 0),
    currency     VARCHAR(3)  NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    cancelled_at TIMESTAMPTZ
);

CREATE TABLE booked_seats (
    id          UUID PRIMARY KEY,
    booking_id  UUID        NOT NULL REFERENCES bookings (id),
    event_id    UUID        NOT NULL,
    seat_id     UUID        NOT NULL,
    label       VARCHAR(40) NOT NULL,
    price_cents BIGINT      NOT NULL CHECK (price_cents > 0),
    active      BOOLEAN     NOT NULL
);

-- The rule the whole product depends on: a seat has at most one active booking.
-- Cancelled rows are kept for history but no longer block the seat.
CREATE UNIQUE INDEX ux_one_active_booking_per_seat ON booked_seats (seat_id) WHERE active;

CREATE INDEX ix_booked_seats_booking ON booked_seats (booking_id);
CREATE INDEX ix_booked_seats_event ON booked_seats (event_id) WHERE active;
