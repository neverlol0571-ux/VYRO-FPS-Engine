package studio.minereal.vyro;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Bounded, allocation-free frame sampling with on-demand report formatting.
 * Measurements are taken only while the normal VYRO HUD is visible.
 */
public final class FrameTelemetry {
    private static final int CAPACITY = 240;
    private static final long[] FRAME_INTERVALS = new long[CAPACITY];
    private static int cursor;
    private static int count;
    private static long previousFrameNanos;
    private static long latestFrameIntervalNanos;
    private static long smoothedFrameIntervalNanos;
    private static long lastFrameSampleNanos;
    private static long lastHeapSampleNanos;
    private static long lastHeapUsedBytes;
    private static long lastHeapMaxBytes;
    private static final AdaptiveBudgetGovernor BUDGET_GOVERNOR = new AdaptiveBudgetGovernor();

    private FrameTelemetry() {}

    /** Clear frame history and adaptive pressure when entering a different client world. */
    public static void resetWorld() {
        Arrays.fill(FRAME_INTERVALS, 0L);
        cursor = 0;
        count = 0;
        previousFrameNanos = 0L;
        latestFrameIntervalNanos = 0L;
        smoothedFrameIntervalNanos = 0L;
        lastFrameSampleNanos = 0L;
        lastHeapSampleNanos = 0L;
        lastHeapUsedBytes = 0L;
        lastHeapMaxBytes = 0L;
        BUDGET_GOVERNOR.reset();
    }

    public static void recordFrame(long nowNanos) {
        if (previousFrameNanos != 0L) {
            long interval = nowNanos - previousFrameNanos;
            if (interval > 0L && interval < 5_000_000_000L) {
                FRAME_INTERVALS[cursor] = interval;
                latestFrameIntervalNanos = interval;
                smoothedFrameIntervalNanos = smoothedFrameIntervalNanos == 0L
                    ? interval : smoothedFrameIntervalNanos + ((interval - smoothedFrameIntervalNanos) >> 3);
                lastFrameSampleNanos = nowNanos;
                cursor = (cursor + 1) % CAPACITY;
                count = Math.min(count + 1, CAPACITY);
            }
        }
        previousFrameNanos = nowNanos;

        if (lastHeapSampleNanos == 0L || nowNanos - lastHeapSampleNanos >= 1_000_000_000L) {
            Runtime runtime = Runtime.getRuntime();
            lastHeapUsedBytes = runtime.totalMemory() - runtime.freeMemory();
            lastHeapMaxBytes = runtime.maxMemory();
            lastHeapSampleNanos = nowNanos;
        }
    }

    /**
     * Returns a conservative budget for optional VYRO-only work. The signal is a smoothed
     * HUD frame interval and is ignored when stale; it is not a GPU or presentation timestamp.
     */
    public static long optionalWorkBudgetNanos(long nowNanos, long baselineBudgetNanos) {
        return BUDGET_GOVERNOR.budgetNanos(nowNanos, lastFrameSampleNanos, smoothedFrameIntervalNanos,
            lastHeapSampleNanos, lastHeapUsedBytes, lastHeapMaxBytes, baselineBudgetNanos);
    }

    public static String optionalWorkBudgetReason(long nowNanos) {
        BUDGET_GOVERNOR.budgetNanos(nowNanos, lastFrameSampleNanos, smoothedFrameIntervalNanos,
            lastHeapSampleNanos, lastHeapUsedBytes, lastHeapMaxBytes, 1_000_000L);
        return BUDGET_GOVERNOR.reason();
    }


    /** Rolling HUD frame-interval p95 in milliseconds, or NaN before samples exist. */
    public static double p95Millis() { return count == 0 ? Double.NaN : calculate().p95Ms; }

    public static List<String> snapshotLines() {
        if (count == 0) {
            return List.of("§7No frame samples yet. Keep the VYRO HUD visible for a few seconds.");
        }
        Stats stats = calculate();
        return List.of(
            String.format(Locale.ROOT, "Samples: %d/%d | avg %.1f ms | p50 %.1f ms | p95 %.1f ms | max %.1f ms",
                count, CAPACITY, stats.averageMs, stats.p50Ms, stats.p95Ms, stats.maxMs),
            "Long frames in rolling window: >=50ms " + stats.over50 + " | >=100ms " + stats.over100,
            heapLine(),
            "Frame intervals are client HUD observations, not GPU timings or exact presentation timestamps."
        );
    }

    public static List<String> healthLines() {
        if (count == 0) {
            return List.of("§7Waiting for visible HUD frame samples.");
        }
        Stats stats = calculate();
        String frameHealth = stats.p95Ms >= 100.0 ? "§cSEVERE FRAME SPIKES"
            : stats.p95Ms >= 50.0 ? "§eFRAME SPIKES DETECTED"
            : stats.p95Ms >= 33.4 ? "§eABOVE 30 FPS FRAME BUDGET"
            : "§aFRAME INTERVALS LOOK STEADY";
        String heapHealth = lastHeapMaxBytes <= 0L ? "§7HEAP UNKNOWN"
            : lastHeapUsedBytes * 100L / lastHeapMaxBytes >= 90L ? "§cHEAP PRESSURE HIGH"
            : lastHeapUsedBytes * 100L / lastHeapMaxBytes >= 75L ? "§eHEAP PRESSURE ELEVATED"
            : "§aHEAP PRESSURE NORMAL";
        return List.of(
            frameHealth,
            String.format(Locale.ROOT, "Frame p95 %.1f ms | avg %.1f ms | long frames %d",
                stats.p95Ms, stats.averageMs, stats.over50),
            heapHealth + " | " + heapLine(),
            "No graphics, memory, or mod settings were changed."
        );
    }

    private static String heapLine() {
        if (lastHeapMaxBytes <= 0L) return "Heap sample: unavailable";
        return String.format(Locale.ROOT, "Heap: %.0f / %.0f MiB (%.0f%%)",
            lastHeapUsedBytes / 1_048_576.0, lastHeapMaxBytes / 1_048_576.0,
            lastHeapUsedBytes * 100.0 / lastHeapMaxBytes);
    }

    private static Stats calculate() {
        long[] sorted = new long[count];
        long sum = 0L;
        long max = 0L;
        int over50 = 0;
        int over100 = 0;
        for (int i = 0; i < count; i++) {
            long value = FRAME_INTERVALS[i];
            sorted[i] = value;
            sum += value;
            max = Math.max(max, value);
            if (value >= 50_000_000L) over50++;
            if (value >= 100_000_000L) over100++;
        }
        Arrays.sort(sorted);
        int p50 = Math.min(count - 1, (int) Math.ceil(count * 0.50) - 1);
        int p95 = Math.min(count - 1, (int) Math.ceil(count * 0.95) - 1);
        return new Stats(sum / (double) count / 1_000_000.0,
            sorted[p50] / 1_000_000.0, sorted[p95] / 1_000_000.0,
            max / 1_000_000.0, over50, over100);
    }

    private record Stats(double averageMs, double p50Ms, double p95Ms,
                         double maxMs, int over50, int over100) {}
}
