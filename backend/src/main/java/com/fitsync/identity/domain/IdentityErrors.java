package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.DomainError;

/**
 * The expected failures of the Identity module, in one place.
 * The web layer maps each code to an HTTP status; the frontend can translate the code.
 */
public final class IdentityErrors {

    public static final DomainError EMAIL_INVALID =
            new DomainError("identity.email.invalid", "The email address is not valid");
    public static final DomainError EMAIL_TAKEN =
            new DomainError("identity.email.taken", "An account with this email already exists");
    public static final DomainError PASSWORD_TOO_SHORT =
            new DomainError("identity.password.too-short",
                    "The password must have at least " + Password.MIN_LENGTH + " characters");
    public static final DomainError PASSWORD_TOO_LONG =
            new DomainError("identity.password.too-long",
                    "The password must be at most " + Password.MAX_BYTES + " bytes long");
    public static final DomainError ROLE_UNKNOWN =
            new DomainError("identity.role.unknown", "The role must be CLIENT or COACH");
    public static final DomainError ROLE_NOT_SELF_REGISTRABLE =
            new DomainError("identity.role.not-self-registrable", "This role cannot be chosen at registration");
    /** Same error for an unknown email and a wrong password, so the API never reveals which accounts exist. */
    public static final DomainError CREDENTIALS_INVALID =
            new DomainError("identity.credentials.invalid", "The email or the password is wrong");

    /** Unknown, expired, used or revoked: always the same answer, so a guess learns nothing. */
    public static final DomainError REFRESH_TOKEN_INVALID =
            new DomainError("identity.refresh-token.invalid", "The session has ended; sign in again");

    // ---- profile (FR-03) ----
    public static final DomainError BIRTH_DATE_INVALID =
            new DomainError("identity.profile.birth-date.invalid", "The birth date must use the format YYYY-MM-DD");
    public static final DomainError AGE_OUT_OF_RANGE =
            new DomainError("identity.profile.age.out-of-range",
                    "The age must be between " + BirthDate.MIN_AGE + " and " + BirthDate.MAX_AGE + " years");
    public static final DomainError HEIGHT_OUT_OF_RANGE =
            new DomainError("identity.profile.height.out-of-range",
                    "The height must be between " + Height.MIN_CM + " and " + Height.MAX_CM + " cm");
    public static final DomainError SEX_UNKNOWN =
            new DomainError("identity.profile.sex.unknown", "The sex must be MALE or FEMALE");
    public static final DomainError ACTIVITY_LEVEL_UNKNOWN =
            new DomainError("identity.profile.activity-level.unknown",
                    "The activity level must be SEDENTARY, LIGHT, MODERATE, ACTIVE or VERY_ACTIVE");
    public static final DomainError GOAL_UNKNOWN =
            new DomainError("identity.profile.goal.unknown", "The goal must be CUT, BULK or MAINTAIN");
    public static final DomainError PROFILE_NOT_FOUND =
            new DomainError("identity.profile.not-found", "The profile has not been filled in yet");

    public static final DomainError ACCOUNT_SUSPENDED =
            new DomainError("identity.account.suspended", "This account is suspended; contact the administrator");

    public static final DomainError USER_NOT_FOUND =
            new DomainError("identity.user.not-found", "There is no such user");

    public static final DomainError ADMIN_SELF =
            new DomainError("identity.admin.self", "Administrators cannot change their own role or status");

    public static final DomainError ADMIN_CHANGE_INVALID =
            new DomainError("identity.admin.change-invalid",
                    "The role must be CLIENT, COACH or ADMIN and the status ACTIVE or SUSPENDED");

    public static final DomainError PASSWORD_WRONG =
            new DomainError("identity.password.wrong", "The password is wrong; the account was not deleted");

    private IdentityErrors() {
    }
}
