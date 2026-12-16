package com.fitsync.social.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.social.domain.Challenge;
import com.fitsync.social.domain.ChallengeFinished;
import com.fitsync.social.domain.ChallengeGoal;
import com.fitsync.social.domain.ChallengeId;
import com.fitsync.social.domain.ChallengeParticipant;
import com.fitsync.social.domain.ChallengeStarted;
import com.fitsync.social.domain.ChallengeStatus;
import com.fitsync.social.domain.ParticipantStatus;
import com.fitsync.social.domain.UserId;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * FR-22: workouts counted in active challenges, and the scheduled run that starts and finishes challenges by date,
 * with the day chosen by a fixed {@link Clock}.
 */
class ChallengeProgressHandlersTest {

    private static final UserId ANA = new UserId(UUID.randomUUID());
    private static final UserId DAN = new UserId(UUID.randomUUID());
    private static final UserId EVE = new UserId(UUID.randomUUID());
    private static final LocalDate START = LocalDate.of(2026, 12, 21);
    private static final ChallengeGoal TWO_IN_SEVEN_DAYS = ChallengeGoal.workoutsInDays(2, 7).orElseThrow();
    private static final Instant CREATED = Instant.parse("2026-12-15T10:00:00Z");

    private final InMemoryChallenges challenges = new InMemoryChallenges();
    private final List<DomainEvent> published = new ArrayList<>();
    private final DomainEventDispatcher events = published::add;

    @Test
    void aWorkoutCountsInEveryChallengeOfTheClientThatIsNotOver() {
        var withDan = store(ChallengeStatus.ACTIVE, ANA, DAN);
        var withEve = store(ChallengeStatus.ACTIVE, ANA, EVE);
        var over = store(ChallengeStatus.FINISHED, ANA, DAN);
        var record = new RecordChallengeWorkoutHandler(challenges, clockAt("2026-12-22T09:00:00Z"));

        int counted = record.handle(new RecordChallengeWorkoutCommand(ANA.value(), Instant.parse("2026-12-22T18:30:00Z")));

        assertThat(counted).isEqualTo(2);
        assertThat(workoutsOf(withDan, ANA)).isEqualTo(1);
        assertThat(workoutsOf(withEve, ANA)).isEqualTo(1);
        assertThat(workoutsOf(over, ANA)).isZero();
        assertThat(challenges.saves).isEqualTo(2);
        assertThat(record.commandType()).isEqualTo(RecordChallengeWorkoutCommand.class);
    }

    @Test
    void aWorkoutDoneOnTheFirstDayBeforeTheJobRunsIsKept() {
        var challenge = store(ChallengeStatus.INVITING, ANA, DAN);
        var record = new RecordChallengeWorkoutHandler(challenges, clockAt("2026-12-21T10:50:00Z"));

        assertThat(record.handle(new RecordChallengeWorkoutCommand(DAN.value(), Instant.parse("2026-12-21T10:50:00Z"))))
                .isEqualTo(1);
        advanceOn("2026-12-21T11:05:00Z");

        assertThat(statusOf(challenge)).isEqualTo(ChallengeStatus.ACTIVE);
        assertThat(workoutsOf(challenge, DAN)).isEqualTo(1);
    }

    @Test
    void aWorkoutOutsideTheDatesDoesNotCount() {
        var challenge = store(ChallengeStatus.ACTIVE, ANA, DAN);
        var record = new RecordChallengeWorkoutHandler(challenges, clockAt("2026-12-28T00:02:00Z"));

        // the end date is 27 December; the job has not closed the challenge yet
        int counted = record.handle(new RecordChallengeWorkoutCommand(DAN.value(), Instant.parse("2026-12-28T00:01:00Z")));

        assertThat(counted).isZero();
        assertThat(workoutsOf(challenge, DAN)).isZero();
        assertThat(challenges.saves).isZero();
    }

