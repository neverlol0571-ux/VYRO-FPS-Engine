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

    static int nextIndex(int currentIndex, int direction, int size) {
        if (size <= 0) return -1;
        if (currentIndex < 0 || currentIndex >= size) return direction < 0 ? size - 1 : 0;
        return Math.floorMod(currentIndex + (direction < 0 ? -1 : 1), size);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
