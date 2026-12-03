package com.fitsync.coaching.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-17: a client's copy of a plan, assigned from a start date. */
class PlanAssignmentTest {

    private static final CoachId MARIA = new CoachId(UUID.randomUUID());
    private static final ClientId ANA = new ClientId(UUID.randomUUID());
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);
    private static final Instant NOW = Instant.parse("2026-12-07T09:00:00Z");

    private final PlanTemplate template = PlanTemplate.builder(MARIA, "Plan", NOW).week().day("A")
            .exercise(new ExerciseId(UUID.randomUUID()), Prescription.of(3, 5)).build().orElseThrow();

    @Test
    void assigningRecordsPlanAssigned() {
        var copy = template.deepCopy();
        var id = PlanAssignmentId.newId();

        var assignment = PlanAssignment.assign(id, MARIA, ANA, copy, TODAY.plusDays(7), TODAY, NOW).orElseThrow();

        assertThat(assignment.isActive()).isTrue();
        assertThat(assignment.templateCopyId()).isEqualTo(copy.id());
        assertThat(assignment.startDate()).isEqualTo(TODAY.plusDays(7));
        assertThat(assignment.pullDomainEvents()).containsExactly(
                new PlanAssigned(id, MARIA, ANA, copy.id(), TODAY.plusDays(7), NOW));
    }

    @Test
    void thePlanStartsFromYesterdayToNinetyDaysAhead() {
        assertThat(assign(TODAY.minusDays(1)).isSuccess()).isTrue();
        assertThat(assign(TODAY.plusDays(PlanAssignment.MAX_DAYS_AHEAD)).isSuccess()).isTrue();
        assertThat(assign(TODAY.minusDays(2))).isEqualTo(Result.failure(CoachingErrors.START_DATE_INVALID));
        assertThat(assign(TODAY.plusDays(PlanAssignment.MAX_DAYS_AHEAD + 1)))
                .isEqualTo(Result.failure(CoachingErrors.START_DATE_INVALID));
    }

    @Test
    void aClientIsGivenTheCoachsCopyNeverTheTemplateItself() {
        assertThatIllegalArgumentException().isThrownBy(() -> PlanAssignment.assign(PlanAssignmentId.newId(), MARIA,
                ANA, template, TODAY, TODAY, NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> PlanAssignment.assign(PlanAssignmentId.newId(),
                new CoachId(UUID.randomUUID()), ANA, template.deepCopy(), TODAY, TODAY, NOW));
    }

    @Test
    void aNewerPlanReplacesTheOldOne() {
        var assignment = assign(TODAY).orElseThrow();

        assignment.replace();

        assertThat(assignment.isActive()).isFalse();
        assertThat(assignment.status()).isEqualTo(AssignmentStatus.REPLACED);
    }

    private Result<PlanAssignment> assign(LocalDate start) {
        return PlanAssignment.assign(PlanAssignmentId.newId(), MARIA, ANA, template.deepCopy(), start, TODAY, NOW);
    }
}
