package com.seatlock.booking;

import com.seatlock.booking.BookingDtos.BookingResponse;
import com.seatlock.booking.BookingDtos.CreateBookingRequest;
import com.seatlock.booking.BookingExceptions.InvalidBookingException;
import com.seatlock.booking.BookingExceptions.NotFoundException;
import com.seatlock.booking.BookingExceptions.SeatTakenException;
import com.seatlock.booking.EventClient.SeatInfo;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class BookingService {

    private static final String ONE_BOOKING_PER_SEAT = "ux_one_active_booking_per_seat";

    private final BookingRepository bookings;
    private final EventClient events;

    BookingService(BookingRepository bookings, EventClient events) {
        this.bookings = bookings;
        this.events = events;
    }

    /**
     * Not @Transactional on purpose: the calls to the event service happen first, so a slow network
     * never holds a database connection. The save below runs in its own transaction.
     */
    BookingResponse create(CreateBookingRequest request) {
        var event = events.event(request.eventId());
        if (!event.startsAt().isAfter(Instant.now())) {
            throw new InvalidBookingException("This event has already started");
        }

        // Always save seats in the same order. If one request saved seat 1 then 2 while another saved
        // 2 then 1, each could hold one seat and wait for the other: a deadlock.
        List<SeatInfo> seats = events.seats(request.eventId()).stream()
                .filter(s -> request.seatIds().contains(s.id()))
                .sorted(Comparator.comparing(SeatInfo::id))
                .toList();
        if (seats.size() != request.seatIds().size()) {
            throw new InvalidBookingException("Some of these seats do not belong to this event");
        }

        var booking = new Booking(request.customerId(), request.eventId(), event.currency());
        seats.forEach(s -> booking.addSeat(s.id(), s.label(), s.priceCents()));

        // No "is it free?" query first: another request could take the seat between check and save.
        // We just try, and the unique index lets exactly one request win.
        try {
            return BookingResponse.from(bookings.save(booking));
        } catch (DataIntegrityViolationException e) {
            if (String.valueOf(e.getMostSpecificCause().getMessage()).contains(ONE_BOOKING_PER_SEAT)) {
                throw new SeatTakenException();
            }
            throw e;
        }
    }

    @Transactional(readOnly = true)
    BookingResponse get(UUID id) {
        return BookingResponse.from(find(id));
    }

    /** No save() needed: JPA writes changes to loaded entities when the transaction commits. */
    @Transactional
    BookingResponse cancel(UUID id) {
        var booking = find(id);
        booking.cancel(booking);
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    List<UUID> takenSeats(UUID eventId) {
        return bookings.findTakenSeatIds(eventId);
    }

    private Booking find(UUID id) {
        return bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking", id));
    }
}
