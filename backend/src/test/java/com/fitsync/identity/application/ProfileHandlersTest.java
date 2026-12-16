package com.fitsync.identity.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.identity.application.IdentityFakes.InMemoryProfileRepository;
import com.fitsync.identity.domain.Goal;
import com.fitsync.identity.domain.GoalChanged;
import com.fitsync.identity.domain.IdentityErrors;
import com.fitsync.identity.domain.UserId;
import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-03 use cases in plain Java, with a fixed clock so the calculated age never changes. */
class ProfileHandlersTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-02T09:00:00Z"), ZoneOffset.UTC);

    private final InMemoryProfileRepository profiles = new InMemoryProfileRepository();
    private final List<DomainEvent> events = new ArrayList<>();
    private final UpdateProfileHandler update = new UpdateProfileHandler(profiles, events::add, CLOCK);
    private final GetProfileHandler get = new GetProfileHandler(profiles, CLOCK);
    private final UUID ana = UUID.randomUUID();

    private static UpdateProfileCommand command(UUID userId, String goal) {
        return new UpdateProfileCommand(userId, "2000-06-15", "female", 168, "moderate", goal);
    }

    @Test
    void fillsInTheProfileAndReturnsItWithTheAgeCalculated() {
        var result = update.handle(command(ana, "cut"));

        assertThat(result).isEqualTo(Result.success(new ProfileView(
                ana, LocalDate.of(2000, 6, 15), 26, "FEMALE", 168, "MODERATE", "CUT")));
        assertThat(profiles.profiles).containsKey(new UserId(ana));
    }

    @Test
    void fillingItInAgainReplacesTheOldProfile() {
        update.handle(command(ana, "cut"));
        update.handle(command(ana, "bulk"));

        assertThat(profiles.profiles).hasSize(1);
        assertThat(profiles.profiles.get(new UserId(ana)).goal()).isEqualTo(Goal.BULK);
    }

    @Test
    void onlyAnotherGoalIsAnnounced() {
        update.handle(command(ana, "cut"));                          // the first goal is not a change
        update.handle(command(ana, "cut"));
        assertThat(events).isEmpty();

        update.handle(command(ana, "bulk"));

        assertThat(events).containsExactly(new GoalChanged(new UserId(ana), Goal.BULK, CLOCK.instant()));
    }

    @Test
    void reportsTheFirstInvalidFieldAndSavesNothing() {
        var bad = new UpdateProfileCommand(ana, "2000-06-15", "female", 1750, "moderate", "win");

        assertThat(update.handle(bad)).isEqualTo(Result.failure(IdentityErrors.HEIGHT_OUT_OF_RANGE));
        assertThat(profiles.profiles).isEmpty();
    }

    @Test
    void readsTheProfileOfTheGivenUserOnly() {
        update.handle(command(ana, "maintain"));

        assertThat(get.handle(new GetProfileQuery(ana)))
                .isInstanceOfSatisfying(Result.Success.class,
                        success -> assertThat(((ProfileView) success.value()).goal()).isEqualTo("MAINTAIN"));
        assertThat(get.handle(new GetProfileQuery(UUID.randomUUID())))
                .isEqualTo(Result.failure(IdentityErrors.PROFILE_NOT_FOUND));
    }
}
