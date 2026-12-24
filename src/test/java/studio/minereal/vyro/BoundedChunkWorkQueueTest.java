package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BoundedChunkWorkQueueTest {
    @Test void preservesFifoAndRejectsDuplicates() {
        var q = new BoundedChunkWorkQueue(3);
        assertTrue(q.add(10)); assertTrue(q.add(20)); assertFalse(q.add(10));
        assertEquals(10L, q.removeOldest()); assertEquals(20L, q.removeOldest());
    }
    @Test void keyedRemovalPreservesRemainingOrder() {
        var q = new BoundedChunkWorkQueue(4);
        q.add(1); q.add(2); q.add(3);
        assertTrue(q.remove(2)); assertFalse(q.remove(2));
        assertEquals(1L, q.removeOldest()); assertEquals(3L, q.removeOldest());
    }
    @Test void enforcesCapacityAndAllowsReuse() {
        var q = new BoundedChunkWorkQueue(2);
        assertTrue(q.add(1)); assertTrue(q.add(2)); assertFalse(q.add(3));
        assertEquals(1L, q.removeOldest()); assertTrue(q.add(3));
        assertEquals(2, q.size());
    }
    @Test void rejectsNonPositiveCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new BoundedChunkWorkQueue(0));
    }
}
