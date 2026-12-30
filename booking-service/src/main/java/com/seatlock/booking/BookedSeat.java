package com.seatlock.booking;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

/** Label and price are copied at booking time: a later price change must not alter past bookings. */
@Entity
@Table(name = "booked_seats")
class BookedSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;
    private UUID eventId;
    private UUID seatId;
    private String label;
    private long priceCents;
    private boolean active = true;

    protected BookedSeat() {} // required by JPA

    BookedSeat(Booking booking, UUID seatId, String label, long priceCents) {
        this.booking = booking;
        this.eventId = booking.getEventId();
        this.seatId = seatId;
        this.label = label;
        this.priceCents = priceCents;
    }

    void release() {
        active = false;
    }

    UUID getSeatId() { return seatId; }
    String getLabel() { return label; }
    long getPriceCents() { return priceCents; }
}
