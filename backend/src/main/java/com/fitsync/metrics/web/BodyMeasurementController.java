package com.fitsync.metrics.web;

import com.fitsync.metrics.application.GetMeasurementsHandler;
import com.fitsync.metrics.application.LogMeasurementCommand;
import com.fitsync.metrics.application.MeasurementView;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Body measurements (FR-14): waist, chest, arm and thigh per day, for clients only; each sees only their own. */
@RestController
@RequestMapping("/api/v1/body-measurements")
@PreAuthorize("hasRole('CLIENT')")
class BodyMeasurementController {

    record LogMeasurementRequest(LocalDate date, BigDecimal waistCm, BigDecimal chestCm, BigDecimal armCm,
                                 BigDecimal thighCm) {
    }

    private final CommandDispatcher commands;
    private final GetMeasurementsHandler measurements;

    BodyMeasurementController(CommandDispatcher commands, GetMeasurementsHandler measurements) {
        this.commands = commands;
        this.measurements = measurements;
    }

    /** {@code POST /api/v1/body-measurements}: sets the parts given for the day; the others keep their value. */
    @PostMapping
    ResponseEntity<?> log(@AuthenticationPrincipal Jwt token, @RequestBody LogMeasurementRequest request) {
        var command = new LogMeasurementCommand(clientId(token), request.date(), request.waistCm(), request.chestCm(),
                request.armCm(), request.thighCm());
        return switch (commands.dispatch(command)) {
            case Result.Success<MeasurementView>(MeasurementView day) -> ResponseEntity.ok(day);
            case Result.Failure<MeasurementView>(DomainError error) -> MetricsProblems.toResponse(error);
        };
    }

    /** {@code GET /api/v1/body-measurements?days=90}: the days measured, the newest first. */
    @GetMapping
    List<MeasurementView> list(@AuthenticationPrincipal Jwt token, @RequestParam(defaultValue = "90") int days) {
        return measurements.handle(clientId(token), days);
    }

    private static UUID clientId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
