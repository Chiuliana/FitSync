package com.fitsync.sharedkernel.infrastructure;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * Runs one Flyway migration per module, each in its own PostgreSQL schema with its own history table
 * (specification, section 6, rule 4).
 * <p>
 * Every folder under the base location is a module: {@code db/migration/training/V1__create_exercise.sql}
 * is migrated into the {@code training} schema and recorded in {@code training.flyway_schema_history}.
 * Version numbers are therefore independent per module (Training and Nutrition can both have a V1), and a
 * module can later be extracted together with its migrations. SQL files use unqualified table names:
 * Flyway sets the module's schema as the default.
 * <p>
 * Spring Boot calls this strategy instead of running its single default migration; it still runs before
 * JPA starts, so Hibernate validates against an up-to-date schema.
 */
class ModuleSchemaMigrations implements FlywayMigrationStrategy {

    private static final Logger log = LoggerFactory.getLogger(ModuleSchemaMigrations.class);

    /** A module folder becomes a schema name, so only simple lowercase names are accepted. */
    private static final Pattern MODULE_NAME = Pattern.compile("[a-z][a-z0-9]*");

    private final String baseLocation;

    ModuleSchemaMigrations(String baseLocation) {
        this.baseLocation = Objects.requireNonNull(baseLocation, "baseLocation must not be null");
    }

    @Override
    public void migrate(Flyway configuredByBoot) {
        for (String module : discoverModules()) {
            log.info("Migrating schema '{}' from {}/{}", module, baseLocation, module);
            Flyway.configure()
                    .configuration(configuredByBoot.getConfiguration()) // data source and Boot's settings
                    .schemas(module)                                    // created if missing; first = default
                    .locations("classpath:" + baseLocation + "/" + module)
                    .load()
                    .migrate();
        }
    }

    /** The module folders that contain at least one SQL migration, in alphabetical order. */
    SortedSet<String> discoverModules() {
        SortedSet<String> modules = new TreeSet<>();
        String marker = "/" + baseLocation + "/";
        try {
            Resource[] scripts = new PathMatchingResourcePatternResolver()
                    .getResources("classpath*:" + baseLocation + "/*/*.sql");
            for (Resource script : scripts) {
                String path = script.getURL().toString();
                String afterBase = path.substring(path.lastIndexOf(marker) + marker.length());
                String module = afterBase.substring(0, afterBase.indexOf('/'));
                if (!MODULE_NAME.matcher(module).matches()) {
                    throw new IllegalStateException("Invalid module folder '" + module + "' under " + baseLocation
                            + ": use a lowercase module name such as 'training'");
                }
                modules.add(module);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot scan migrations under " + baseLocation, e);
        }
        return modules;
    }
}
