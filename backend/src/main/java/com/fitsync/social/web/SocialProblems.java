package com.fitsync.social.web;

import com.fitsync.sharedkernel.DomainError;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

/**
 * Turns a Social {@link DomainError} into an HTTP error in the Problem Details format (RFC 9457), with the stable
 * {@code code} as an extra field. Errors are matched by code: the web layer may not import the domain.
 */
final class SocialProblems {

    private static final Map<String, HttpStatus> STATUS_BY_CODE = Map.of(
            "social.friendship.not-found", HttpStatus.NOT_FOUND,
            // the request is fine, but the friendships as they stand do not allow it
            "social.friendship.exists", HttpStatus.CONFLICT,
            "social.friendship.answered", HttpStatus.CONFLICT);

    /** A bad request (400) unless listed in {@code STATUS_BY_CODE}. */
    static ResponseEntity<ProblemDetail> toResponse(DomainError error) {
        var status = STATUS_BY_CODE.getOrDefault(error.code(), HttpStatus.BAD_REQUEST);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, error.message());
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("code", error.code());
        return ResponseEntity.status(status).body(problem);
    }

    private SocialProblems() {
    }
}
