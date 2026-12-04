package com.fitsync.reporting.web;

import com.fitsync.reporting.application.ExportReportHandler;
import com.fitsync.reporting.application.ExportReportQuery;
import com.fitsync.reporting.application.ExportedFile;
import com.fitsync.reporting.application.GetReportHandler;
import com.fitsync.reporting.application.GetReportQuery;
import com.fitsync.reporting.application.ReportView;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-27, FR-28: reports for clients and coaches. A client reads their own; a coach adds {@code ?clientId=} and gets
 * the per-client report, only for their own active clients. {@code date} is any day of the week or month (today
 * without one).
 */
@RestController
@RequestMapping("/api/v1/reports")
@PreAuthorize("hasAnyRole('CLIENT', 'COACH')")
class ReportController {

    private final GetReportHandler reports;
    private final ExportReportHandler export;

    ReportController(GetReportHandler reports, ExportReportHandler export) {
        this.reports = reports;
        this.export = export;
    }

    /** {@code GET /api/v1/reports/weekly} and {@code /monthly}. */
    @GetMapping("/{period:weekly|monthly}")
    ResponseEntity<?> report(Authentication user, @PathVariable String period,
                             @RequestParam(required = false) UUID clientId,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                             LocalDate date) {
        return switch (reports.handle(query(user, clientId, period, date))) {
            case Result.Success<ReportView>(ReportView report) -> ResponseEntity.ok(report);
            case Result.Failure<ReportView>(DomainError error) -> ReportingProblems.toResponse(error);
        };
    }

    /** {@code GET /api/v1/reports/export?format=csv&period=weekly}: the same report, as a file to download. */
    @GetMapping("/export")
    ResponseEntity<?> export(Authentication user, @RequestParam(defaultValue = "csv") String format,
                             @RequestParam(defaultValue = "weekly") String period,
                             @RequestParam(required = false) UUID clientId,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                             LocalDate date) {
        return switch (export.handle(new ExportReportQuery(query(user, clientId, period, date), format))) {
            case Result.Success<ExportedFile>(ExportedFile file) -> ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment().filename(file.fileName()).build().toString())
                    .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                    .body(file.content());
            case Result.Failure<ExportedFile>(DomainError error) -> ReportingProblems.toResponse(error);
        };
    }

    private static GetReportQuery query(Authentication user, UUID clientId, String period, LocalDate date) {
        boolean coach = user.getAuthorities().stream().anyMatch(role -> role.getAuthority().equals("ROLE_COACH"));
        return new GetReportQuery(UUID.fromString(user.getName()), coach, clientId, period, date);
    }
}
