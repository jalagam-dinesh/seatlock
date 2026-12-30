package com.seatlock.booking;

import com.seatlock.booking.BookingExceptions.EventServiceUnavailableException;
import com.seatlock.booking.BookingExceptions.NotFoundException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Calls the event service. The timeouts stop a slow event service from freezing this one too. */
@Component
class EventClient {

    record EventInfo(UUID id, Instant startsAt, String currency) {}

    record SeatInfo(UUID id, String label, long priceCents) {}

    private final RestClient http;

    EventClient(@Value("${event-service.url}") String baseUrl) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(1));
        requests.setReadTimeout(Duration.ofSeconds(2));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(requests).build();
    }

    EventInfo event(UUID eventId) {
        return fetch("/api/events/{id}", eventId, new ParameterizedTypeReference<>() {});
    }

    List<SeatInfo> seats(UUID eventId) {
        return fetch("/api/events/{id}/seats", eventId, new ParameterizedTypeReference<>() {});
    }

    private <T> T fetch(String path, UUID eventId, ParameterizedTypeReference<T> type) {
        try {
            return http.get().uri(path, eventId).retrieve().body(type);
        } catch (HttpClientErrorException.NotFound e) {
            throw new NotFoundException("Event", eventId);
        } catch (RestClientException e) { // refused, timed out, or a 5xx
            throw new EventServiceUnavailableException(e);
        }
    }
}
