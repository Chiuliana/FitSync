package com.fitsync.identity.web;

import com.fitsync.sharedkernel.DomainError;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

/**
 * Turns an Identity {@link DomainError} into an HTTP error in the Problem Details format (RFC 9457),
 * with our stable {@code code} as an extra field for the frontend.
 * <p>
 * Errors are matched by their code string: the web layer may not import the domain's {@code IdentityErrors}.
 */
final class IdentityProblems {

    private static final Map<String, HttpStatus> STATUS_BY_CODE = Map.of(
            "identity.email.taken", HttpStatus.CONFLICT,
            "identity.credentials.invalid", HttpStatus.UNAUTHORIZED,
            "identity.refresh-token.invalid", HttpStatus.UNAUTHORIZED,
            "identity.account.suspended", HttpStatus.FORBIDDEN,
            "identity.user.not-found", HttpStatus.NOT_FOUND,
            "identity.admin.self", HttpStatus.CONFLICT,
            "identity.profile.not-found", HttpStatus.NOT_FOUND);

    static ResponseEntity<ProblemDetail> toResponse(DomainError error) {
        HttpStatus status = STATUS_BY_CODE.getOrDefault(error.code(), HttpStatus.BAD_REQUEST);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, error.message());
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("code", error.code());
        return ResponseEntity.status(status).body(problem);
    }

    private IdentityProblems() {
    }
}
