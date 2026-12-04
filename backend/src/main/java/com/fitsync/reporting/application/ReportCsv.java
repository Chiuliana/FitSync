package com.fitsync.reporting.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Writes a report as CSV (RFC 4180): a header, one line per row, and a TOTAL line with the summary. Numbers use a dot
 * and no thousands separator; an empty cell means "nothing logged". Lines end with CRLF, as the RFC says.
 */
final class ReportCsv {

    static final String HEADER = "label,from,to,workouts,working_sets,volume_kg,average_kcal,average_water_ml,weight_kg";
    private static final String LINE_END = "\r\n";

    static String write(ReportView report) {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (ReportView.Row row : report.rows()) {
            lines.add(line(row.label(), row.from(), row.to(), row.workouts(), row.workingSets(), row.volumeKg(),
                    row.averageKcal(), row.averageWaterMl(), row.weightKg()));
        }
        var total = report.summary();
        lines.add(line("TOTAL", report.from(), report.to(), total.workouts(), total.workingSets(), total.volumeKg(),
                total.averageKcal(), total.averageWaterMl(), total.weightEndKg()));
        return String.join(LINE_END, lines) + LINE_END;
    }

    private static String line(Object... cells) {
        return Stream.of(cells).map(ReportCsv::cell).collect(Collectors.joining(","));
    }

    /** A cell: empty for {@code null}; quoted, with quotes doubled, when it holds a comma, a quote or a line break. */
    static String cell(Object value) {
        if (value == null) {
            return "";
        }
        var text = value instanceof BigDecimal number ? number.stripTrailingZeros().toPlainString() : value.toString();
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    private ReportCsv() {
    }
}
