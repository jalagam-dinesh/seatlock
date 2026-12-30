package com.seatlock.event;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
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
@Table(name = "events")
class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String name;
    private String venue;
    private Instant startsAt;
    private String currency;
    private Instant createdAt;

    @OneToMany(mappedBy = "event", cascade = CascadeType.PERSIST)
    private List<Seat> seats = new ArrayList<>();

    protected Event() {} // required by JPA

    Event(String name, String venue, Instant startsAt, String currency) {
        this.name = name;
        this.venue = venue;
        this.startsAt = startsAt;
        this.currency = currency;
        this.createdAt = Instant.now();
    }

    void addSection(String section, int seatCount, long priceCents) {
        for (int number = 1; number <= seatCount; number++) {
            seats.add(new Seat(this, section, number, priceCents));
        }
    }

    UUID getId() { return id; }
    String getName() { return name; }
    String getVenue() { return venue; }
    Instant getStartsAt() { return startsAt; }
    String getCurrency() { return currency; }
}
