package studio.minereal.vyro;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;

import java.util.List;
import java.util.Locale;

/**
 * Low-frequency, read-only entity-load observations.
 * Uses ClientWorld's aggregate count APIs and never iterates or retains entities.
 */
public final class EntityTelemetry {
    private static final long SAMPLE_INTERVAL_NANOS = 1_000_000_000L;
    private static final EntityLoadWindow WINDOW = new EntityLoadWindow();
    private static final WorldSessionTracker WORLD_SESSION = new WorldSessionTracker();

    private static long lastSampleNanos;
    private static long lastSampleCostNanos;
    private static int regularEntityCount;
    private static int playerCount;
    private static boolean sampleAvailable;

    private EntityTelemetry() {}

    /** Called from END_CLIENT_TICK; samples at most once per second. */
    public static void tick(MinecraftClient client, long nowNanos) {
        ClientWorld world = client.world;
        if (WORLD_SESSION.update(world)) clear();
        if (world == null) return;
        if (lastSampleNanos != 0L && nowNanos >= lastSampleNanos
            && nowNanos - lastSampleNanos < SAMPLE_INTERVAL_NANOS) {
            return;
        }

        long start = System.nanoTime();
        regularEntityCount = world.getRegularEntityCount();
        playerCount = world.getPlayers().size();
        lastSampleCostNanos = Math.max(0L, System.nanoTime() - start);
        lastSampleNanos = nowNanos;
        sampleAvailable = true;
        WINDOW.add(regularEntityCount, playerCount, lastSampleCostNanos);
    }

    private static void clear() {
        lastSampleNanos = 0L;
        lastSampleCostNanos = 0L;
        regularEntityCount = 0;
        playerCount = 0;
        sampleAvailable = false;
        WINDOW.clear();
    }


    public static int currentEntityCount() { return sampleAvailable ? regularEntityCount : -1; }

    public static List<String> statusLines() {
        if (!sampleAvailable) {
            return List.of("No entity sample yet; join a world and wait up to one second.");
        }
        long ageNanos = Math.max(0L, System.nanoTime() - lastSampleNanos);
        EntityLoadWindow.Summary summary = WINDOW.snapshot();
        return List.of(
            "Now: " + regularEntityCount + " regular entities | " + playerCount + " players",
            String.format(Locale.ROOT, "Last 60 samples: %d | entities avg %.1f / max %d | players avg %.1f / max %d",
                summary.samples(), summary.averageEntities(), summary.maxEntities(),
                summary.averagePlayers(), summary.maxPlayers()),
            String.format(Locale.ROOT, "Sample age: %.2f s | latest cost %.3f ms | avg cost %.3f ms",
                ageNanos / 1_000_000_000.0, lastSampleCostNanos / 1_000_000.0,
                summary.averageCostNanos() / 1_000_000.0),
            "Read-only aggregate counts; no entity iteration, entity retention, culling, or gameplay changes."
        );
    }
}
