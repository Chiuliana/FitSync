package com.fitsync.metrics.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.metrics.contracts.BodyWeights;
import com.fitsync.metrics.contracts.LatestBodyWeight;
import com.fitsync.metrics.domain.BodyWeight;
import com.fitsync.metrics.domain.BodyWeightId;
import com.fitsync.metrics.domain.ClientId;
import com.fitsync.metrics.domain.Kilograms;
import com.fitsync.metrics.domain.WeighInDate;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** The weigh-in adapter and the public {@code BodyWeights} contract against a real PostgreSQL (FR-14, FR-15). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BodyWeightPersistenceTest {

    private static final Instant MORNING = Instant.parse("2026-12-03T06:45:00Z");

    @Autowired
    JpaBodyWeightRepository weights;

    @Autowired
    BodyWeights contract;

    @Autowired
    JdbcTemplate jdbc;

    private final ClientId owner = new ClientId(UUID.randomUUID());

    @Test
    void theMigrationCreatesTheMetricsSchema() {
        assertThat(jdbc.queryForList("SELECT version FROM metrics.flyway_schema_history WHERE type = 'SQL'",
                String.class)).contains("1");
    }

    @Test
    void savesFindsAndCorrectsAWeighIn() {
        var weighIn = BodyWeight.log(BodyWeightId.newId(), owner, day(3), Kilograms.of("76.4"), MORNING);
        weights.save(weighIn);

        weighIn.correct(Kilograms.of("75.4"), MORNING.plusSeconds(60));
        weights.save(weighIn);

        var found = weights.findByOwnerAndDate(owner, day(3)).orElseThrow();
        assertThat(found.id()).isEqualTo(weighIn.id());
        assertThat(found.weight()).isEqualTo(Kilograms.of("75.4"));
        assertThat(found.loggedAt()).isEqualTo(MORNING.plusSeconds(60));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM metrics.body_weight WHERE owner_id = ?", Integer.class,
                owner.value())).isEqualTo(1);
    }

    @Test
    void readsAPeriodOldestFirstAndTheLatest() {
        weights.save(BodyWeight.log(BodyWeightId.newId(), owner, day(7), Kilograms.of("75.2"), MORNING));
        weights.save(BodyWeight.log(BodyWeightId.newId(), owner, day(1), Kilograms.of("76.0"), MORNING));
        weights.save(BodyWeight.log(BodyWeightId.newId(), owner, day(5), Kilograms.of("75.0"), MORNING));

        assertThat(weights.findByOwnerBetween(owner, day(1), day(5))).extracting(w -> w.date().value().getDayOfMonth())
                .containsExactly(1, 5);
        assertThat(weights.findLatest(owner)).hasValueSatisfying(w -> assertThat(w.date()).isEqualTo(day(7)));
        assertThat(weights.findLatest(new ClientId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void theDatabaseKeepsOneWeighInPerClientAndDay() {
        weights.save(BodyWeight.log(BodyWeightId.newId(), owner, day(3), Kilograms.of("75"), MORNING));

        assertThatThrownBy(() -> weights.save(BodyWeight.log(BodyWeightId.newId(), owner, day(3), Kilograms.of("76"),
                MORNING))).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void otherModulesGetTheLatestWeightThroughTheContract() {
        weights.save(BodyWeight.log(BodyWeightId.newId(), owner, day(6), Kilograms.of("75.8"), MORNING));
        weights.save(BodyWeight.log(BodyWeightId.newId(), owner, day(7), Kilograms.of("75.2"), MORNING));

        assertThat(contract.latest(owner.value())).hasValue(new LatestBodyWeight(owner.value(), day(7).value(),
                new BigDecimal("75.20"), new BigDecimal("75.50")));   // (75.8 + 75.2) / 2
        assertThat(contract.latest(UUID.randomUUID())).isEmpty();
    }

    private static WeighInDate day(int dayOfDecember) {
        return new WeighInDate(LocalDate.of(2026, 12, dayOfDecember));
    }
}
