package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FeatureSearchTest {
    @Test void trimsAndNormalizesQueriesWithoutLocaleDependence() {
        assertEquals("броня", FeatureSearch.normalize("  БРОНЯ  "));
        assertEquals("", FeatureSearch.normalize(null));
        assertEquals("", FeatureSearch.normalize("   "));
    }

    @Test void searchesRussianTitlesAndDescriptionsCaseInsensitively() {
        assertTrue(FeatureSearch.matches("Armor HUD", "Показывает прочность брони", "armor_hud", "PvP", "ПРОЧНОСТЬ"));
        assertTrue(FeatureSearch.matches("FPS Counter", "Показывает текущий FPS", "fps_counter", "Интерфейс", "fps"));
    }

    @Test void searchesIdentifiersAndCategories() {
        assertTrue(FeatureSearch.matches("MiniMap", "Локальная карта", "minimap", "Производительность", "minimap"));
        assertTrue(FeatureSearch.matches("MiniMap", "Локальная карта", "minimap", "Производительность", "производительность"));
    }

    @Test void emptyQueryMatchesEverythingAndMissingFieldsAreSafe() {
        assertTrue(FeatureSearch.matches(null, null, null, null, " "));
        assertFalse(FeatureSearch.matches(null, null, null, null, "unknown"));
    }

    @Test void unmatchedQueryDoesNotMatch() {
        assertFalse(FeatureSearch.matches("Armor HUD", "Показывает прочность брони", "armor_hud", "PvP", "minimap"));
    }

    @Test void escapeClearsOnlyAnActiveSearchQuery() {
        assertTrue(FeatureSearch.shouldClearOnEscape("armor"));
        assertTrue(FeatureSearch.shouldClearOnEscape("  БРОНЯ  "));
        assertFalse(FeatureSearch.shouldClearOnEscape(""));
        assertFalse(FeatureSearch.shouldClearOnEscape("   "));
        assertFalse(FeatureSearch.shouldClearOnEscape(null));
    }

    @Test void statusFilterIncludesAllEnabledOrDisabledModules() {
        assertTrue(FeatureSearch.matchesStatus(true, "ALL"));
        assertTrue(FeatureSearch.matchesStatus(false, "ALL"));
        assertTrue(FeatureSearch.matchesStatus(true, "ON"));
        assertFalse(FeatureSearch.matchesStatus(false, "ON"));
        assertTrue(FeatureSearch.matchesStatus(false, "OFF"));
        assertFalse(FeatureSearch.matchesStatus(true, "OFF"));
        assertTrue(FeatureSearch.matchesStatus(false, null));
    }

    @Test void statusFilterCyclesAndHasReadableLabels() {
        assertEquals("ON", FeatureSearch.nextStatusFilter("ALL"));
        assertEquals("OFF", FeatureSearch.nextStatusFilter("ON"));
        assertEquals("ALL", FeatureSearch.nextStatusFilter("OFF"));
        assertEquals("ON", FeatureSearch.nextStatusFilter(null));
        assertEquals("все модули", FeatureSearch.statusFilterLabel("ALL"));
        assertEquals("только включённые", FeatureSearch.statusFilterLabel("ON"));
        assertEquals("только выключенные", FeatureSearch.statusFilterLabel("OFF"));
    }

    @Test void resultSummaryReportsVisibleRangeAndHandlesEmptyOrInvalidRanges() {
        assertEquals("Показано 1–5 из 12", FeatureSearch.resultSummary(12, 0, 5));
        assertEquals("Показано 6–10 из 12", FeatureSearch.resultSummary(12, 5, 5));
        assertEquals("Показано 12–12 из 12", FeatureSearch.resultSummary(12, 99, 5));
        assertEquals("Показано 1–1 из 3", FeatureSearch.resultSummary(3, -4, 0));
        assertEquals("Ничего не найдено", FeatureSearch.resultSummary(0, 0, 5));
    }

    @Test void keyboardSelectionWrapsAndHandlesEmptyLists() {
        assertEquals(0, FeatureSearch.nextIndex(-1, 1, 3));
        assertEquals(2, FeatureSearch.nextIndex(-1, -1, 3));
        assertEquals(0, FeatureSearch.nextIndex(2, 1, 3));
        assertEquals(2, FeatureSearch.nextIndex(0, -1, 3));
        assertEquals(-1, FeatureSearch.nextIndex(0, 1, 0));
    }

    @Test void pageNavigationMovesByPageAndClampsAtListEdges() {
        assertEquals(5, FeatureSearch.pageIndex(2, 1, 3, 10));
        assertEquals(0, FeatureSearch.pageIndex(2, -1, 3, 10));
        assertEquals(9, FeatureSearch.pageIndex(8, 1, 3, 10));
        assertEquals(0, FeatureSearch.pageIndex(-1, 1, 3, 10));
        assertEquals(9, FeatureSearch.pageIndex(-1, -1, 3, 10));
        assertEquals(-1, FeatureSearch.pageIndex(0, 1, 3, 0));
    }
}
