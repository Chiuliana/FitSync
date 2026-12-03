package com.fitsync.coaching.web;

import com.fitsync.coaching.application.GetMyPlanHandler;
import com.fitsync.coaching.application.PlanAssignmentView;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The plan a client follows (FR-17; use case "Follow the assigned plan"), for clients only. */
@RestController
@RequestMapping("/api/v1/me/plan")
@PreAuthorize("hasRole('CLIENT')")
class MyPlanController {

    private final GetMyPlanHandler getPlan;

    MyPlanController(GetMyPlanHandler getPlan) {
        this.getPlan = getPlan;
    }

    /** {@code GET /api/v1/me/plan}: the client's own copy of the plan, as personalised by the coach. */
    @GetMapping
    ResponseEntity<?> get(@AuthenticationPrincipal Jwt token) {
        return switch (getPlan.handle(UUID.fromString(token.getSubject()))) {
            case Result.Success<PlanAssignmentView>(PlanAssignmentView plan) -> ResponseEntity.ok(plan);
            case Result.Failure<PlanAssignmentView>(DomainError error) -> CoachingProblems.toResponse(error);
        };
    }
}