    @Test
    void onTheStartDateChallengesStartOrAreCalledOff() {
        var ready = store(ChallengeStatus.INVITING, ANA, DAN);
        var alone = store(ChallengeStatus.DRAFT, ANA);
        var later = Challenge.reconstitute(ChallengeId.newId(), ANA, TWO_IN_SEVEN_DAYS, START.plusDays(1), CREATED,
                ChallengeStatus.INVITING, List.of(joined(ANA), joined(DAN)));
        challenges.save(later);

        var outcome = advanceOn("2026-12-21T00:05:00Z");

        assertThat(outcome).isEqualTo(new AdvanceChallengesCommand.Outcome(1, 1, 0));
        assertThat(statusOf(ready)).isEqualTo(ChallengeStatus.ACTIVE);
        assertThat(statusOf(alone)).isEqualTo(ChallengeStatus.CANCELLED);
        assertThat(statusOf(later)).isEqualTo(ChallengeStatus.INVITING);           // starts tomorrow
        assertThat(published).singleElement().isInstanceOf(ChallengeStarted.class);
    }

    @Test
    void afterTheEndDateActiveChallengesFinish() {
        var challenge = store(ChallengeStatus.ACTIVE, ANA, DAN);
        var record = new RecordChallengeWorkoutHandler(challenges, clockAt("2026-12-27T20:00:00Z"));
        record.handle(new RecordChallengeWorkoutCommand(DAN.value(), Instant.parse("2026-12-22T18:00:00Z")));
        record.handle(new RecordChallengeWorkoutCommand(DAN.value(), Instant.parse("2026-12-27T18:00:00Z")));

        assertThat(advanceOn("2026-12-27T23:05:00Z")).isEqualTo(new AdvanceChallengesCommand.Outcome(0, 0, 0));
        assertThat(statusOf(challenge)).isEqualTo(ChallengeStatus.ACTIVE);        // the last day is not over yet

        assertThat(advanceOn("2026-12-28T00:05:00Z")).isEqualTo(new AdvanceChallengesCommand.Outcome(0, 0, 1));
        assertThat(statusOf(challenge)).isEqualTo(ChallengeStatus.FINISHED);
        assertThat(published).singleElement().isEqualTo(new ChallengeFinished(challenge, List.of(ANA, DAN),
                List.of(DAN), Instant.parse("2026-12-28T00:05:00Z")));
    }

    @Test
    void runningAgainChangesNothing() {
        store(ChallengeStatus.INVITING, ANA, DAN);
        advanceOn("2026-12-21T00:05:00Z");
        published.clear();

        assertThat(advanceOn("2026-12-21T01:05:00Z")).isEqualTo(new AdvanceChallengesCommand.Outcome(0, 0, 0));
        assertThat(published).isEmpty();
    }

    private AdvanceChallengesCommand.Outcome advanceOn(String instant) {
        var handler = new AdvanceChallengesHandler(challenges, events, clockAt(instant));
        assertThat(handler.commandType()).isEqualTo(AdvanceChallengesCommand.class);
        return handler.handle(new AdvanceChallengesCommand());
    }

    /** A challenge from {@code START}, 2 workouts in 7 days, in the given stage; everybody listed has joined. */
    private ChallengeId store(ChallengeStatus status, UserId creator, UserId... others) {
        var participants = new ArrayList<ChallengeParticipant>();
        participants.add(joined(creator));
        for (UserId other : others) {
            participants.add(joined(other));
        }
        var challenge = Challenge.reconstitute(ChallengeId.newId(), creator, TWO_IN_SEVEN_DAYS, START, CREATED, status,
                participants);
        challenges.saved.put(challenge.id(), challenge);
        return challenge.id();
    }

    private ChallengeStatus statusOf(ChallengeId id) {
        return challenges.findById(id).orElseThrow().status();
    }

    private ChallengeStatus statusOf(Challenge challenge) {
        return statusOf(challenge.id());
    }

    private int workoutsOf(ChallengeId id, UserId user) {
        return challenges.findById(id).orElseThrow().participants().stream()
                .filter(p -> p.userId().equals(user)).findFirst().orElseThrow().workouts();
    }

    private static ChallengeParticipant joined(UserId user) {
        return ChallengeParticipant.reconstitute(user, ParticipantStatus.JOINED, 0);
    }

    private static Clock clockAt(String instant) {
        return Clock.fixed(Instant.parse(instant), ZoneOffset.UTC);
    }
}
