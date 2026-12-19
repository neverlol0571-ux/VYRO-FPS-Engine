package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdaptiveWorkBudgetTest {
    private static final long NOW = 10_000_000_000L;
    private static final long BASE = 1_000_000L;

    private AdaptiveWorkBudget.Decision decide(long frameMs, long heapPercent) {
        return AdaptiveWorkBudget.decide(NOW, NOW - 100_000_000L,
            frameMs * 1_000_000L, NOW - 100_000_000L,
            heapPercent, 100L, BASE);
    }

    @Test
    void steadyFramesKeepBaselineBudget() {
        assertEquals(BASE, decide(16, 50).budgetNanos());
    }

    @Test
    void frameIntervalsReduceBudgetAtEachThreshold() {
        assertEquals(BASE / 2L, decide(25, 50).budgetNanos());
        assertEquals(BASE / 4L, decide(34, 50).budgetNanos());
        assertEquals(0L, decide(50, 50).budgetNanos());
    }

    @Test
    void highHeapPressureCanPauseOptionalWork() {
        assertEquals(BASE / 2L, decide(16, 80).budgetNanos());
        assertEquals(0L, decide(16, 90).budgetNanos());
    }

    @Test
    void strictestOfFrameAndHeapBudgetsWins() {
        assertEquals(BASE / 4L, decide(34, 80).budgetNanos());
        assertEquals(0L, decide(50, 95).budgetNanos());
    }

    @Test
    void staleFrameUsesConservativeFallback() {
        var result = AdaptiveWorkBudget.decide(NOW, NOW - 3_000_000_000L,
            10_000_000L, NOW - 100_000_000L, 80L, 100L, BASE);
        assertEquals(BASE / 2L, result.budgetNanos());
        assertEquals("no fresh HUD sample; reduced: heap >= 80%", result.reason());
    }

    @Test
    void staleHeapSampleIsIgnored() {
        var result = AdaptiveWorkBudget.decide(NOW, NOW - 100_000_000L,
            10_000_000L, NOW - 6_000_000_000L, 99L, 100L, BASE);
        assertEquals(BASE, result.budgetNanos());
    }

    @Test
    void futureTimestampsAreNotTreatedAsFresh() {
        var result = AdaptiveWorkBudget.decide(NOW, NOW + 1L,
            10_000_000L, NOW + 1L, 99L, 100L, BASE);
        assertEquals(BASE / 2L, result.budgetNanos());
    }
}
