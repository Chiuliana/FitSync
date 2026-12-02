package com.fitsync.identity.web;

import com.fitsync.identity.application.GetProfileHandler;
import com.fitsync.identity.application.GetProfileQuery;
import com.fitsync.identity.application.ProfileView;
import com.fitsync.identity.application.UpdateProfileCommand;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The logged-in user's own profile (FR-03). There is no user id in the URL: the user is taken from the
 * {@code sub} claim of the verified access token, so nobody can read or change someone else's profile (NFR-02).
 */
@RestController
@RequestMapping("/api/v1/me/profile")
class ProfileController {

    record ProfileRequest(String birthDate, String sex, Integer heightCm, String activityLevel, String goal) {
    }

    private final CommandDispatcher commands;
    private final GetProfileHandler getProfile;

    ProfileController(CommandDispatcher commands, GetProfileHandler getProfile) {
        this.commands = commands;
        this.getProfile = getProfile;
    }

    @GetMapping
    ResponseEntity<?> get(@AuthenticationPrincipal Jwt token) {
        return toResponse(getProfile.handle(new GetProfileQuery(userId(token))));
    }

    @PutMapping
    ResponseEntity<?> update(@AuthenticationPrincipal Jwt token, @RequestBody ProfileRequest request) {
        var command = new UpdateProfileCommand(userId(token), request.birthDate(), request.sex(),
                request.heightCm(), request.activityLevel(), request.goal());
        return toResponse(commands.dispatch(command));
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }

    private static ResponseEntity<?> toResponse(Result<ProfileView> result) {
        return switch (result) {
            case Result.Success<ProfileView>(ProfileView profile) -> ResponseEntity.ok(profile);
            case Result.Failure<ProfileView>(DomainError error) -> IdentityProblems.toResponse(error);
        };
    }
}
