package com.fitsync.social.application;

import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;
import java.util.List;
import java.util.UUID;

/** FR-22: the challenges the client created, was invited to or joined, the latest created first. */
public final class GetChallengesHandler {

    private final ChallengeRepository challenges;
    private final ChallengeViews views;

    public GetChallengesHandler(ChallengeRepository challenges, UserDirectory users) {
        this.challenges = challenges;
        this.views = new ChallengeViews(users);
    }

    public List<ChallengeView> handle(UUID userId) {
        return views.of(challenges.findByUser(new UserId(userId)));
    }
}
