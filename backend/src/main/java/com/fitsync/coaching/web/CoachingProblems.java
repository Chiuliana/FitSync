package com.fitsync.coaching.web;

import static java.util.Map.entry;

import com.fitsync.sharedkernel.DomainError;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

/**
 * Turns a Coaching {@link DomainError} into an HTTP error in the Problem Details format (RFC 9457), with the stable
 * {@code code} as an extra field. Errors are matched by code: the web layer may not import the domain.
 */
final class CoachingProblems {

    private static final Map<String, HttpStatus> STATUS_BY_CODE = Map.ofEntries(
            entry("coaching.link.not-found", HttpStatus.NOT_FOUND),
            entry("coaching.template.not-found", HttpStatus.NOT_FOUND),
            entry("coaching.assignment.not-found", HttpStatus.NOT_FOUND),
            entry("coaching.client.not-coached", HttpStatus.NOT_FOUND),
            entry("coaching.workout.not-found", HttpStatus.NOT_FOUND),
            entry("training.suggestion.unknown", HttpStatus.NOT_FOUND),             // Training's code, kept by the adapter
            entry("training.suggestion.already-reviewed", HttpStatus.CONFLICT),
            // the request is fine, but the links as they stand do not allow it
            entry("coaching.link.exists", HttpStatus.CONFLICT),
            entry("coaching.link.answered", HttpStatus.CONFLICT),
            entry("coaching.link.not-active", HttpStatus.CONFLICT),
            entry("coaching.link.client-has-coach", HttpStatus.CONFLICT));

    /** A bad request (400) unless listed in {@code STATUS_BY_CODE}. */
    static ResponseEntity<ProblemDetail> toResponse(DomainError error) {
        return toResponse(error, STATUS_BY_CODE.getOrDefault(error.code(), HttpStatus.BAD_REQUEST));
    }

    /** With the status chosen by the caller: a missing template in the URL is 404. */
    static ResponseEntity<ProblemDetail> toResponse(DomainError error, HttpStatus status) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, error.message());
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("code", error.code());
        return ResponseEntity.status(status).body(problem);
    }

    private CoachingProblems() {
    }
}
