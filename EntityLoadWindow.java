package studio.minereal.vyro;

/**
 * Fixed-size rolling window for low-frequency entity telemetry.
 * The window stores primitive values only and allocates only when a report is requested.
 */
final class EntityLoadWindow {
    static final int CAPACITY = 60;

    private final int[] entities = new int[CAPACITY];
    private final int[] players = new int[CAPACITY];
    private final long[] sampleCostsNanos = new long[CAPACITY];
    private int cursor;
    private int count;

    void add(int entityCount, int playerCount, long sampleCostNanos) {
        entities[cursor] = Math.max(0, entityCount);
        players[cursor] = Math.max(0, playerCount);
        sampleCostsNanos[cursor] = Math.max(0L, sampleCostNanos);
        cursor = (cursor + 1) % CAPACITY;
        count = Math.min(count + 1, CAPACITY);
    }

    void clear() {
        cursor = 0;
        count = 0;
    }

    Summary snapshot() {
        if (count == 0) return new Summary(0, 0.0, 0, 0.0, 0, 0.0);

        long entitySum = 0L;
        long playerSum = 0L;
        long costSum = 0L;
        int maxEntities = 0;
        int maxPlayers = 0;
        for (int i = 0; i < count; i++) {
            entitySum += entities[i];
            playerSum += players[i];
            costSum += sampleCostsNanos[i];
            maxEntities = Math.max(maxEntities, entities[i]);
            maxPlayers = Math.max(maxPlayers, players[i]);
        }
        return new Summary(count, entitySum / (double) count, maxEntities,
            playerSum / (double) count, maxPlayers, costSum / (double) count);
    }

    record Summary(int samples, double averageEntities, int maxEntities,
                   double averagePlayers, int maxPlayers, double averageCostNanos) {}
}
