package studio.minereal.vyro;

import java.util.List;
import java.util.Locale;

/** Case-insensitive, locale-stable filtering for diagnostic report lines. */
final class DiagnosticsFilter {
    private DiagnosticsFilter() {}

    static List<String> filter(List<String> lines, String query) {
        if (lines == null || lines.isEmpty()) return List.of();
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) return List.copyOf(lines);
        return lines.stream()
            .filter(line -> line != null && line.toLowerCase(Locale.ROOT).contains(normalized))
            .toList();
    }
}
