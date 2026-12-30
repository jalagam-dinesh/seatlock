package com.seatlock.event;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The JSON shapes of the API, kept apart from the entities so either can change alone. */
final class EventDtos {

    private EventDtos() {}

    record CreateEventRequest(
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 200) String venue,
            @NotNull @Future Instant startsAt,
            @NotNull @Pattern(regexp = "[A-Z]{3}", message = "must be a 3-letter code such as USD") String currency,
            @NotEmpty @Size(max = 20) List<@NotNull @Valid SectionRequest> sections) {}

    record SectionRequest(
            @NotBlank @Size(max = 20) String name,
            @Min(1) @Max(500) int seatCount,
            @Positive long priceCents) {}

    record EventResponse(UUID id, String name, String venue, Instant startsAt, String currency) {
        static EventResponse from(Event e) {
            return new EventResponse(e.getId(), e.getName(), e.getVenue(), e.getStartsAt(), e.getCurrency());
        }
    }

    record SeatResponse(UUID id, String label, long priceCents) {
        static SeatResponse from(Seat s) {
            return new SeatResponse(s.getId(), s.getLabel(), s.getPriceCents());
        }
    }

    record PageResponse<T>(List<T> items, int page, int size, long totalItems) {}
}
