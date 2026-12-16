package com.fitsync.notification.infrastructure;

import com.fitsync.coaching.contracts.PlanAssigned;
import com.fitsync.identity.contracts.Accounts;
import com.fitsync.notification.application.NotifyCommand;
import com.fitsync.notification.domain.Notification;
import com.fitsync.notification.domain.NotificationType;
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
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Notification's observers (pattern 11) of the five public events FR-24 lists, from four modules. Following ADR 0004,
 * each one turns an event into {@link NotifyCommand}s, one per person to tell, with the text written here: the other
 * modules only say what happened and never know that Notification exists.
 */
@Configuration
class NotificationListeners {

    private final CommandDispatcher commands;
    private final Accounts accounts;
    private final Exercises exercises;

    NotificationListeners(CommandDispatcher commands, Accounts accounts, Exercises exercises) {
        this.commands = commands;
        this.accounts = accounts;
        this.exercises = exercises;
    }

    @Bean
    DomainEventHandler<PlanAssigned> notifyNewPlan() {
        return listener(PlanAssigned.class, event -> notify(event.clientId(), NotificationType.NEW_PLAN,
                "New plan from your coach",
                emailOf(event.coachId()) + " assigned you a new plan, starting on " + event.startDate()
                        + ". Open FitSync to see it.", event.coachId()));
    }

    @Bean
    DomainEventHandler<PersonalRecordAchieved> notifyPersonalRecord() {
        return listener(PersonalRecordAchieved.class, event -> {
            var exercise = exerciseName(event.exerciseId());
            var body = switch (event.kind()) {
                case "ESTIMATED_1RM" -> "Your estimated one-rep max on " + exercise + " is now " + kg(event.achievedKg())
                        + " (it was " + kg(event.previousKg()) + "). Well done!";
                case "VOLUME" -> "You moved " + kg(event.achievedKg()) + " on " + exercise + " in one workout, beating "
                        + kg(event.previousKg()) + ". Well done!";
                default -> "You lifted " + kg(event.achievedKg()) + " on " + exercise + ", beating your record of "
                        + kg(event.previousKg()) + ". Well done!";
            };
            notify(event.clientId(), NotificationType.PERSONAL_RECORD, "New personal record: " + exercise, body);
        });
    }

    @Bean
    DomainEventHandler<ProgressionSuggested> notifyProgressionSuggestion() {
        return listener(ProgressionSuggested.class, event -> {
            var exercise = exerciseName(event.exerciseId());
            notify(event.clientId(), NotificationType.PROGRESSION_SUGGESTION, "Next target for " + exercise,
                    "Next time on " + exercise + ", aim for " + kg(event.weightKg()) + " × " + event.reps()
                            + " (" + words(event.reason()) + ").");
        });
    }

    @Bean
    DomainEventHandler<ChallengeInvited> notifyChallengeInvitation() {
        return listener(ChallengeInvited.class, event -> {
            var creator = emailOf(event.creatorId());
            notify(event.invitedId(), NotificationType.CHALLENGE_INVITATION, "Challenge invitation from " + creator,
                    creator + " invited you to a challenge: " + event.workouts() + " workouts in " + event.days()
                            + " days, starting on " + event.startDate() + ". Join it in FitSync.", event.creatorId());
        });
    }

    @Bean
    DomainEventHandler<ChallengeFinished> notifyChallengeFinished() {
        return listener(ChallengeFinished.class, event -> {
            for (UUID participant : event.participants()) {
                var reached = event.achievers().contains(participant);
                notify(participant, NotificationType.CHALLENGE_FINISHED, "Your challenge has finished",
                        reached ? "Your challenge has ended and you reached the goal. Well done!"
                                : "Your challenge has ended. You did not reach the goal this time; maybe next one!");
            }
        });
    }

    private void notify(UUID userId, NotificationType type, String title, String body) {
        notify(userId, type, title, body, null);
    }

    /** {@code mentioned}: the person whose email the text contains. */
    private void notify(UUID userId, NotificationType type, String title, String body, UUID mentioned) {
        commands.dispatch(new NotifyCommand(userId, type, shorten(title, Notification.MAX_TITLE), body, mentioned));
    }

    private String emailOf(UUID userId) {
        var email = accounts.emailsOf(List.of(userId)).get(userId);
        return email != null ? email : "Someone";
    }

    private String exerciseName(UUID exerciseId) {
        return exercises.find(List.of(exerciseId)).stream().findFirst().map(ExerciseSummary::name)
                .orElse("an exercise");
    }

    /** A title holds an email or an exercise name, which may be too long for it; the body has the full text. */
    static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    /** {@code 82.50} → "82.5 kg". */
    static String kg(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString() + " kg";
    }

    /** {@code TOO_HARD} → "too hard". */
    static String words(String constant) {
        return constant.toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private static <E extends DomainEvent> DomainEventHandler<E> listener(Class<E> type, Consumer<E> reaction) {
        return new DomainEventHandler<>() {
            @Override
            public Class<E> eventType() {
                return type;
            }

            @Override
            public void handle(E event) {
                reaction.accept(event);
            }
        };
    }
}
