package com.seatlock.booking;

import org.springframework.boot.SpringApplication;

/** Runs the service without Docker: mvnw spring-boot:test-run. Data is lost when it stops. */
class LocalBookingService {

    public static void main(String[] args) {
        SpringApplication.from(BookingServiceApplication::main).with(TestDatabase.class).run(args);
    }
}
