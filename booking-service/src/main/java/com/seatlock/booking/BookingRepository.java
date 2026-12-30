package com.seatlock.booking;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface BookingRepository extends JpaRepository<Booking, UUID> {

    @Query("select s.seatId from BookedSeat s where s.eventId = :eventId and s.active = true")
    List<UUID> findTakenSeatIds(UUID eventId);
}
