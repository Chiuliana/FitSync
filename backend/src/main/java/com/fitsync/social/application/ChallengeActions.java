package com.fitsync.social.application;

import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.domain.Challenge;
import com.fitsync.social.domain.ChallengeId;
import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.SocialErrors;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;
import java.util.UUID;
import java.util.function.Function;

/**
 * The steps every action on an existing challenge shares (FR-22): load it for change (a simultaneous action waits),
 * check that the user is in it, let the challenge (and so its current state) decide, save, publish what it recorded,
 * and show the result. A challenge the user is not in is "not found", so its id gives nothing away (NFR-02).
 */
final class ChallengeActions {

    private final ChallengeRepository challenges;
    private final ChallengeViews views;
    private final DomainEventDispatcher events;

    ChallengeActions(ChallengeRepository challenges, UserDirectory users, DomainEventDispatcher events) {
        this.challenges = challenges;
        this.views = new ChallengeViews(users);
        this.events = events;
    }

    Result<ChallengeView> apply(UUID userId, UUID challengeId, Function<Challenge, Result<Challenge>> action) {
        var user = new UserId(userId);
        var found = challenges.findForChange(new ChallengeId(challengeId))
                .filter(challenge -> challenge.involves(user));
        if (found.isEmpty()) {
            return Result.failure(SocialErrors.CHALLENGE_NOT_FOUND);
        }
        return action.apply(found.get()).map(changed -> {
            challenges.save(changed);
            events.dispatchAll(changed.pullDomainEvents());
            return views.of(changed);
        });
    }
}
