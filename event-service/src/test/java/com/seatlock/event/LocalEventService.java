package com.seatlock.event;

import org.springframework.boot.SpringApplication;

/** Runs the service without Docker: mvnw spring-boot:test-run. Data is lost when it stops. */
class LocalEventService {

    public static void main(String[] args) {
        SpringApplication.from(EventServiceApplication::main).with(TestDatabase.class).run(args);
    }
}
