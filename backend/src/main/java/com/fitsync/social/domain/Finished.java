package com.fitsync.social.domain;

/** <b>State pattern – a Concrete State.</b> Over: the results are final, so every action is refused. */
final class Finished implements ChallengeState {

    @Override
    public ChallengeStatus status() {
        return ChallengeStatus.FINISHED;
    }
}
