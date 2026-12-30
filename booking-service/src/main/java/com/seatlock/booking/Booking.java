package com.seatlock.booking;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "bookings")
class Booking {

    enum Status { CONFIRMED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private UUID customerId;
    private UUID eventId;
    @Enumerated(EnumType.STRING)
    private Status status;
    private long totalCents;
    private String currency;
    private Instant createdAt;
    private Instant cancelledAt;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.PERSIST)
    private List<BookedSeat> seats = new ArrayList<>();

    protected Booking() {} // required by JPA

    Booking(UUID customerId, UUID eventId, String currency) {
        this.customerId = customerId;
        this.eventId = eventId;
        this.currency = currency;
        this.status = Status.CONFIRMED;
        this.createdAt = Instant.now();
    }

    void addSeat(UUID seatId, String label, long priceCents) {
        seats.add(new BookedSeat(this, seatId, label, priceCents));
        totalCents += priceCents;
    }

    /**
     * YOUR TURN (phase 1 exercise). See docs/phase-1.md.
     *
     * 1. If this booking is already CANCELLED, return without changing anything.
     * 2. Otherwise set the status to CANCELLED and cancelledAt to the current time.
     * 3. Release every seat, so that someone else can book it.
     */
    void cancel(Booking booking) {
        if(booking.getStatus() == Status.CANCELLED){
            return;
        }
        booking.setStatus();
        booking.cancelledAt = Instant.now();
        for(BookedSeat seat: booking.getSeats()){
            seat.release();
        }
    }

    UUID getId() { return id; }
    UUID getCustomerId() { return customerId; }
    UUID getEventId() { return eventId; }
    Status getStatus() { return status; }
    long getTotalCents() { return totalCents; }
    String getCurrency() { return currency; }
    Instant getCreatedAt() { return createdAt; }
    Instant getCancelledAt() { return cancelledAt; }
    List<BookedSeat> getSeats() { return seats; }

    void setStatus() { this.status = Status.CANCELLED; }
}
