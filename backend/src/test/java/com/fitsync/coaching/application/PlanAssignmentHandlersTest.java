package com.fitsync.coaching.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachClientId;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.ExerciseId;
import com.fitsync.coaching.domain.PlanAssigned;
import com.fitsync.coaching.domain.PlanAssignment;
import com.fitsync.coaching.domain.PlanAssignmentRepository;
import com.fitsync.coaching.domain.PlanTemplate;
import com.fitsync.coaching.domain.PlanTemplateId;
import com.fitsync.coaching.domain.PlanTemplateRepository;
import com.fitsync.coaching.domain.Prescription;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-17: assigning a personalised copy of a template to one of the coach's clients, and the client's plan. */
class PlanAssignmentHandlersTest {

    private static final UUID MARIA = UUID.randomUUID();
    private static final UUID ANA = UUID.randomUUID();
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-07T09:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);
    private static final ExerciseId SQUAT = new ExerciseId(UUID.randomUUID());

    private final InMemoryTemplates templates = new InMemoryTemplates();
    private final InMemoryAssignments assignments = new InMemoryAssignments();
    private final Map<CoachClientId, CoachClient> links = new LinkedHashMap<>();
    private final List<DomainEvent> dispatched = new ArrayList<>();
    private final AssignPlanHandler assign = new AssignPlanHandler(templates, assignments, new LinkFake(),
            dispatched::add, CLOCK);
    private final GetMyPlanHandler myPlan = new GetMyPlanHandler(assignments, templates);
    private final PlanTemplate template = PlanTemplate.builder(new CoachId(MARIA), "Strength", CLOCK.instant())
            .week().day("A").exercise(SQUAT, Prescription.of(3, 5)).build().orElseThrow();
    private final UUID squatInTemplate = template.weeks().getFirst().days().getFirst().exercises().getFirst().id()
            .value();

    PlanAssignmentHandlersTest() {
        templates.add(template);
    }

    @Test
    void theClientGetsAPersonalisedCopyAndTheTemplateStaysAsItWas() {
        anaIsMariasClient();

        var assigned = assign.handle(command(TODAY.plusDays(1),
                new AssignPlanCommand.Change(squatInTemplate, 4, 3, null))).orElseThrow();

        assertThat(assigned.templateId()).isEqualTo(template.id().value());
        assertThat(assigned.plan().id()).isNotEqualTo(template.id().value());
        assertThat(assigned.startDate()).isEqualTo(TODAY.plusDays(1));
        assertThat(assigned.status()).isEqualTo("ACTIVE");
        var squat = assigned.plan().weeks().getFirst().days().getFirst().exercises().getFirst();
        assertThat(List.of(squat.sets(), squat.minReps(), squat.maxReps())).containsExactly(4, 3, 3);
        assertThat(templates.findById(template.id()).orElseThrow().weeks().getFirst().days().getFirst().exercises()
                .getFirst().prescription()).isEqualTo(Prescription.of(3, 5));
        assertThat(dispatched).singleElement().isInstanceOf(PlanAssigned.class);
        assertThat(myPlan.handle(ANA).orElseThrow()).isEqualTo(assigned);
    }

    @Test
    void theStartIsTodayWhenLeftOutAndANewPlanReplacesTheOld() {
        anaIsMariasClient();
        var first = assign.handle(command(null)).orElseThrow();

        var second = assign.handle(command(null)).orElseThrow();

        assertThat(first.startDate()).isEqualTo(TODAY);
        assertThat(myPlan.handle(ANA).orElseThrow().id()).isEqualTo(second.id());
        assertThat(assignments.saved.get(first.id()).isActive()).isFalse();
    }

    @Test
    void onlyAnActiveClientOfTheCoachGetsAPlan() {
        assertRefused(command(null), CoachingErrors.CLIENT_NOT_LINKED);                       // no link at all
        var pending = CoachClient.invite(CoachClientId.newId(), new CoachId(MARIA), new ClientId(ANA),
                CLOCK.instant());
        links.put(pending.id(), pending);
        assertRefused(command(null), CoachingErrors.CLIENT_NOT_LINKED);                       // not accepted yet
        assertRefused(new AssignPlanCommand(MARIA, template.id().value(), null, null, null),
                CoachingErrors.CLIENT_NOT_LINKED);
        assertThat(myPlan.handle(ANA)).isEqualTo(Result.failure(CoachingErrors.PLAN_NOT_ASSIGNED));
    }

    @Test
    void refusesAWrongTemplateOrChangeAndSavesNothing() {
        anaIsMariasClient();

        assertRefused(new AssignPlanCommand(UUID.randomUUID(), template.id().value(), ANA, null, null),
                CoachingErrors.TEMPLATE_NOT_FOUND);                                               // another coach
        assertRefused(new AssignPlanCommand(MARIA, UUID.randomUUID(), ANA, null, null),
                CoachingErrors.TEMPLATE_NOT_FOUND);
        var copy = template.deepCopy();
        templates.add(copy);
        assertRefused(new AssignPlanCommand(MARIA, copy.id().value(), ANA, null, null),
                CoachingErrors.TEMPLATE_NOT_FOUND);                                               // a copy is not a template
        assertRefused(command(null, new AssignPlanCommand.Change(UUID.randomUUID(), 3, 5, null)),
                CoachingErrors.PLAN_EXERCISE_NOT_FOUND);
        assertRefused(command(null, (AssignPlanCommand.Change) null), CoachingErrors.PLAN_EXERCISE_NOT_FOUND);
        assertRefused(command(null, new AssignPlanCommand.Change(squatInTemplate, 0, 5, null)),
                CoachingErrors.PRESCRIPTION_INVALID);
        assertRefused(command(TODAY.minusDays(5)), CoachingErrors.START_DATE_INVALID);

        assertThat(assignments.saved).isEmpty();
        assertThat(templates.saved).hasSize(2);                                                   // the template, the test's copy
        assertThat(dispatched).isEmpty();
    }

    private void anaIsMariasClient() {
        var link = CoachClient.invite(CoachClientId.newId(), new CoachId(MARIA), new ClientId(ANA), CLOCK.instant());
        link.accept(CLOCK.instant());
        links.put(link.id(), link);
    }

    private AssignPlanCommand command(LocalDate start, AssignPlanCommand.Change... changes) {
        return new AssignPlanCommand(MARIA, template.id().value(), ANA, start, Arrays.asList(changes));
    }

    private void assertRefused(AssignPlanCommand command, DomainError error) {
        assertThat(assign.handle(command)).isEqualTo(Result.failure(error));
    }

    private final class LinkFake implements CoachClientRepository {
        @Override
        public void save(CoachClient link) {
            links.put(link.id(), link);
        }

        @Override
        public Optional<CoachClient> findById(CoachClientId id) {
            return Optional.ofNullable(links.get(id));
        }

        @Override
        public List<CoachClient> findByCoach(CoachId coach) {
            return links.values().stream().filter(link -> link.coachId().equals(coach)).toList();
        }

        @Override
        public List<CoachClient> findByClient(ClientId client) {
            return links.values().stream().filter(link -> link.clientId().equals(client)).toList();
        }

        @Override
        public Optional<CoachClient> findLive(CoachId coach, ClientId client) {
            return links.values().stream().filter(link -> link.coachId().equals(coach)
                    && link.clientId().equals(client) && link.status().isLive()).findFirst();
        }

        @Override
        public Optional<CoachClient> findActiveByClient(ClientId client) {
            return links.values().stream().filter(link -> link.clientId().equals(client) && link.isActive())
                    .findFirst();
        }
    }

    private static final class InMemoryTemplates implements PlanTemplateRepository {
        final Map<PlanTemplateId, PlanTemplate> saved = new LinkedHashMap<>();

        @Override
        public void add(PlanTemplate template) {
            saved.put(template.id(), template);
        }

        @Override
        public Optional<PlanTemplate> findById(PlanTemplateId id) {
            return Optional.ofNullable(saved.get(id));
        }

        @Override
        public List<PlanTemplate> findByOwner(CoachId owner) {
            return saved.values().stream().filter(template -> template.isOwnedBy(owner) && !template.isCopy())
                    .toList();
        }
    }

    private static final class InMemoryAssignments implements PlanAssignmentRepository {
        final Map<UUID, PlanAssignment> saved = new LinkedHashMap<>();

        @Override
        public void save(PlanAssignment assignment) {
            saved.put(assignment.id().value(), assignment);
        }

        @Override
        public Optional<PlanAssignment> findActiveByClient(ClientId client) {
            return saved.values().stream().filter(a -> a.clientId().equals(client) && a.isActive()).findFirst();
        }
    }
}
