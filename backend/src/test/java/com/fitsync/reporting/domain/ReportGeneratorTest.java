package com.fitsync.reporting.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * <b>Template Method</b> (FR-27): {@code generate} runs the same steps in the same order for every report and cannot
 * be overridden; a subclass only fills in its steps. A refused report stops at the first step and reads nothing.
 */
class ReportGeneratorTest {

    private static final UserId ANA = new UserId(UUID.randomUUID());
    private static final LocalDate WEDNESDAY = LocalDate.parse("2026-12-23");

    private final ReportingFakes modules = new ReportingFakes();

    /** A concrete class that writes down each step the template method calls. */
    private final class RecordingReport extends ReportGenerator {
        final List<String> steps = new ArrayList<>();
        boolean refuse;

        RecordingReport() {
            super(modules.workoutLog, modules.weightLog, modules.nutritionLog);
        }

        @Override
        protected Optional<DomainError> checkAccess(ReportRequest request) {
            steps.add("checkAccess");
            return refuse ? Optional.of(ReportingErrors.CLIENT_NOT_FOUND) : Optional.empty();
        }

        @Override
        protected String kind() {
            steps.add("kind");
            return "TEST";
        }

        @Override
        protected Period period(LocalDate date) {
            steps.add("period");
            return new Period(date, date.plusDays(1));
        }

        @Override
        protected List<Period> rows(Period period) {
            steps.add("rows");
            return period.days().stream().map(Period::day).toList();
        }

        @Override
        protected String rowLabel(Period row) {
            steps.add("rowLabel");
            return row.from().toString();
        }

        @Override
        protected String title(Period period) {
            steps.add("title");
            return "Test report";
        }

        @Override
        protected List<String> notes(ClientHistory history) {
            steps.add("notes");
            return List.of("a note");
        }
    }

    @Test
    void theStepsRunInTheSameOrderEveryTime() {
        var report = new RecordingReport();

        var result = report.generate(new ReportRequest(ANA, ANA, WEDNESDAY)).orElseThrow();

        assertThat(report.steps).containsExactly("checkAccess", "period", "rows", "rowLabel", "rowLabel", "kind",
                "title", "notes");
        assertThat(result.kind()).isEqualTo("TEST");
        assertThat(result.period()).isEqualTo(new Period(WEDNESDAY, WEDNESDAY.plusDays(1)));
        assertThat(result.rows()).extracting(ReportRow::label).containsExactly("2026-12-23", "2026-12-24");
        assertThat(result.notes()).containsExactly("a note");
        assertThat(modules.reads).isEqualTo(4);                    // workouts, weigh-ins, and one per nutrition day
    }

    @Test
    void aRefusedReportStopsAtTheFirstStepAndReadsNothing() {
        var report = new RecordingReport();
        report.refuse = true;

        assertThat(report.generate(new ReportRequest(ANA, ANA, WEDNESDAY)))
                .isEqualTo(Result.failure(ReportingErrors.CLIENT_NOT_FOUND));
        assertThat(report.steps).containsExactly("checkAccess");
        assertThat(modules.reads).isZero();
    }

    @Test
    void theSkeletonCannotBeOverridden() throws NoSuchMethodException {
        var template = ReportGenerator.class.getMethod("generate", ReportRequest.class);

        assertThat(Modifier.isFinal(template.getModifiers())).isTrue();
        assertThat(Modifier.isAbstract(ReportGenerator.class.getModifiers())).isTrue();
    }

    @Test
    void byDefaultOnlyTheClientThemselvesMaySeeTheirReport() {
        var weekly = new WeeklyReport(modules.workoutLog, modules.weightLog, modules.nutritionLog);

        assertThat(weekly.generate(new ReportRequest(new UserId(UUID.randomUUID()), ANA, WEDNESDAY)))
                .isEqualTo(Result.failure(ReportingErrors.CLIENT_NOT_FOUND));
        assertThat(weekly.generate(new ReportRequest(ANA, ANA, WEDNESDAY)).isSuccess()).isTrue();
    }
}
