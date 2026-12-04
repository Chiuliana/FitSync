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

    private static final Map<String, HttpStatus> STATUS_BY_CODE = Map.ofEntries(
            Map.entry("social.friendship.not-found", HttpStatus.NOT_FOUND),
            Map.entry("social.block.not-found", HttpStatus.NOT_FOUND),
            Map.entry("social.challenge.not-found", HttpStatus.NOT_FOUND),
            Map.entry("social.challenge.not-creator", HttpStatus.FORBIDDEN),
            // the request is fine, but the friendships or the challenge's stage as they stand do not allow it
            Map.entry("social.friendship.exists", HttpStatus.CONFLICT),
            Map.entry("social.friendship.answered", HttpStatus.CONFLICT),
            Map.entry("social.challenge.already-invited", HttpStatus.CONFLICT),
            Map.entry("social.challenge.already-joined", HttpStatus.CONFLICT),
            Map.entry("social.challenge.invite-closed", HttpStatus.CONFLICT),
            Map.entry("social.challenge.join-closed", HttpStatus.CONFLICT),
            Map.entry("social.challenge.cancel-closed", HttpStatus.CONFLICT));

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
