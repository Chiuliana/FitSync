package com.fitsync.reporting.infrastructure;

import com.fitsync.reporting.application.DashboardFacade;
import com.fitsync.reporting.application.ExportReportHandler;
import com.fitsync.reporting.application.GetReportHandler;
import com.fitsync.reporting.domain.CoachClientReport;
import com.fitsync.reporting.domain.CoachRelation;
import com.fitsync.reporting.domain.GoalLookup;
import com.fitsync.reporting.domain.MonthlyReport;
import com.fitsync.reporting.domain.NutritionLog;
import com.fitsync.reporting.domain.ReportPeriod;
import com.fitsync.reporting.domain.WeeklyReport;
import com.fitsync.reporting.domain.WeightLog;
import com.fitsync.reporting.domain.WorkoutLog;
import java.time.Clock;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires Reporting (FR-26 to FR-28): the dashboard Facade, and the four report generators (Template Method): the
 * client's weekly and monthly reports, and the coach's per-client report for a week and for a month.
 */
@Configuration
class ReportingConfiguration {

    @Bean
    DashboardFacade dashboardFacade(NutritionLog nutrition, WorkoutLog workouts, WeightLog weights, GoalLookup goals,
                                    Clock clock) {
        return new DashboardFacade(nutrition, workouts, weights, goals, clock);
    }

    @Bean
    GetReportHandler getReportHandler(WorkoutLog workouts, WeightLog weights, NutritionLog nutrition,
                                      CoachRelation coaching, Clock clock) {
        return new GetReportHandler(
                Map.of(ReportPeriod.WEEK, new WeeklyReport(workouts, weights, nutrition),
                        ReportPeriod.MONTH, new MonthlyReport(workouts, weights, nutrition)),
                Map.of(ReportPeriod.WEEK,
                        new CoachClientReport(ReportPeriod.WEEK, coaching, workouts, weights, nutrition),
                        ReportPeriod.MONTH,
                        new CoachClientReport(ReportPeriod.MONTH, coaching, workouts, weights, nutrition)),
                clock);
    }

    @Bean
    ExportReportHandler exportReportHandler(GetReportHandler reports) {
        return new ExportReportHandler(reports);
    }
}
