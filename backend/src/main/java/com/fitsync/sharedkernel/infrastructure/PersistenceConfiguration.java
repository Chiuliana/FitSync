package com.fitsync.sharedkernel.infrastructure;

import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Database setup shared by all modules. */
@Configuration(proxyBeanMethods = false)
class PersistenceConfiguration {

    /** Where each module keeps its migrations: {@code src/main/resources/db/migration/<module>/}. */
    static final String MIGRATIONS_LOCATION = "db/migration";

    @Bean
    FlywayMigrationStrategy moduleSchemaMigrations() {
        return new ModuleSchemaMigrations(MIGRATIONS_LOCATION);
    }
}
