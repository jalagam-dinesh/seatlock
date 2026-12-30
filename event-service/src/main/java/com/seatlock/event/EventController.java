package com.seatlock.event;

import com.seatlock.event.EventDtos.CreateEventRequest;
import com.seatlock.event.EventDtos.EventResponse;
import com.seatlock.event.EventDtos.PageResponse;
import com.seatlock.event.EventDtos.SeatResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
class EventController {

    private final EventService service;

    EventController(EventService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<EventResponse> create(@Valid @RequestBody CreateEventRequest request) {
        var event = service.create(request);
        return ResponseEntity.created(URI.create("/api/events/" + event.id())).body(event);
    }

    @GetMapping
    PageResponse<EventResponse> upcoming(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.upcoming(page, size);
    }

    @GetMapping("/{id}")
    EventResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping("/{id}/seats")
    List<SeatResponse> seats(@PathVariable UUID id) {
        return service.seatsOf(id);
    }
}
