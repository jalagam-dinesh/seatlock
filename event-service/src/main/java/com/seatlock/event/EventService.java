package com.seatlock.event;

import com.seatlock.event.EventDtos.CreateEventRequest;
import com.seatlock.event.EventDtos.EventResponse;
import com.seatlock.event.EventDtos.PageResponse;
import com.seatlock.event.EventDtos.SeatResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class EventService {

    private final EventRepository events;
    private final SeatRepository seats;

    EventService(EventRepository events, SeatRepository seats) {
        this.events = events;
        this.seats = seats;
    }

    /** One transaction: an event is never saved with only some of its seats. */
    @Transactional
    EventResponse create(CreateEventRequest request) {
        long distinctSections = request.sections().stream().map(s -> s.name()).distinct().count();
        if (distinctSections != request.sections().size()) {
            throw new InvalidEventException("Section names must be unique within an event");
        }
        var event = new Event(request.name(), request.venue(), request.startsAt(), request.currency());
        request.sections().forEach(s -> event.addSection(s.name(), s.seatCount(), s.priceCents()));
        return EventResponse.from(events.save(event));
    }

    @Transactional(readOnly = true)
    PageResponse<EventResponse> upcoming(int page, int size) {
        var result = events.findByStartsAtAfterOrderByStartsAtAscIdAsc(Instant.now(), PageRequest.of(page, size));
        return new PageResponse<>(result.map(EventResponse::from).getContent(), page, size, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    EventResponse get(UUID id) {
        return events.findById(id).map(EventResponse::from).orElseThrow(() -> new EventNotFoundException(id));
    }

    @Transactional(readOnly = true)
    List<SeatResponse> seatsOf(UUID eventId) {
        if (!events.existsById(eventId)) {
            throw new EventNotFoundException(eventId);
        }
        return seats.findByEventIdOrderBySectionAscSeatNumberAsc(eventId).stream().map(SeatResponse::from).toList();
    }

    static class EventNotFoundException extends RuntimeException {
        EventNotFoundException(UUID id) { super("Event " + id + " does not exist"); }
    }

    static class InvalidEventException extends RuntimeException {
        InvalidEventException(String message) { super(message); }
    }
}
