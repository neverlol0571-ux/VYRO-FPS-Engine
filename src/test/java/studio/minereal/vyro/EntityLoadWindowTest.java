package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EntityLoadWindowTest {
    @Test
    void emptyWindowHasNoSamplesOrLoad() {
        EntityLoadWindow.Summary summary = new EntityLoadWindow().snapshot();

        assertEquals(0, summary.samples());
        assertEquals(0.0, summary.averageEntities());
        assertEquals(0, summary.maxEntities());
        assertEquals(0.0, summary.averagePlayers());
        assertEquals(0, summary.maxPlayers());
        assertEquals(0.0, summary.averageCostNanos());
    }

    @Test
    void reportsAverageAndMaximumForEntityPlayerAndSamplingCost() {
        EntityLoadWindow window = new EntityLoadWindow();
        window.add(10, 2, 1_000L);
        window.add(30, 4, 3_000L);

        EntityLoadWindow.Summary summary = window.snapshot();

        assertEquals(2, summary.samples());
        assertEquals(20.0, summary.averageEntities());
        assertEquals(30, summary.maxEntities());
        assertEquals(3.0, summary.averagePlayers());
        assertEquals(4, summary.maxPlayers());
        assertEquals(2_000.0, summary.averageCostNanos());
    }

    @Test
    void retainsOnlyTheMostRecentSixtySamples() {
        EntityLoadWindow window = new EntityLoadWindow();
        for (int i = 1; i <= 65; i++) {
            window.add(i, i / 5, i * 100L);
        }

        EntityLoadWindow.Summary summary = window.snapshot();

        assertEquals(60, summary.samples());
        assertEquals(35.5, summary.averageEntities());
        assertEquals(65, summary.maxEntities());
        assertEquals(402.0 / 60.0, summary.averagePlayers());
        assertEquals(13, summary.maxPlayers());
        assertEquals(3_550.0, summary.averageCostNanos());
    }

    @Test
    void clearDropsPreviousWorldSamples() {
        EntityLoadWindow window = new EntityLoadWindow();
        window.add(100, 8, 9_000L);
        window.clear();

        EntityLoadWindow.Summary summary = window.snapshot();

        assertEquals(0, summary.samples());
        assertEquals(0.0, summary.averageEntities());
        assertEquals(0, summary.maxEntities());
    }
}
