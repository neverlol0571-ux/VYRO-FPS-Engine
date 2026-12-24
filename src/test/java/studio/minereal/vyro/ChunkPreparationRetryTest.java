package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChunkPreparationRetryTest {
    @Test
    void keepsPartialCaptureWhenDeferredQueueAcceptsKey() {
        var deferred = new BoundedChunkWorkQueue(1);
        var captures = new BoundedMemoryCache<Long, ChunkSectionProfileCapture>(2, 64L, ignored -> 32L);
        var capture = new ChunkSectionProfileCapture(4);
        assertTrue(captures.put(7L, capture));

        assertTrue(ChunkPreparationCoordinator.deferCaptureForRetry(deferred, captures, 7L));
        assertTrue(deferred.contains(7L));
        assertSame(capture, captures.get(7L));
    }

    @Test
    void discardsPartialCaptureWhenDeferredQueueIsFullSoRefreshCanRetry() {
        var deferred = new BoundedChunkWorkQueue(1);
        deferred.add(99L);
        var captures = new BoundedMemoryCache<Long, ChunkSectionProfileCapture>(2, 64L, ignored -> 32L);
        assertTrue(captures.put(7L, new ChunkSectionProfileCapture(4)));

        assertFalse(ChunkPreparationCoordinator.deferCaptureForRetry(deferred, captures, 7L));
        assertFalse(deferred.contains(7L));
        assertFalse(captures.containsKey(7L));
        assertTrue(deferred.contains(99L));
    }
}
