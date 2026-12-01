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

    private IdentityErrors() {
    }
}
