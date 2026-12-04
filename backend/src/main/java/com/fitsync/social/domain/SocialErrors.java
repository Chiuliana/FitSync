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

    private SocialErrors() {
    }
}
