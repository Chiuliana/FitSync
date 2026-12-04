package com.fitsync.reporting.web;

import com.fitsync.reporting.application.DashboardFacade;
import com.fitsync.reporting.application.DashboardView;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-26: the client's day on one screen, from one call to the {@link DashboardFacade}. Clients only. */
@RestController
@PreAuthorize("hasRole('CLIENT')")
class DashboardController {

    private final DashboardFacade dashboard;

    DashboardController(DashboardFacade dashboard) {
        this.dashboard = dashboard;
    }

    /** {@code GET /api/v1/dashboard?date=2026-12-22}; today without a date. */
    @GetMapping("/api/v1/dashboard")
    DashboardView dashboard(@AuthenticationPrincipal Jwt token,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                            LocalDate date) {
        return dashboard.dashboard(UUID.fromString(token.getSubject()), date);
    }
}
