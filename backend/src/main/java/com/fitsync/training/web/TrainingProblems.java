package com.fitsync.training.web;

import com.fitsync.sharedkernel.DomainError;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

/**
 * Turns a Training {@link DomainError} into an HTTP error in the Problem Details format (RFC 9457), with the
 * stable {@code code} as an extra field. Errors are matched by code: the web layer may not import the domain.
 * <p>
 * 404 is used only for the resource named in the URL (the workout); an unknown id inside the request body is a
 * bad request (400), like any other invalid field. Changing a completed workout is a conflict with its state (409).
 */
final class TrainingProblems {

    private static final Map<String, HttpStatus> STATUS_BY_CODE = Map.of(
            "training.workout.not-found", HttpStatus.NOT_FOUND,
            "training.workout.completed", HttpStatus.CONFLICT);

    static ResponseEntity<ProblemDetail> toResponse(DomainError error) {
        HttpStatus status = STATUS_BY_CODE.getOrDefault(error.code(), HttpStatus.BAD_REQUEST);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, error.message());
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("code", error.code());
        return ResponseEntity.status(status).body(problem);
    }

    private TrainingProblems() {
    }
}
