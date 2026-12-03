package com.fitsync.coaching.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.coaching.domain.AssignmentStatus;
import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.ExerciseId;
import com.fitsync.coaching.domain.PlanAssignment;
import com.fitsync.coaching.domain.PlanAssignmentId;
import com.fitsync.coaching.domain.PlanTemplate;
import com.fitsync.coaching.domain.Prescription;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

/** Clients' copies and their assignments against a real PostgreSQL (FR-17). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaPlanAssignmentRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-07T09:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);
    private static final ExerciseId SQUAT = new ExerciseId(UUID.fromString("e0000000-0000-0000-0000-000000000001"));

    @Autowired
    JpaPlanTemplateRepository templates;

    @Autowired
    JpaPlanAssignmentRepository assignments;

    private final CoachId maria = new CoachId(UUID.randomUUID());
    private final ClientId ana = new ClientId(UUID.randomUUID());
    private final PlanTemplate template = PlanTemplate.builder(maria, "Strength", NOW).week().day("A")
            .exercise(SQUAT, Prescription.of(3, 5)).build().orElseThrow();

    @Test
    void aCopyRemembersItsTemplateAndIsNotInTheCoachsList() {
        templates.add(template);
        var copy = template.deepCopy();
        templates.add(copy);

        assertThat(templates.findById(copy.id()).orElseThrow().copiedFrom()).hasValue(template.id());
        assertThat(templates.findByOwner(maria)).extracting(PlanTemplate::id).containsExactly(template.id());
    }

    @Test
    void savesAnAssignmentAndReplacesItWithANewerOne() {
        templates.add(template);
        var first = assignCopy();
        assertThat(assignments.findActiveByClient(ana)).hasValueSatisfying(found -> {
            assertThat(found.id()).isEqualTo(first.id());
            assertThat(found.startDate()).isEqualTo(TODAY);
            assertThat(found.templateCopyId()).isEqualTo(first.templateCopyId());
        });

        first.replace();
        assignments.save(first);
        var second = assignCopy();

        assertThat(assignments.findActiveByClient(ana)).hasValueSatisfying(found ->
                assertThat(found.id()).isEqualTo(second.id()));
        assertThat(assignments.findActiveByClient(new ClientId(UUID.randomUUID()))).isEmpty();
        assertThat(first.status()).isEqualTo(AssignmentStatus.REPLACED);
    }

    @Test
    void theDatabaseKeepsOneActivePlanPerClient() {
        templates.add(template);
        assignCopy();

        assertThatThrownBy(this::assignCopy).isInstanceOf(DataIntegrityViolationException.class);
    }

    private PlanAssignment assignCopy() {
        var copy = template.deepCopy();
        templates.add(copy);
        var assignment = PlanAssignment.assign(PlanAssignmentId.newId(), maria, ana, copy, TODAY, TODAY, NOW)
                .orElseThrow();
        assignments.save(assignment);
        return assignment;
    }
}
