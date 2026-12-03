package com.fitsync.metrics.web;

import com.fitsync.metrics.application.BodyWeightHistoryView;
import com.fitsync.metrics.application.BodyWeightView;
import com.fitsync.metrics.application.GetBodyWeightHistoryHandler;
import com.fitsync.metrics.application.GetBodyWeightHistoryQuery;
import com.fitsync.metrics.application.LogBodyWeightCommand;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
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

/**
 * Body weight (FR-14) and its chart with the 7-day moving average (FR-15), for clients only (specification,
 * section 10: {@code POST /body-weight}). The client is the {@code sub} of the verified token (NFR-02).
 */
@RestController
@RequestMapping("/api/v1/body-weight")
@PreAuthorize("hasRole('CLIENT')")
class BodyWeightController {

    /** {@code date} is the client's local day, e.g. {@code "2026-12-03"}; {@code kg} e.g. {@code 75.4}. */
    record LogBodyWeightRequest(LocalDate date, BigDecimal kg) {
    }

    private final CommandDispatcher commands;
    private final GetBodyWeightHistoryHandler history;

    BodyWeightController(CommandDispatcher commands, GetBodyWeightHistoryHandler history) {
        this.commands = commands;
        this.history = history;
    }

    /**
     * {@code POST /api/v1/body-weight}: logs the day's weight, or corrects it if the day already has one; answers
     * with the new 7-day average. 200 in both cases: the result is "the day's weight is now this".
     */
    @PostMapping
    ResponseEntity<?> log(@AuthenticationPrincipal Jwt token, @RequestBody LogBodyWeightRequest request) {
        return switch (commands.dispatch(new LogBodyWeightCommand(clientId(token), request.date(), request.kg()))) {
            case Result.Success<BodyWeightView>(BodyWeightView weighIn) -> ResponseEntity.ok(weighIn);
            case Result.Failure<BodyWeightView>(DomainError error) -> MetricsProblems.toResponse(error);
        };
    }

    /** {@code GET /api/v1/body-weight?from=2026-11-01&to=2026-11-30}: one point per day; default the last 30 days. */
    @GetMapping
    ResponseEntity<?> history(@AuthenticationPrincipal Jwt token,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                              LocalDate from,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                              LocalDate to) {
        return switch (history.handle(new GetBodyWeightHistoryQuery(clientId(token), from, to))) {
            case Result.Success<BodyWeightHistoryView>(BodyWeightHistoryView chart) -> ResponseEntity.ok(chart);
            case Result.Failure<BodyWeightHistoryView>(DomainError error) -> MetricsProblems.toResponse(error);
        };
    }

    private static UUID clientId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
