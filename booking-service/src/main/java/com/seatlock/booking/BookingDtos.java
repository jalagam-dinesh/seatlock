package com.seatlock.booking;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

final class BookingDtos {

    private BookingDtos() {}

    /**
     * There is deliberately no price here: the server looks it up, or customers could choose their own.
     * customerId is trusted for now. Phase 2 replaces it with the identity in the login token.
     */
    record CreateBookingRequest(
            @NotNull UUID customerId,
            @NotNull UUID eventId,
            @NotEmpty @Size(max = 10) Set<@NotNull UUID> seatIds) {}

    record BookingResponse(
            UUID id, UUID customerId, UUID eventId, Booking.Status status, List<SeatLine> seats,
            long totalCents, String currency, Instant createdAt, Instant cancelledAt) {

        static BookingResponse from(Booking b) {
            var lines = b.getSeats().stream()
                    .map(s -> new SeatLine(s.getSeatId(), s.getLabel(), s.getPriceCents())).toList();
            return new BookingResponse(b.getId(), b.getCustomerId(), b.getEventId(), b.getStatus(), lines,
                    b.getTotalCents(), b.getCurrency(), b.getCreatedAt(), b.getCancelledAt());
        }
    }

    record SeatLine(UUID seatId, String label, long priceCents) {}
}
