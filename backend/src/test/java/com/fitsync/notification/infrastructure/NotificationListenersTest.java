package com.fitsync.notification.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.coaching.contracts.PlanAssigned;
import com.fitsync.identity.contracts.Accounts;
import com.fitsync.notification.application.NotifyCommand;
import com.fitsync.notification.domain.NotificationType;
import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.DomainEventHandler;
import com.fitsync.social.contracts.ChallengeFinished;
import com.fitsync.social.contracts.ChallengeInvited;
import com.fitsync.training.contracts.ExerciseSummary;
import com.fitsync.training.contracts.Exercises;
import com.fitsync.training.contracts.PersonalRecordAchieved;
import com.fitsync.training.contracts.ProgressionSuggested;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** FR-24: each of the five public events becomes notifications, one per person to tell, in plain words. */
class NotificationListenersTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID DAN = UUID.randomUUID();
    private static final UUID MARIA = UUID.randomUUID();
    private static final UUID BENCH = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-22T18:00:00Z");
    private static final Map<UUID, String> EMAILS = Map.of(ANA, "ana@example.com", MARIA, "maria@example.com");

    private final List<NotifyCommand> sent = new ArrayList<>();
    private final CommandDispatcher commands = new CommandDispatcher() {
        @Override
        @SuppressWarnings("unchecked")
        public <R> R dispatch(Command<R> command) {
            sent.add((NotifyCommand) command);
            return (R) UUID.randomUUID();
        }
    };
    private final Accounts accounts = new Accounts() {
        @Override
        public Optional<UUID> findClientByEmail(String email) {
            return Optional.empty();
        }

        @Override
        public Map<UUID, String> emailsOf(Collection<UUID> userIds) {
            return EMAILS.entrySet().stream().filter(e -> userIds.contains(e.getKey()))
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        }
    };
    private final Exercises exercises = ids -> ids.contains(BENCH)
            ? List.of(new ExerciseSummary(BENCH, "Bench Press", "BARBELL")) : List.of();
    private final NotificationListeners listeners = new NotificationListeners(commands, accounts, exercises);

    @Test
    void newPlan() {
        handle(listeners.notifyNewPlan(), new PlanAssigned(UUID.randomUUID(), MARIA, ANA, LocalDate.of(2026, 12, 28), NOW));

        assertThat(sent).containsExactly(new NotifyCommand(ANA, NotificationType.NEW_PLAN, "New plan from your coach",
                "maria@example.com assigned you a new plan, starting on 2026-12-28. Open FitSync to see it.", MARIA));
    }

    @Test
    void personalRecord() {
        handle(listeners.notifyPersonalRecord(), new PersonalRecordAchieved(ANA, BENCH, "MAX_WEIGHT",
                new BigDecimal("80.00"), new BigDecimal("85.00"), NOW));

        assertThat(sent).containsExactly(new NotifyCommand(ANA, NotificationType.PERSONAL_RECORD,
                "New personal record: Bench Press",
                "You lifted 85 kg on Bench Press, beating your record of 80 kg. Well done!"));
    }

    @Test
    void progressionSuggestion() {
        handle(listeners.notifyProgressionSuggestion(), new ProgressionSuggested(UUID.randomUUID(), ANA, BENCH,
                new BigDecimal("82.50"), 5, "TOO_HARD", NOW));

        assertThat(sent).containsExactly(new NotifyCommand(ANA, NotificationType.PROGRESSION_SUGGESTION,
                "Next target for Bench Press", "Next time on Bench Press, aim for 82.5 kg × 5 (too hard)."));
    }

    @Test
    void challengeInvitation() {
        handle(listeners.notifyChallengeInvitation(), new ChallengeInvited(UUID.randomUUID(), ANA, DAN, 12, 30,
                LocalDate.of(2026, 12, 28), NOW));

        assertThat(sent).containsExactly(new NotifyCommand(DAN, NotificationType.CHALLENGE_INVITATION,
                "Challenge invitation from ana@example.com",
                "ana@example.com invited you to a challenge: 12 workouts in 30 days, starting on 2026-12-28. "
                        + "Join it in FitSync.", ANA));
    }

    @Test
    void challengeFinishedTellsEveryParticipantWhetherTheyReachedTheGoal() {
        handle(listeners.notifyChallengeFinished(), new ChallengeFinished(UUID.randomUUID(), List.of(ANA, DAN),
                List.of(DAN), NOW));

        assertThat(sent).extracting(NotifyCommand::userId, NotifyCommand::body).containsExactly(
                org.assertj.core.groups.Tuple.tuple(ANA,
                        "Your challenge has ended. You did not reach the goal this time; maybe next one!"),
                org.assertj.core.groups.Tuple.tuple(DAN,
                        "Your challenge has ended and you reached the goal. Well done!"));
    }

    @Test
    void unknownNamesGetAPlainWord() {
        handle(listeners.notifyPersonalRecord(), new PersonalRecordAchieved(ANA, UUID.randomUUID(), "MAX_WEIGHT",
                new BigDecimal("80"), new BigDecimal("85"), NOW));
        handle(listeners.notifyNewPlan(), new PlanAssigned(UUID.randomUUID(), UUID.randomUUID(), ANA,
                LocalDate.of(2026, 12, 28), NOW));

        assertThat(sent.get(0).title()).isEqualTo("New personal record: an exercise");
        assertThat(sent.get(1).body()).startsWith("Someone assigned you");
    }

    private static <E extends DomainEvent> void handle(DomainEventHandler<E> listener, E event) {
        assertThat(listener.eventType()).isEqualTo(event.getClass());
        listener.handle(event);
    }
}
