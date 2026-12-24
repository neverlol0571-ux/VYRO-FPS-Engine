package studio.minereal.vyro;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Low-cost local adaptive controller. No model, screenshots, or world mutation. */
public final class VnaeController {
    private static final int CAPACITY = 120;
    private static final int VERIFICATION_CAPACITY = 60;
    private static final long EVALUATION_INTERVAL_NANOS = 1_000_000_000L;
    private static final long[] FRAME_INTERVALS = new long[CAPACITY];
    private static final long[] SORT_BUFFER = new long[CAPACITY];
    private static final long[] VERIFICATION_INTERVALS = new long[VERIFICATION_CAPACITY];
    private static final long[] VERIFICATION_SORT_BUFFER = new long[VERIFICATION_CAPACITY];
    private static boolean enabled;
    private static int cursor, count, healthyEvaluations;
    private static long previousFrameNanos, lastEvaluationNanos, lastHeapSampleNanos;
    private static long heapUsedBytes, heapMaxBytes;
    private static double p95FrameMs = Double.NaN;
    private static int verificationCursor, verificationCount;
    private static boolean verificationActive;
    private static double verificationP95Ms = Double.NaN;
    private static VnaePolicy.Tier tier = VnaePolicy.Tier.BALANCED;
    private static String reason = "disabled";

    private VnaeController() {}

    public static void setEnabled(boolean value) {
        enabled = value;
        previousFrameNanos = 0L;
        lastEvaluationNanos = 0L;
        lastHeapSampleNanos = 0L;
        count = cursor = healthyEvaluations = 0;
        p95FrameMs = Double.NaN;
        verificationCursor = verificationCount = 0;
        verificationActive = false;
        verificationP95Ms = Double.NaN;
        tier = VnaePolicy.Tier.BALANCED;
        reason = value ? "warming up: collecting frame-time samples" : "disabled";
    }

    public static boolean isEnabled() { return enabled; }
    public static double frameP95Ms() { return p95FrameMs; }
    public static double heapPercent() {
        return heapMaxBytes <= 0L ? -1.0 : heapUsedBytes * 100.0 / heapMaxBytes;
    }
    public static String currentReason() { return reason; }

    /** Snapshot for optional background inference; null until all required telemetry is valid. */
    public static VnaeAiObservation currentObservation() {
        if (!enabled || count < 30 || !Double.isFinite(p95FrameMs)
            || heapMaxBytes <= 0L || tier == null) return null;
        double memory = Math.max(0.0, Math.min(100.0, heapUsedBytes * 100.0 / heapMaxBytes));
        return new VnaeAiObservation(Math.max(0.0, p95FrameMs), memory, count, tier);
    }

    /** Called by a no-draw HUD hook. Steady-state work is one primitive ring-buffer write. */
    public static void recordFrame(long nowNanos) {
        if (!enabled) return;
        if (previousFrameNanos != 0L) {
            long interval = nowNanos - previousFrameNanos;
            if (interval > 0L && interval < 5_000_000_000L) {
                FRAME_INTERVALS[cursor] = interval;
                cursor = (cursor + 1) % CAPACITY;
                count = Math.min(count + 1, CAPACITY);
                if (verificationActive && Double.isNaN(verificationP95Ms)) {
                    VERIFICATION_INTERVALS[verificationCursor] = interval;
                    verificationCursor = (verificationCursor + 1) % VERIFICATION_CAPACITY;
                    verificationCount++;
                    if (verificationCount >= VERIFICATION_CAPACITY) {
                        System.arraycopy(VERIFICATION_INTERVALS, 0, VERIFICATION_SORT_BUFFER, 0, VERIFICATION_CAPACITY);
                        Arrays.sort(VERIFICATION_SORT_BUFFER);
                        int verificationIndex = (int) Math.ceil(VERIFICATION_CAPACITY * 0.95) - 1;
                        verificationP95Ms = VERIFICATION_SORT_BUFFER[verificationIndex] / 1_000_000.0;
                        verificationActive = false;
                    }
                }
            }
        }
        previousFrameNanos = nowNanos;
        if (lastEvaluationNanos == 0L || nowNanos - lastEvaluationNanos >= EVALUATION_INTERVAL_NANOS) {
            evaluate(nowNanos);
        }
    }

    private static void evaluate(long nowNanos) {
        lastEvaluationNanos = nowNanos;
        Runtime runtime = Runtime.getRuntime();
        if (lastHeapSampleNanos == 0L || nowNanos - lastHeapSampleNanos >= EVALUATION_INTERVAL_NANOS) {
            heapUsedBytes = runtime.totalMemory() - runtime.freeMemory();
            heapMaxBytes = runtime.maxMemory();
            lastHeapSampleNanos = nowNanos;
        }
        if (count < 30) {
            reason = "warming up: " + count + "/30 frame samples";
            return;
        }
        System.arraycopy(FRAME_INTERVALS, 0, SORT_BUFFER, 0, count);
        Arrays.sort(SORT_BUFFER, 0, count);
        int index = Math.min(count - 1, (int) Math.ceil(count * 0.95) - 1);
        p95FrameMs = SORT_BUFFER[index] / 1_000_000.0;
        double heapPercent = heapMaxBytes <= 0L ? -1.0 : heapUsedBytes * 100.0 / heapMaxBytes;
        VnaePolicy.Tier requested = VnaePolicy.classify(p95FrameMs, heapPercent);
        if (requested.ordinal() > tier.ordinal()) {
            tier = requested;
            healthyEvaluations = 0;
        } else if (requested.ordinal() < tier.ordinal()) {
            if (++healthyEvaluations >= 8) {
                tier = requested;
                healthyEvaluations = 0;
            }
        } else {
            healthyEvaluations = 0;
        }
        reason = VnaePolicy.reason(tier, p95FrameMs, heapPercent);
    }

    /** Starts a clean 60-frame post-change measurement window. */
    public static void startVerificationWindow() {
        verificationCursor = verificationCount = 0;
        verificationP95Ms = Double.NaN;
        verificationActive = true;
    }

    /** Returns the completed post-change p95, or NaN while collecting. */
    public static double verificationP95Ms() { return verificationP95Ms; }

    public static void cancelVerificationWindow() {
        verificationActive = false;
        verificationCursor = verificationCount = 0;
        verificationP95Ms = Double.NaN;
    }

    public static long optionalWorkBudgetNanos(long baselineNanos) {
        if (!enabled || count < 30) return Math.max(0L, baselineNanos / 2L);
        return VnaePolicy.budgetNanos(tier, baselineNanos);
    }

    public static List<String> statusLines() {
        if (!enabled) return List.of("VNAE: OFF | no frame sampling or adaptive work");
        String frame = Double.isNaN(p95FrameMs) ? "warming up"
            : String.format(Locale.ROOT, "frame p95 %.1f ms", p95FrameMs);
        String heap = heapMaxBytes <= 0L ? "heap unknown"
            : String.format(Locale.ROOT, "heap %.0f%%", heapUsedBytes * 100.0 / heapMaxBytes);
        return List.of(
            "VNAE: ON | tier " + tier.name(),
            frame + " | " + heap + " | samples " + count + "/" + CAPACITY,
            "Policy: " + reason,
            "AI model: not loaded; deterministic controller is active.",
            "Advisor: " + VnaeSettingsAdvisor.describe(VnaeSettingsAdvisor.recommend(p95FrameMs, heapMaxBytes <= 0L ? -1.0 : heapUsedBytes * 100.0 / heapMaxBytes)),
            "Recommendations only; Minecraft and third-party settings are not changed."
        );
    }
}
