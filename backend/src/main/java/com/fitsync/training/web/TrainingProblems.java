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
 * 404 is used only for the resources named in the URL (the workout, the set in {@code /sets/{setId}}, and the
 * suggestion of {@code /exercises/{id}/suggestion}); an
 * unknown id inside the request body is a bad request (400), like any other invalid field. Changing a completed
 * workout, completing a workout without a working set, or asking for undo or redo when there is nothing to undo or
 * redo, is a conflict with its state (409).
 */
final class TrainingProblems {

    private static final Map<String, HttpStatus> STATUS_BY_CODE = Map.of(
            "training.workout.not-found", HttpStatus.NOT_FOUND,
            "training.workout.set-not-found", HttpStatus.NOT_FOUND,
            "training.workout.completed", HttpStatus.CONFLICT,
            "training.workout.no-working-set", HttpStatus.CONFLICT,
            "training.workout.nothing-to-undo", HttpStatus.CONFLICT,
            "training.workout.nothing-to-redo", HttpStatus.CONFLICT,
            "training.suggestion.not-found", HttpStatus.NOT_FOUND,
            "training.exercise.name-taken", HttpStatus.CONFLICT);

    static ResponseEntity<ProblemDetail> toResponse(DomainError error) {
        return toResponse(error, STATUS_BY_CODE.getOrDefault(error.code(), HttpStatus.BAD_REQUEST));
    }

    /**
     * With a status chosen by the endpoint, for an error whose status depends on where the id came from: an unknown
     * exercise is 400 in a request body but 404 when it is the resource named in the URL.
     */
    static ResponseEntity<ProblemDetail> toResponse(DomainError error, HttpStatus status) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, error.message());
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("code", error.code());
        return ResponseEntity.status(status).body(problem);
    }

    private TrainingProblems() {
    }
}
