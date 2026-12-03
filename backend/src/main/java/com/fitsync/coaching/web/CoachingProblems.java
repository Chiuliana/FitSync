package com.fitsync.coaching.web;

import com.fitsync.sharedkernel.DomainError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

/**
 * Turns a Coaching {@link DomainError} into an HTTP error in the Problem Details format (RFC 9457), with the stable
 * {@code code} as an extra field. Errors are matched by code: the web layer may not import the domain.
 */
final class CoachingProblems {

    static ResponseEntity<ProblemDetail> toResponse(DomainError error) {
        return toResponse(error, HttpStatus.BAD_REQUEST);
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
