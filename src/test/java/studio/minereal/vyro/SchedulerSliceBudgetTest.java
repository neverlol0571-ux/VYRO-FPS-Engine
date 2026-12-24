package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SchedulerSliceBudgetTest {
    @Test
    void capsTaskSliceBelowSharedTickDeadline() {
        assertEquals(1_350L, SchedulerSliceBudget.deadline(1_000L, 2_000L, 350L));
    }

    @Test
    void neverExtendsSharedTickDeadline() {
        assertEquals(1_100L, SchedulerSliceBudget.deadline(1_000L, 1_100L, 350L));
    }

    @Test
    void handlesDeadlineAdditionOverflow() {
        assertEquals(Long.MAX_VALUE,
            SchedulerSliceBudget.deadline(Long.MAX_VALUE - 10L, Long.MAX_VALUE, 350L));
    }

    @Test
    void nonPositiveSliceBudgetAllowsNoWork() {
        assertEquals(1_000L, SchedulerSliceBudget.deadline(1_000L, 2_000L, 0L));
    }
}
