package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChunkPrioritySelectorTest {
    @Test
    void selectsNearestCandidate() {
        long far = ChunkPrioritySelector.pack(8, 8);
        long near = ChunkPrioritySelector.pack(2, 1);
        var result = ChunkPrioritySelector.select(List.of(far, near), 0, 0,
            0.0, 0.0, 64, Long.MAX_VALUE);
        assertEquals(near, result.key());
        assertEquals(2, result.scannedCandidates());
        assertFalse(result.deadlineReached());
    }

    @Test
    void forwardMotionBreaksComparableDistanceInFavorOfAheadChunk() {
        long ahead = ChunkPrioritySelector.pack(3, 0);
        long behind = ChunkPrioritySelector.pack(-3, 0);
        var result = ChunkPrioritySelector.select(List.of(behind, ahead), 0, 0,
            1.0, 0.0, 64, Long.MAX_VALUE);
        assertEquals(ahead, result.key());
    }

    @Test
    void neverScansMoreThanConfiguredCandidateLimit() {
        List<Long> keys = java.util.stream.IntStream.range(1, 200)
            .mapToObj(x -> ChunkPrioritySelector.pack(x, 0)).toList();
        var result = ChunkPrioritySelector.select(keys, 0, 0,
            0.0, 0.0, 17, Long.MAX_VALUE);
        assertEquals(17, result.scannedCandidates());
        assertEquals(keys.get(0), result.key());
    }

    @Test
    void stopsWhenDeadlineHasAlreadyExpired() {
        var result = ChunkPrioritySelector.select(
            List.of(ChunkPrioritySelector.pack(1, 1)), 0, 0,
            0.0, 0.0, 64, Long.MIN_VALUE);
        assertNull(result.key());
        assertEquals(0, result.scannedCandidates());
        assertTrue(result.deadlineReached());
    }

    @Test
    void emptyOrInvalidRequestsReturnNoCandidate() {
        assertNull(ChunkPrioritySelector.select(List.of(), 0, 0,
            0.0, 0.0, 64, Long.MAX_VALUE).key());
        assertEquals(0, ChunkPrioritySelector.select(
            List.of(ChunkPrioritySelector.pack(1, 1)), 0, 0,
            0.0, 0.0, 0, Long.MAX_VALUE).scannedCandidates());
    }
}
