package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class VnaePolicyTest {
    @Test void classifiesFramePressure() {
        assertEquals(VnaePolicy.Tier.PERFORMANCE, VnaePolicy.classify(20.0, 60.0));
        assertEquals(VnaePolicy.Tier.BALANCED, VnaePolicy.classify(25.0, 60.0));
        assertEquals(VnaePolicy.Tier.CONSERVATIVE, VnaePolicy.classify(34.0, 60.0));
        assertEquals(VnaePolicy.Tier.CRITICAL, VnaePolicy.classify(50.0, 60.0));
    }
    @Test void heapPressureOverridesGoodFrameTimes() {
        assertEquals(VnaePolicy.Tier.CONSERVATIVE, VnaePolicy.classify(18.0, 80.0));
        assertEquals(VnaePolicy.Tier.CRITICAL, VnaePolicy.classify(18.0, 90.0));
    }
    @Test void budgetsAreBounded() {
        assertEquals(1_000_000L, VnaePolicy.budgetNanos(VnaePolicy.Tier.PERFORMANCE, 1_000_000L));
        assertEquals(500_000L, VnaePolicy.budgetNanos(VnaePolicy.Tier.BALANCED, 1_000_000L));
        assertEquals(250_000L, VnaePolicy.budgetNanos(VnaePolicy.Tier.CONSERVATIVE, 1_000_000L));
        assertEquals(0L, VnaePolicy.budgetNanos(VnaePolicy.Tier.CRITICAL, 1_000_000L));
    }
}
