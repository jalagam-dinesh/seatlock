package com.seatlock.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.seatlock.booking.BookingDtos.CreateBookingRequest;
import com.seatlock.booking.BookingExceptions.EventServiceUnavailableException;
import com.seatlock.booking.BookingExceptions.SeatTakenException;
import com.seatlock.booking.EventClient.EventInfo;
import com.seatlock.booking.EventClient.SeatInfo;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class BookingApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    BookingService service;
    @MockitoBean
    EventClient events;

    final UUID eventId = UUID.randomUUID();
    final UUID seat1 = UUID.randomUUID();
    final UUID seat2 = UUID.randomUUID();

    @BeforeEach
    void anEventWithTwoSeats() {
        when(events.event(eventId)).thenReturn(new EventInfo(eventId, Instant.now().plus(Duration.ofDays(1)), "USD"));
        when(events.seats(eventId)).thenReturn(
                List.of(new SeatInfo(seat1, "A-1", 5000), new SeatInfo(seat2, "A-2", 3000)));
    }

    private ResultActions book(UUID... seatIds) throws Exception {
        String ids = Stream.of(seatIds).map(id -> "\"" + id + "\"").collect(Collectors.joining(","));
        return mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(
                "{\"customerId\":\"%s\",\"eventId\":\"%s\",\"seatIds\":[%s]}".formatted(UUID.randomUUID(), eventId, ids)));
    }

    private String bookAndGetUrl(UUID... seatIds) throws Exception {
        return book(seatIds).andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
    }

    @Test
    void booksSeatsAtTheEventServicesPrice() throws Exception {
        String url = bookAndGetUrl(seat1, seat2);

        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.totalCents").value(8000))
                .andExpect(jsonPath("$.seats.length()").value(2));
        mvc.perform(get("/api/bookings/taken-seats?eventId=" + eventId)).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void savesNothingWhenOneOfTheSeatsIsTaken() throws Exception {
        bookAndGetUrl(seat1);
        book(seat1, seat2).andExpect(status().isConflict());
        book(seat2).andExpect(status().isCreated()); // seat2 was not left half-booked
    }

    @Test
    void rejectsBadRequests() throws Exception {
        book().andExpect(status().isBadRequest());
        book(UUID.randomUUID()).andExpect(status().is(422));
        mvc.perform(get("/api/bookings/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    @Test
    void rejectsAnEventThatHasStarted() throws Exception {
        when(events.event(eventId)).thenReturn(new EventInfo(eventId, Instant.now().minusSeconds(1), "USD"));
        book(seat1).andExpect(status().is(422));
    }

    @Test
    void returns503WhenTheEventServiceIsDown() throws Exception {
        when(events.event(eventId)).thenThrow(new EventServiceUnavailableException(null));
        book(seat1).andExpect(status().isServiceUnavailable());
    }

    @Test
    void sellsASeatOnceWhenFiftyCustomersWantIt() throws Exception {
        assertThat(race(50, seat1)).isEqualTo(1);
    }

    @Test
    void doesNotDeadlockWhenSeatsArriveInDifferentOrders() throws Exception {
        // A deadlock needs unlucky timing, so run many short races, each on two fresh seats.
        for (int round = 0; round < 25; round++) {
            var a = new SeatInfo(UUID.randomUUID(), "A-1", 5000);
            var b = new SeatInfo(UUID.randomUUID(), "A-2", 3000);
            var calls = new AtomicInteger();
            when(events.seats(eventId)).thenAnswer(
                    call -> calls.getAndIncrement() % 2 == 0 ? List.of(a, b) : List.of(b, a));

            assertThat(race(8, a.id(), b.id())).isEqualTo(1);
        }
    }

    /** Fires all bookings at once and returns how many won. Any error except "seat taken" fails the test. */
    private int race(int customers, UUID... seatIds) throws Exception {
        var start = new CountDownLatch(1);
        List<Future<Boolean>> attempts = new ArrayList<>();
        try (var pool = Executors.newFixedThreadPool(customers)) {
            for (int i = 0; i < customers; i++) {
                var request = new CreateBookingRequest(UUID.randomUUID(), eventId, Set.of(seatIds));
                Callable<Boolean> attempt = () -> {
                    start.await();
                    try {
                        service.create(request);
                        return true;
                    } catch (SeatTakenException e) {
                        return false;
                    }
                };
                attempts.add(pool.submit(attempt));
            }
            start.countDown();
        }
        int winners = 0;
        for (var attempt : attempts) {
            if (attempt.get()) winners++;
        }
        return winners;
    }

    @Nested
//    @Disabled("Phase 1 exercise: implement Booking.cancel(), then delete this line")
    class Cancelling {

        @Test
        void marksTheBookingCancelled() throws Exception {
            String url = bookAndGetUrl(seat1);
            mvc.perform(post(url + "/cancel")).andExpect(status().isOk());
            mvc.perform(get(url))
                    .andExpect(jsonPath("$.status").value("CANCELLED"))
                    .andExpect(jsonPath("$.cancelledAt").isNotEmpty());
        }

        @Test
        void letsSomeoneElseBookTheSeats() throws Exception {
            String url = bookAndGetUrl(seat1, seat2);
            mvc.perform(post(url + "/cancel")).andExpect(status().isOk());
            book(seat1, seat2).andExpect(status().isCreated());
        }

        @Test
        void isSafeToRepeat() throws Exception {
            String url = bookAndGetUrl(seat1);
            mvc.perform(post(url + "/cancel")).andExpect(status().isOk());
            String first = mvc.perform(get(url)).andReturn().getResponse().getContentAsString();

            mvc.perform(post(url + "/cancel")).andExpect(status().isOk());
            String second = mvc.perform(get(url)).andReturn().getResponse().getContentAsString();
            assertThat(second).isEqualTo(first); // cancelledAt must not move
        }
    }
}
