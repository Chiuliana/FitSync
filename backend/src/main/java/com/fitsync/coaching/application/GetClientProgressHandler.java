package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.BodyWeightLog;
import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.CompletedWorkout;
import com.fitsync.coaching.domain.SuggestionReviews;
import com.fitsync.coaching.domain.TrainingLog;
import com.fitsync.coaching.domain.UserDirectory;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * FR-18: the coach's view of one client's progress, put together from three modules through their contracts:
 * workouts (Training), body weight (Body Metrics) and suggestions waiting for review (Training). Only the client's
 * active coach may read it.
 * <p>
 * The client's privacy levels (Social's {@code PrivacyProgressProxy}) are <b>not</b> asked, on purpose: accepting the
 * coach's invitation is the consent to share with that coach, and ending the link takes it back at once. The levels
 * decide what everybody else sees. Here the link is the access check, and it comes before anything is read.
 */
public final class GetClientProgressHandler {

    static final int WEEKS = 12;
    static final int RECENT_WORKOUTS = 10;

    private final CoachClientRepository links;
    private final TrainingLog training;
    private final BodyWeightLog bodyWeights;
    private final SuggestionReviews suggestions;
    private final UserDirectory users;
    private final Clock clock;

    public GetClientProgressHandler(CoachClientRepository links, TrainingLog training, BodyWeightLog bodyWeights,
                                    SuggestionReviews suggestions, UserDirectory users, Clock clock) {
        this.links = links;
        this.training = training;
        this.bodyWeights = bodyWeights;
        this.suggestions = suggestions;
        this.users = users;
        this.clock = clock;
    }

    public Result<ClientProgressView> handle(UUID coachId, UUID clientId) {
        var client = new ClientId(clientId);
        var link = links.findActiveByClient(client).filter(found -> found.coachId().equals(new CoachId(coachId)));
        if (link.isEmpty()) {
            return Result.failure(CoachingErrors.CLIENT_NOT_COACHED);
        }
        var now = clock.instant();
        var thisMonday = LocalDate.now(clock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        var firstMonday = thisMonday.minusWeeks(WEEKS - 1L);
        var workouts = training.completedSince(client, firstMonday.atStartOfDay(clock.getZone()).toInstant());
        var weekAgo = now.minus(Duration.ofDays(7));

        return Result.success(new ClientProgressView(clientId, users.emailsOf(Set.of(clientId)).get(clientId),
                link.get().since().orElseThrow(),
                bodyWeights.latest(client)
                        .map(w -> new ClientProgressView.BodyWeight(w.date(), w.kg(), w.average7dKg())).orElse(null),
                (int) workouts.stream().filter(w -> !w.completedAt().isBefore(weekAgo)).count(),
                weeklyVolume(workouts, firstMonday),
                workouts.stream().limit(RECENT_WORKOUTS).map(GetClientProgressHandler::workout).toList(),
                suggestions.proposedFor(List.of(client)).size()));
    }

    /** One entry per week, the oldest first, so a chart shows the gaps too. */
    private List<ClientProgressView.WeekVolume> weeklyVolume(List<CompletedWorkout> workouts, LocalDate firstMonday) {
        var weeks = new ArrayList<ClientProgressView.WeekVolume>(WEEKS);
        for (int week = 0; week < WEEKS; week++) {
            var start = firstMonday.plusWeeks(week);
            var inWeek = workouts.stream().filter(w -> isInWeek(w, start)).toList();
            weeks.add(new ClientProgressView.WeekVolume(start, inWeek.size(),
                    inWeek.stream().map(CompletedWorkout::volumeKg).reduce(BigDecimal.ZERO, BigDecimal::add)));
        }
        return weeks;
    }

    private boolean isInWeek(CompletedWorkout workout, LocalDate monday) {
        var day = LocalDate.ofInstant(workout.completedAt(), clock.getZone());
        return !day.isBefore(monday) && day.isBefore(monday.plusWeeks(1));
    }

    private static ClientProgressView.Workout workout(CompletedWorkout w) {
        return new ClientProgressView.Workout(w.id(), w.completedAt(), w.exercises(), w.workingSets(), w.volumeKg());
    }
}
