package com.fitsync.nutrition.web;

import com.fitsync.nutrition.application.DailyTargetView;
import com.fitsync.nutrition.application.GetDailyTargetHandler;
import com.fitsync.nutrition.application.SetDailyTargetCommand;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The client's daily calorie, macro and water targets (FR-12, FR-13), for clients only. The client is the
 * {@code sub} of the verified token (NFR-02). The profile and the weight are read from the other modules; the
 * request carries only the client's choices.
 */
@RestController
@RequestMapping("/api/v1/nutrition/target")
@PreAuthorize("hasRole('CLIENT')")
class DailyTargetController {

    /**
     * {@code formula}: {@code MIFFLIN_ST_JEOR} (when left out), {@code HARRIS_BENEDICT} or {@code KATCH_MCARDLE};
     * {@code bodyFatPercent}: needed only by Katch-McArdle.
     */
    record SetDailyTargetRequest(String formula, BigDecimal bodyFatPercent) {
    }

    private final CommandDispatcher commands;
    private final GetDailyTargetHandler getTarget;

    DailyTargetController(CommandDispatcher commands, GetDailyTargetHandler getTarget) {
        this.commands = commands;
        this.getTarget = getTarget;
    }

    /** {@code PUT /api/v1/nutrition/target}: works out the targets now, from the current profile and weight. */
    @PutMapping
    ResponseEntity<?> set(@AuthenticationPrincipal Jwt token,
                          @RequestBody(required = false) SetDailyTargetRequest request) {
        var choices = request == null ? new SetDailyTargetRequest(null, null) : request;
        var command = new SetDailyTargetCommand(clientId(token), choices.formula(), choices.bodyFatPercent());
        return switch (commands.dispatch(command)) {
            case Result.Success<DailyTargetView>(DailyTargetView target) -> ResponseEntity.ok(target);
            case Result.Failure<DailyTargetView>(DomainError error) -> NutritionProblems.toResponse(error);
        };
    }

    /** {@code GET /api/v1/nutrition/target}: the targets as last set. */
    @GetMapping
    ResponseEntity<?> get(@AuthenticationPrincipal Jwt token) {
        return switch (getTarget.handle(clientId(token))) {
            case Result.Success<DailyTargetView>(DailyTargetView target) -> ResponseEntity.ok(target);
            case Result.Failure<DailyTargetView>(DomainError error) -> NutritionProblems.toResponse(error);
        };
    }

    private static UUID clientId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
