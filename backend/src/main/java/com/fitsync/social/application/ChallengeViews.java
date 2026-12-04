package com.fitsync.social.application;

import com.fitsync.social.domain.Challenge;
import com.fitsync.social.domain.UserDirectory;
import java.util.List;
import java.util.stream.Collectors;

/** Turns challenges into views, looking up all participants' emails in one call (FR-22). */
final class ChallengeViews {

    private final UserDirectory users;

    ChallengeViews(UserDirectory users) {
        this.users = users;
    }

    ChallengeView of(Challenge challenge) {
        return of(List.of(challenge)).getFirst();
    }

    List<ChallengeView> of(List<Challenge> challenges) {
        if (challenges.isEmpty()) {
            return List.of();
        }
        var emails = users.emailsOf(challenges.stream().flatMap(c -> c.participants().stream())
                .map(p -> p.userId().value()).collect(Collectors.toSet()));
        return challenges.stream().map(c -> ChallengeView.of(c, emails)).toList();
    }
}
