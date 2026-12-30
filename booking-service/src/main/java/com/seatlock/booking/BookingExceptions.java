package com.seatlock.booking;

import java.util.UUID;

final class BookingExceptions {

    private BookingExceptions() {}

    static class NotFoundException extends RuntimeException {
        NotFoundException(String what, UUID id) { super(what + " " + id + " does not exist"); }
    }

    /** The request is well-formed but breaks a business rule. */
    static class InvalidBookingException extends RuntimeException {
        InvalidBookingException(String message) { super(message); }
    }

    static class SeatTakenException extends RuntimeException {
        SeatTakenException() { super("At least one of these seats has just been taken"); }
    }

    static class EventServiceUnavailableException extends RuntimeException {
        EventServiceUnavailableException(Throwable cause) {
            super("Events are temporarily unavailable, please try again", cause);
        }
    }
}
