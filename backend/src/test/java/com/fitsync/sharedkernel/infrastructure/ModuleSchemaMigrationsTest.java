package com.fitsync.sharedkernel.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.TestcontainersConfiguration;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Specification, section 6, rule 4: each module has its own schema and its own Flyway history.
 * <p>
 * Uses two test modules under {@code src/test/resources/db/test-migration}: both start at V1 and both
 * create a table called {@code note}; beta also has a V2. If migrations were shared, they would clash.
 */
@Testcontainers
class ModuleSchemaMigrationsTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(TestcontainersConfiguration.POSTGRES_IMAGE);

    private static final ModuleSchemaMigrations MIGRATIONS = new ModuleSchemaMigrations("db/test-migration");

    @BeforeAll
    static void migrate() {
        // The same kind of Flyway object Spring Boot would build and pass to the strategy.
        Flyway configuredByBoot = Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .load();
        MIGRATIONS.migrate(configuredByBoot);
    }

    @Test
    void discoversOneModulePerFolder() {
        assertThat(MIGRATIONS.discoverModules()).containsExactly("alpha", "beta");
    }

    @Test
    void eachModuleGetsItsOwnSchemaWithItsOwnTables() throws SQLException {
        assertThat(query("SELECT table_name FROM information_schema.tables WHERE table_schema = 'alpha'"))
                .containsExactlyInAnyOrder("note", "flyway_schema_history");
        assertThat(query("SELECT table_name FROM information_schema.tables WHERE table_schema = 'beta'"))
                .containsExactlyInAnyOrder("note", "tag", "flyway_schema_history");
    }

    @Test
    void eachModuleKeepsItsOwnIndependentVersionHistory() throws SQLException {
        assertThat(query("SELECT version FROM alpha.flyway_schema_history WHERE type = 'SQL' AND success ORDER BY installed_rank"))
                .containsExactly("1");
        assertThat(query("SELECT version FROM beta.flyway_schema_history WHERE type = 'SQL' AND success ORDER BY installed_rank"))
                .containsExactly("1", "2");
    }

    @Test
    void runningAgainChangesNothing() throws SQLException {
        migrate();

        assertThat(query("SELECT version FROM beta.flyway_schema_history WHERE type = 'SQL' AND success ORDER BY installed_rank"))
                .containsExactly("1", "2");
    }

    private static List<String> query(String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                     POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             var statement = connection.createStatement();
             var rows = statement.executeQuery(sql)) {
            List<String> values = new ArrayList<>();
            while (rows.next()) {
                values.add(rows.getString(1));
            }
            return values;
        }
    }
}
