package com.fitsync.identity.application;

import com.fitsync.identity.domain.Profile;
import java.time.LocalDate;
import java.util.UUID;

/** A profile in plain types for the web layer, with the age calculated for today. */
public record ProfileView(UUID userId, LocalDate birthDate, int age, String sex, int heightCm,
                          String activityLevel, String goal) {

    static ProfileView of(Profile profile, LocalDate today) {
        return new ProfileView(
                profile.userId().value(),
                profile.birthDate().value(),
                profile.ageOn(today),
                profile.sex().name(),
                profile.height().cm(),
                profile.activityLevel().name(),
                profile.goal().name());
    }
}
