package com.fitsync.reporting.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/** Small helpers that turn numbers and dates into the words of a report. */
final class ReportText {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    /** {@code 2026-12-21} → "21 Dec 2026". */
    static String day(LocalDate date) {
        return DAY.format(date);
    }

    /** {@code 2026-12-21} → "Mon 21 Dec". */
    static String dayOfWeek(LocalDate date) {
        return date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + date.getDayOfMonth() + " "
                + date.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
    }

    /** {@code 2026-12-21} → "December 2026". */
    static String month(LocalDate date) {
        return MONTH.format(date);
    }

    /** "21 Dec 2026 – 27 Dec 2026". */
    static String range(Period period) {
        return day(period.from()) + " – " + day(period.to());
    }

    /** {@code 1200.50} → "1200.5 kg"; {@code -0.80} → "-0.8 kg". */
    static String kg(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString() + " kg";
    }

    /** {@code -0.8} → "-0.8 kg", {@code 0.5} → "+0.5 kg". */
    static String signedKg(BigDecimal value) {
        return (value.signum() > 0 ? "+" : "") + kg(value);
    }

    /** "1 workout", "3 workouts". */
    static String count(int count, String noun) {
        return count + " " + noun + (count == 1 ? "" : "s");
    }

    private ReportText() {
    }
}
