package com.fitsync;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** The whole application starts against a real PostgreSQL: all beans, Flyway and JPA are wired correctly. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FitSyncApplicationTests {

    @Test
    void contextLoads() {
    }
}
