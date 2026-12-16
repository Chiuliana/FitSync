package com.fitsync.identity.application;

import com.fitsync.identity.domain.ActivityLevel;
import com.fitsync.identity.domain.BirthDate;
import com.fitsync.identity.domain.Goal;
import com.fitsync.identity.domain.Height;
import com.fitsync.identity.domain.Profile;
import com.fitsync.identity.domain.ProfileRepository;
import com.fitsync.identity.domain.Sex;
import com.fitsync.identity.domain.UserId;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Fills in or replaces a user's profile (FR-03). Every field is checked; the first invalid one is reported. A new goal
 * is announced ({@code GoalChanged}).
 */
public final class UpdateProfileHandler implements CommandHandler<UpdateProfileCommand, Result<ProfileView>> {

    private final ProfileRepository profiles;
    private final DomainEventDispatcher events;
    private final Clock clock;

    public UpdateProfileHandler(ProfileRepository profiles, DomainEventDispatcher events, Clock clock) {
        this.profiles = profiles;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public Class<UpdateProfileCommand> commandType() {
        return UpdateProfileCommand.class;
    }

    @Override
    public Result<ProfileView> handle(UpdateProfileCommand command) {
        LocalDate today = LocalDate.now(clock);
        var birthDate = BirthDate.parse(command.birthDate(), today);
        var sex = Sex.parse(command.sex());
        var height = Height.parse(command.heightCm());
        var activityLevel = ActivityLevel.parse(command.activityLevel());
        var goal = Goal.parse(command.goal());

        Optional<DomainError> problem = Result.firstFailure(birthDate, sex, height, activityLevel, goal);
        if (problem.isPresent()) {
            return Result.failure(problem.get());
        }

        // Every field is valid here, so orElseThrow() cannot throw.
        var userId = new UserId(command.userId());
        var profile = profiles.findByUserId(userId)
                .map(current -> current.replaceWith(birthDate.orElseThrow(), sex.orElseThrow(), height.orElseThrow(),
                        activityLevel.orElseThrow(), goal.orElseThrow(), clock.instant()))
                .orElseGet(() -> Profile.of(userId, birthDate.orElseThrow(), sex.orElseThrow(), height.orElseThrow(),
                        activityLevel.orElseThrow(), goal.orElseThrow()));
        profiles.save(profile);
        events.dispatchAll(profile.pullDomainEvents());
        return Result.success(ProfileView.of(profile, today));
    }
}
