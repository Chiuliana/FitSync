package com.fitsync.identity.application;

import com.fitsync.sharedkernel.DomainError;

/**
 * What a refresh led to. A reused token is <b>not</b> a {@code Result.Failure}: the command dispatcher rolls a
 * failure back, and the revocation of the token's family must be saved. The web layer answers 401 for both
 * {@link ReuseDetected} and a failure, so a caller cannot tell them apart.
 */
public sealed interface RefreshOutcome {

    /** The session goes on with a new pair of tokens. */
    record Renewed(LoggedIn session) implements RefreshOutcome {
    }

    /**
     * A token that was already exchanged came back: its whole family is now revoked. It carries the error to
     * answer with, the same as for any other refused token.
     */
    record ReuseDetected(DomainError error) implements RefreshOutcome {
    }
}
