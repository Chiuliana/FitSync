package com.fitsync;

import org.springframework.boot.SpringApplication;

/**
 * Runs the application locally with a throwaway PostgreSQL from Testcontainers, without docker-compose.
 * Start it from the IDE (it lives in src/test so it never reaches the production jar).
 */
public class TestFitSyncApplication {

    public static void main(String[] args) {
        SpringApplication.from(FitSyncApplication::main).with(TestcontainersConfiguration.class).run(args);
    }
}
