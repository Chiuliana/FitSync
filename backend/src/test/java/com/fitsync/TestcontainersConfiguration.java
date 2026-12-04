package com.fitsync;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Starts throwaway containers in Docker for integration tests, with the same images as docker-compose.yml:
 * PostgreSQL, and Mailpit, which catches the emails the backend sends (FR-24).
 * {@code @ServiceConnection} points Spring's data source at PostgreSQL, and the {@link DynamicPropertyRegistrar}
 * points {@code spring.mail.*} at Mailpit, so no address is configured by hand.
 * Spring caches the test context, so all tests that import this class share the same containers.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    public static final DockerImageName POSTGRES_IMAGE = DockerImageName.parse("postgres:17-alpine");
    public static final DockerImageName MAILPIT_IMAGE = DockerImageName.parse("axllent/mailpit:v1.34");
    static final int SMTP_PORT = 1025;
    static final int HTTP_PORT = 8025;

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(POSTGRES_IMAGE);
    }

    @Bean
    MailpitContainer mailpitContainer() {
        return new MailpitContainer();
    }

    @Bean
    DynamicPropertyRegistrar mailpitProperties(MailpitContainer mailpit) {
        return registry -> {
            registry.add("spring.mail.host", mailpit::getHost);
            registry.add("spring.mail.port", () -> mailpit.getMappedPort(SMTP_PORT));
        };
    }

    /** Mailpit: SMTP on 1025, and an HTTP API on 8025 that tests use to read the emails that arrived. */
    public static class MailpitContainer extends GenericContainer<MailpitContainer> {

        MailpitContainer() {
            super(MAILPIT_IMAGE);
            withExposedPorts(SMTP_PORT, HTTP_PORT);
            waitingFor(Wait.forHttp("/livez").forPort(HTTP_PORT));
        }

        /** The base address of Mailpit's API, e.g. {@code http://localhost:55123}. */
        public String apiUrl() {
            return "http://" + getHost() + ":" + getMappedPort(HTTP_PORT);
        }
    }
}
