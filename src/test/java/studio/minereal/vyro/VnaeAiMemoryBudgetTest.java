package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VnaeAiMemoryBudgetTest {
    @Test void refusesReservationsPastLimitAndReleasesExactly() {
        VnaeAiMemoryBudget budget = new VnaeAiMemoryBudget(100);
        assertTrue(budget.tryReserve(60));
        assertFalse(budget.tryReserve(41));
        assertEquals(40, budget.availableBytes());
        budget.release(60);
        assertEquals(100, budget.availableBytes());
    }

    @Test void rejectsInvalidReservationAndRelease() {
        VnaeAiMemoryBudget budget = new VnaeAiMemoryBudget(100);
        assertFalse(budget.tryReserve(0));
        assertThrows(IllegalArgumentException.class, () -> budget.release(1));
    }
}
