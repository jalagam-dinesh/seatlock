package com.seatlock.event;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface EventRepository extends JpaRepository<Event, UUID> {

    Page<Event> findByStartsAtAfterOrderByStartsAtAscIdAsc(Instant now, Pageable page);
}
