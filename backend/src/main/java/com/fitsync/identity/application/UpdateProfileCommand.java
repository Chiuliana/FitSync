package com.fitsync.identity.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/**
 * Use case FR-03: fill in or replace the profile of the logged-in user.
 * {@code userId} comes from the access token, never from the request body (NFR-02).
 */
public record UpdateProfileCommand(UUID userId, String birthDate, String sex, Integer heightCm,
                                   String activityLevel, String goal) implements Command<Result<ProfileView>> {
}
