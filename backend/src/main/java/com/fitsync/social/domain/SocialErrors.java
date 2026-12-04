package com.fitsync.social.domain;

import com.fitsync.sharedkernel.DomainError;

/** The Social module's expected failures, each with a stable code for the API. */
public final class SocialErrors {

    public static final DomainError CANNOT_BEFRIEND_SELF =
            new DomainError("social.friendship.self", "You cannot send a friend request to yourself");

    public static final DomainError FRIENDSHIP_EXISTS =
            new DomainError("social.friendship.exists",
                    "You are already friends, or a friend request between you is waiting for an answer");

    public static final DomainError FRIEND_REQUEST_NOT_FOUND =
            new DomainError("social.friendship.not-found", "There is no such friend request for you");

    public static final DomainError FRIEND_REQUEST_ANSWERED =
            new DomainError("social.friendship.answered", "This friend request has already been answered");

    public static final DomainError USER_NOT_FOUND =
            new DomainError("social.user.not-found", "No client is registered with this email");

    public static final DomainError ANSWER_UNKNOWN =
            new DomainError("social.friendship.answer-unknown", "The answer must be ACCEPT or REJECT");

    public static final DomainError DATA_TYPE_UNKNOWN =
            new DomainError("social.privacy.data-type-unknown",
                    "The kind of data must be WEIGHT, PHOTOS, WORKOUTS or NUTRITION");

    public static final DomainError VISIBILITY_UNKNOWN =
            new DomainError("social.privacy.visibility-unknown",
                    "The visibility must be PRIVATE, COACH, FRIENDS or PUBLIC");

    public static final DomainError CHALLENGE_NOT_FOUND =
            new DomainError("social.challenge.not-found", "There is no such challenge for you");

    public static final DomainError CHALLENGE_NOT_CREATOR =
            new DomainError("social.challenge.not-creator", "Only the creator of the challenge can do this");

    public static final DomainError CHALLENGE_GOAL_INVALID =
            new DomainError("social.challenge.goal-invalid", "A challenge needs 1 to 100 workouts in 1 to 365 days");

    public static final DomainError CHALLENGE_START_IN_PAST =
            new DomainError("social.challenge.start-in-past", "A challenge cannot start in the past");

    public static final DomainError CHALLENGE_INVITE_SELF =
            new DomainError("social.challenge.invite-self", "You are already in your own challenge");

    public static final DomainError CHALLENGE_ALREADY_INVITED =
            new DomainError("social.challenge.already-invited", "This person is already invited");

    public static final DomainError CHALLENGE_ALREADY_JOINED =
            new DomainError("social.challenge.already-joined", "You have already joined this challenge");

    public static final DomainError CHALLENGE_INVITE_CLOSED =
            new DomainError("social.challenge.invite-closed", "Friends can be invited only before the challenge starts");

    public static final DomainError CHALLENGE_JOIN_CLOSED =
            new DomainError("social.challenge.join-closed", "You can join only while invitations are open");

    public static final DomainError CHALLENGE_CANCEL_CLOSED =
            new DomainError("social.challenge.cancel-closed", "Only a challenge that has not started can be cancelled");

    public static final DomainError CHALLENGE_START_CLOSED =
            new DomainError("social.challenge.start-closed", "Only a draft or an inviting challenge can start");

    public static final DomainError CHALLENGE_FINISH_CLOSED =
            new DomainError("social.challenge.finish-closed", "Only an active challenge can finish");

    public static final DomainError CHALLENGE_TOO_EARLY =
            new DomainError("social.challenge.too-early", "The date for this has not come yet");

    public static final DomainError CHALLENGE_START_MISSING =
            new DomainError("social.challenge.start-missing", "A challenge needs a start date");

    public static final DomainError CHALLENGE_NOT_FRIEND =
            new DomainError("social.challenge.not-friend", "You can invite only your friends");

    public static final DomainError BLOCK_SELF =
            new DomainError("social.block.self", "You cannot block yourself");

    public static final DomainError BLOCK_NOT_FOUND =
            new DomainError("social.block.not-found", "You have not blocked this person");

    private SocialErrors() {
    }
}
