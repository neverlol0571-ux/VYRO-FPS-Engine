package studio.minereal.vyro;

import java.util.Arrays;
import java.util.List;

/**
 * Low-overhead client frame-interval telemetry.
 *
 * Samples are collected from VYRO's HUD render callback. They are useful for
 * spotting long frame intervals, but are not a substitute for GPU timers or
 * an external frame-time profiler. No game settings are changed.
 */
public final class FrameTelemetry {
    private static final int CAPACITY = 240;
    private static final long[] FRAME_INTERVALS = new long[CAPACITY];
    private static int cursor;
    private static int count;
    private static long previousFrameNanos;
    private static long framesOver50ms;
    private static long framesOver100ms;
    private static long longestFrameNanos;
    private static long lastStutterNanos;
    private static long lastHeapSampleNanos;
    private static long lastHeapUsedBytes;
    private static long lastHeapMaxBytes;

    private FrameTelemetry() {}

    /** Called once per visible VYRO HUD frame on the render thread. */
    public static void recordFrame(long nowNanos) {
        if (previousFrameNanos != 0L) {
            long interval = nowNanos - previousFrameNanos;
            if (interval > 0L && interval < 5_000_000_000L) {
                FRAME_INTERVALS[cursor] = interval;
                cursor = (cursor + 1) % CAPACITY;
                count = Math.min(count + 1, CAPACITY);
                longestFrameNanos = Math.max(longestFrameNanos, interval);
                if (interval >= 100_000_000L) {
                    framesOver100ms++;
                    framesOver50ms++;
                    lastStutterNanos = nowNanos;
                } else if (interval >= 50_000_000L) {
                    framesOver50ms++;
                    lastStutterNanos = nowNanos;
                }
            }
        }
        previousFrameNanos = nowNanos;

        if (nowNanos - lastHeapSampleNanos >= 1_000_000_000L) {
            Runtime runtime = Runtime.getRuntime();
            lastHeapUsedBytes = runtime.totalMemory() - runtime.freeMemory();
            lastHeapMaxBytes = runtime.maxMemory();
            lastHeapSampleNanos = nowNanos;
        }
    }

    /** Snapshot formatting occurs only when the user requests the command. */
    public static List<String> snapshotLines() {
        if (count == 0) {
            return List.of("§7No frame samples yet. Keep the VYRO HUD visible for a few seconds.");
        }

        long[] sorted = Arrays.copyOf(FRAME_INTERVALS, count);
        Arrays.sort(sorted);
        long sum = 0L;
        for (long sample : sorted) sum += sample;
        double averageMs = sum / (double) count / 1_000_000.0;
        double p95Ms = sorted[Math.min(count - 1, (int) Math.ceil(count * 0.95) - 1)] / 1_000_000.0;
        double maxMs = longestFrameNanos / 1_000_000.0;
        double heapUsedMiB = lastHeapUsedBytes / 1_048_576.0;
        double heapMaxMiB = lastHeapMaxBytes / 1_048_576.0;

        return List.of(
            String.format(java.util.Locale.ROOT,
                "Samples: %d | avg %.1f ms | p95 %.1f ms | max %.1f ms",
                count, averageMs, p95Ms, maxMs),
            "Long frames: >=50ms " + framesOver50ms + " | >=100ms " + framesOver100ms,
            lastStutterNanos == 0L ? "Last long frame: none recorded"
                : "Last long frame timestamp: " + (lastStutterNanos / 1_000_000L) + " ms monotonic",
            lastHeapMaxBytes == 0L ? "Heap sample: unavailable"
                : String.format(java.util.Locale.ROOT, "Heap sample: %.0f / %.0f MiB", heapUsedMiB, heapMaxMiB),
            "Note: HUD frame intervals are client-side observations, not GPU timings."
        );
    }
}
