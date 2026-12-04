package com.fitsync.social.domain;

/**
 * <b>State pattern – a Concrete State.</b> Called off, by the creator or because too few people joined before the
 * start date. Every action is refused.
 */
final class Cancelled implements ChallengeState {

    @Override
    public ChallengeStatus status() {
        return ChallengeStatus.CANCELLED;
    }
}
