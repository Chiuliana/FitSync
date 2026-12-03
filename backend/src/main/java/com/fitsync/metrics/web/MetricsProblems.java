package com.fitsync.metrics.web;

import com.fitsync.sharedkernel.DomainError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

/**
 * Turns a Body Metrics {@link DomainError} into an HTTP error in the Problem Details format (RFC 9457), with the
 * stable {@code code} as an extra field. Every error of this module is a bad request (400).
 */
final class MetricsProblems {

    static ResponseEntity<ProblemDetail> toResponse(DomainError error) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, error.message());
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("code", error.code());
        return ResponseEntity.status(status).body(problem);
    }

    private MetricsProblems() {
    }
}
