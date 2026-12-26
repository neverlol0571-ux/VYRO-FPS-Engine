package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatisticsTimeTest {
    @Test
    void convertsNormalMonotonicIntervalToMilliseconds() {
        assertEquals(1_250L, StatisticsTime.cappedElapsedMillis(3_250_000_000L, 2_000_000_000L));
    }

    @Test
    void capsLongPauseToAvoidCountingSuspendedTime() {
        assertEquals(5_000L, StatisticsTime.cappedElapsedMillis(20_000_000_000L, 1_000_000_000L));
    }

    @Test
    void measuresWholeSessionWithoutApplyingTickCap() {
        assertEquals(120_000L, StatisticsTime.elapsedMillis(123_000_000_000L, 3_000_000_000L));
    }

    @Test
    void ignoresNonPositiveElapsedIntervals() {
        assertEquals(0L, StatisticsTime.elapsedMillis(1_000L, 2_000L));
        assertEquals(0L, StatisticsTime.cappedElapsedMillis(1_000L, 2_000L));
        assertEquals(0L, StatisticsTime.cappedElapsedMillis(2_000L, 2_000L));
    }
}
