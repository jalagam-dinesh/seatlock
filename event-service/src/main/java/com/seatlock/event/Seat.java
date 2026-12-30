package com.seatlock.event;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "seats")
class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id")
    private Event event;
    private String section;
    private int seatNumber;
    private long priceCents;

    protected Seat() {} // required by JPA

    Seat(Event event, String section, int seatNumber, long priceCents) {
        this.event = event;
        this.section = section;
        this.seatNumber = seatNumber;
        this.priceCents = priceCents;
    }

    UUID getId() { return id; }
    String getLabel() { return section + "-" + seatNumber; }
    long getPriceCents() { return priceCents; }
}
