package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.ActivityLevel;
import com.fitsync.identity.domain.BirthDate;
import com.fitsync.identity.domain.Goal;
import com.fitsync.identity.domain.Height;
import com.fitsync.identity.domain.Profile;
import com.fitsync.identity.domain.Sex;
import com.fitsync.identity.domain.UserId;

/** Converts between the domain {@link Profile} and its database shape {@link ProfileJpaEntity}, by hand. */
final class ProfileMapper {

    static ProfileJpaEntity toEntity(Profile profile) {
        return new ProfileJpaEntity(
                profile.userId().value(),
                profile.birthDate().value(),
                profile.sex().name(),
                (short) profile.height().cm(),
                profile.activityLevel().name(),
                profile.goal().name());
    }

    static Profile toDomain(ProfileJpaEntity entity) {
        return Profile.of(
                new UserId(entity.getUserId()),
                new BirthDate(entity.getBirthDate()),
                Sex.valueOf(entity.getSex()),
                new Height(entity.getHeightCm()),
                ActivityLevel.valueOf(entity.getActivityLevel()),
                Goal.valueOf(entity.getGoal()));
    }

    private ProfileMapper() {
    }
}
