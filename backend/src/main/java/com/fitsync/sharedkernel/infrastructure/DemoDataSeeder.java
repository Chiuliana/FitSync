package com.fitsync.sharedkernel.infrastructure;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Loads the demo data (week 9) when the application starts with the {@code demo} profile, which
 * {@code docker-compose.yml} turns on: five accounts (an administrator among them) with four weeks of workouts,
 * meals, weigh-ins, a coach's plan, friends and challenges (see {@code src/main/resources/demo/demo-data.sql}). Tests and production never use it.
 * <p>
 * It runs once: if the demo coach already exists, it does nothing, so restarting the containers keeps the data as
 * it is. To start again from today's date, remove the database volume ({@code docker compose down -v}).
 * The script is one transaction: it is loaded completely or not at all.
 * <p>
 * The data is written with SQL rather than through the modules' use cases, because it describes the past (workouts
 * weeks ago) while every use case records "now". It lives here, in the shared infrastructure, because it fills the
 * schemas of all modules; no module code depends on it.
 */
@Component
@Profile("demo")
class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    static final String SCRIPT = "demo/demo-data.sql";
    static final String COACH_EMAIL = "maria@fitsync.test";
    /** The password of every demo account; it is only ever stored as a BCrypt hash. */
    static final String PASSWORD = "demo-2026";

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    DemoDataSeeder(JdbcTemplate jdbc, PlatformTransactionManager transactions) {
        this.jdbc = jdbc;
        this.transaction = new TransactionTemplate(transactions);
    }

    @Override
    public void run(ApplicationArguments args) {
        seed();
    }

    /** Loads the demo data unless it is already there; returns whether it loaded it. */
    boolean seed() {
        if (alreadySeeded()) {
            log.info("Demo data already present ({}): nothing to load", COACH_EMAIL);
            return false;
        }
        var sql = script().replace("${passwordHash}", new BCryptPasswordEncoder().encode(PASSWORD));
        transaction.executeWithoutResult(status -> jdbc.execute(sql));
        log.info("Demo data loaded: sign in as {}, ana@fitsync.test, dan@fitsync.test or radu@fitsync.test "
                + "with the password {}", COACH_EMAIL, PASSWORD);
        return true;
    }

    private boolean alreadySeeded() {
        Integer accounts = jdbc.queryForObject("SELECT count(*) FROM identity.user_account WHERE email = ?",
                Integer.class, COACH_EMAIL);
        return accounts != null && accounts > 0;
    }

    private static String script() {
        try {
            return new ClassPathResource(SCRIPT).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the demo data script " + SCRIPT, e);
        }
    }
}
