package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdaptiveBudgetGovernorTest {
    private static final long BASE = 1_000_000L;
    private static final long NOW = 20_000_000_000L;

    private static long call(AdaptiveBudgetGovernor governor, long sample, long frameMs) {
        return governor.budgetNanos(NOW, sample, frameMs * 1_000_000L,
            NOW - 10_000_000L, 50L, 100L, BASE);
    }

    @Test
    void requiresTwoDistinctBadSamplesBeforeReducingBudget() {
        AdaptiveBudgetGovernor governor = new AdaptiveBudgetGovernor();
        assertEquals(BASE, call(governor, NOW - 30_000_000L, 40));
        assertEquals(BASE / 2L, call(governor, NOW - 20_000_000L, 40));
    }

    @Test
    void repeatedReadsOfOneSampleDoNotAdvanceHysteresis() {
        AdaptiveBudgetGovernor governor = new AdaptiveBudgetGovernor();
        long sample = NOW - 30_000_000L;
        assertEquals(BASE, call(governor, sample, 40));
        assertEquals(BASE, call(governor, sample, 40));
        assertEquals(BASE / 2L, call(governor, sample + 1L, 40));
    }

    @Test
    void recoveryRequiresSixDistinctHealthySamplesAndMovesOneLevelAtATime() {
        AdaptiveBudgetGovernor governor = new AdaptiveBudgetGovernor();
        call(governor, NOW - 100_000_000L, 40);
        call(governor, NOW - 90_000_000L, 40);
        assertEquals(BASE / 2L, call(governor, NOW - 80_000_000L, 16));
        for (int i = 1; i < 6; i++) {
            call(governor, NOW - 80_000_000L + i, 16);
        }
        assertEquals(BASE, call(governor, NOW - 70_000_000L, 16));
    }

    @Test
    void criticalHeapPressureOverridesFrameHysteresisImmediately() {
        AdaptiveBudgetGovernor governor = new AdaptiveBudgetGovernor();
        long result = governor.budgetNanos(NOW, NOW - 10_000_000L, 16_000_000L,
            NOW - 10_000_000L, 95L, 100L, BASE);
        assertEquals(0L, result);
    }

    @Test
    void elevatedHeapPressureImmediatelyCapsBudgetAtHalfBaseline() {
        AdaptiveBudgetGovernor governor = new AdaptiveBudgetGovernor();
        long result = governor.budgetNanos(NOW, NOW - 10_000_000L, 16_000_000L,
            NOW - 10_000_000L, 85L, 100L, BASE);
        assertEquals(BASE / 2L, result);
    }

    @Test
    void resetClearsAccumulatedPressureBeforeANewWorldSession() {
        AdaptiveBudgetGovernor governor = new AdaptiveBudgetGovernor();
        call(governor, NOW - 30_000_000L, 40);
        assertEquals(BASE / 2L, call(governor, NOW - 20_000_000L, 40));
        governor.reset();
        assertEquals(BASE, call(governor, NOW - 10_000_000L, 16));
    }

    @Test
    void staleFrameSamplesUseConservativeFallback() {
        AdaptiveBudgetGovernor governor = new AdaptiveBudgetGovernor();
        long result = governor.budgetNanos(NOW, NOW - 3_000_000_000L, 16_000_000L,
            NOW - 10_000_000L, 50L, 100L, BASE);
        assertEquals(BASE / 2L, result);
    }
}
