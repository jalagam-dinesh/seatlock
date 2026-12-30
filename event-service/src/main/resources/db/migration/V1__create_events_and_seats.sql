CREATE TABLE events (
    id         UUID PRIMARY KEY,
    name       VARCHAR(200) NOT NULL,
    venue      VARCHAR(200) NOT NULL,
    starts_at  TIMESTAMPTZ  NOT NULL,
    currency   VARCHAR(3)   NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX ix_events_starts_at ON events (starts_at);

CREATE TABLE seats (
    id          UUID PRIMARY KEY,
    event_id    UUID        NOT NULL REFERENCES events (id),
    section     VARCHAR(20) NOT NULL,
    seat_number INTEGER     NOT NULL CHECK (seat_number > 0),
    price_cents BIGINT      NOT NULL CHECK (price_cents > 0),
    CONSTRAINT ux_seat_position UNIQUE (event_id, section, seat_number)
);
