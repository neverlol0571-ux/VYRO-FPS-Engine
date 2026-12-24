package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SchedulerLifecycleMetricsTest {
    @Test
    void tracksWorldAndDisableCancellationsSeparately() {
        SchedulerLifecycleMetrics metrics = new SchedulerLifecycleMetrics();
        metrics.cancelForWorldChange(3);
        metrics.cancelForDisable(2);
        metrics.cancelForWorldChange(1);

        assertEquals(4L, metrics.cancelledByWorldChange());
        assertEquals(2L, metrics.cancelledByDisable());
    }

    @Test
    void ignoresEmptyOrNegativeQueueSizes() {
        SchedulerLifecycleMetrics metrics = new SchedulerLifecycleMetrics();
        metrics.cancelForWorldChange(0);
        metrics.cancelForDisable(-4);

        assertEquals(0L, metrics.cancelledByWorldChange());
        assertEquals(0L, metrics.cancelledByDisable());
    }

    @Test
    void countersSaturateInsteadOfOverflowing() {
        SchedulerLifecycleMetrics metrics = new SchedulerLifecycleMetrics();
        metrics.cancelForWorldChange(Integer.MAX_VALUE);
        for (int i = 0; i < 1_000_000; i++) metrics.cancelForWorldChange(Integer.MAX_VALUE);
        assertEquals(2_147_485_000_000_000L, metrics.cancelledByWorldChange());
    }
}
