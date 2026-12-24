package studio.minereal.vyro;

import java.util.Locale;

/** Locale-stable search matching for the module list. */
final class FeatureSearch {
    private FeatureSearch() {}

    static String normalize(String query) {
        return query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    }

    static boolean matches(String title, String description, String id, String category, String query) {
        String normalized = normalize(query);
        if (normalized.isEmpty()) return true;
        String searchable = String.join(" ",
            safe(title), safe(description), safe(id), safe(category)).toLowerCase(Locale.ROOT);
        return searchable.contains(normalized);
    }

    static boolean shouldClearOnEscape(String query) {
        return !normalize(query).isEmpty();
    }

    static boolean matchesStatus(boolean enabled, String filter) {
        return switch (filter == null ? "ALL" : filter.toUpperCase(Locale.ROOT)) {
            case "ON" -> enabled;
            case "OFF" -> !enabled;
            default -> true;
        };
    }

    static String nextStatusFilter(String filter) {
        return switch (filter == null ? "ALL" : filter.toUpperCase(Locale.ROOT)) {
            case "ALL" -> "ON";
            case "ON" -> "OFF";
            default -> "ALL";
        };
    }

    static String statusFilterLabel(String filter) {
        return switch (filter == null ? "ALL" : filter.toUpperCase(Locale.ROOT)) {
            case "ON" -> "только включённые";
            case "OFF" -> "только выключенные";
            default -> "все модули";
        };
    }

    static String resultSummary(int total, int offset, int pageSize) {
        if (total <= 0) return "Ничего не найдено";
        int start = Math.max(0, Math.min(offset, total - 1));
        int end = Math.min(total, start + Math.max(1, pageSize));
        return "Показано " + (start + 1) + "–" + end + " из " + total;
    }

    static int nextIndex(int currentIndex, int direction, int size) {
        if (size <= 0) return -1;
        if (currentIndex < 0 || currentIndex >= size) return direction < 0 ? size - 1 : 0;
        return Math.floorMod(currentIndex + (direction < 0 ? -1 : 1), size);
    }

    static int pageIndex(int currentIndex, int direction, int pageSize, int size) {
        if (size <= 0) return -1;
        if (currentIndex < 0 || currentIndex >= size) return direction < 0 ? size - 1 : 0;
        int step = Math.max(1, pageSize);
        int target = currentIndex + (direction < 0 ? -step : step);
        return Math.max(0, Math.min(size - 1, target));
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
