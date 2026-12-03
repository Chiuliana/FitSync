package com.fitsync.nutrition.web;

import com.fitsync.sharedkernel.DomainError;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

/**
 * Turns a Nutrition {@link DomainError} into an HTTP error in the Problem Details format (RFC 9457), with the stable
 * {@code code} as an extra field. Errors are matched by code: the web layer may not import the domain. Every error
 * is a bad request (400) unless listed here.
 */
final class NutritionProblems {

    private static final Map<String, HttpStatus> STATUS_BY_CODE = Map.of(
            "nutrition.target.not-set", HttpStatus.NOT_FOUND,
            // the request is fine, but the client's data is not ready yet: fill in the profile, log a weight
            "nutrition.target.profile-missing", HttpStatus.CONFLICT,
            "nutrition.target.weight-missing", HttpStatus.CONFLICT);

    static ResponseEntity<ProblemDetail> toResponse(DomainError error) {
        return toResponse(error, STATUS_BY_CODE.getOrDefault(error.code(), HttpStatus.BAD_REQUEST));
    }

    /**
     * With the status chosen by the caller. A "not found" is 404 when the missing thing is in the URL
     * ({@code GET /recipes/{id}}), but 400 when it is an id inside the request body, as in Training.
     */
    static ResponseEntity<ProblemDetail> toResponse(DomainError error, HttpStatus status) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, error.message());
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("code", error.code());
        return ResponseEntity.status(status).body(problem);
    }

    private NutritionProblems() {
    }
}
