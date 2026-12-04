package com.fitsync.reporting.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** FR-27: the week is Monday to Sunday; the month is the calendar month, split into calendar weeks. */
class ReportPeriodTest {

    private static Period period(String from, String to) {
        return new Period(LocalDate.parse(from), LocalDate.parse(to));
    }

    @Test
    void aWeekRunsFromMondayToSunday() {
        assertThat(ReportPeriod.WEEK.around(LocalDate.parse("2026-12-27"))).isEqualTo(period("2026-12-21", "2026-12-27"));
        assertThat(ReportPeriod.WEEK.around(LocalDate.parse("2026-12-21"))).isEqualTo(period("2026-12-21", "2026-12-27"));
        assertThat(ReportPeriod.WEEK.rows(period("2026-12-21", "2026-12-27"))).hasSize(7)
                .first().isEqualTo(Period.day(LocalDate.parse("2026-12-21")));
    }

    @Test
    void aMonthIsSplitIntoCalendarWeeksCutAtItsEdges() {
        var december = ReportPeriod.MONTH.around(LocalDate.parse("2026-12-15"));

        assertThat(december).isEqualTo(period("2026-12-01", "2026-12-31"));
        assertThat(ReportPeriod.MONTH.rows(december)).containsExactly(
                period("2026-12-01", "2026-12-06"), period("2026-12-07", "2026-12-13"),
                period("2026-12-14", "2026-12-20"), period("2026-12-21", "2026-12-27"),
                period("2026-12-28", "2026-12-31"));
        assertThat(ReportPeriod.MONTH.around(LocalDate.parse("2028-02-10"))).isEqualTo(period("2028-02-01", "2028-02-29"));
    }

    @Test
    void aPeriodKnowsItsDays() {
        var period = period("2026-12-30", "2027-01-02");

        assertThat(period.days()).hasSize(4);
        assertThat(period.contains(LocalDate.parse("2027-01-02"))).isTrue();
        assertThat(period.contains(LocalDate.parse("2027-01-03"))).isFalse();
        assertThat(period).hasToString("2026-12-30 to 2027-01-02");
        assertThatIllegalArgumentException().isThrownBy(() -> period("2026-12-02", "2026-12-01"));
    }
}
