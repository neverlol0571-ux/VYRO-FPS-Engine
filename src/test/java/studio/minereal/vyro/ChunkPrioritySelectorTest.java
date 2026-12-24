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
    void normalizesDirectionSoMagnitudeDoesNotChangePriority() {
        long ahead = ChunkPrioritySelector.pack(3, 0);
        long diagonal = ChunkPrioritySelector.pack(0, 3);
        var unit = ChunkPrioritySelector.select(List.of(diagonal, ahead), 0, 0,
            1.0, 0.0, 64, Long.MAX_VALUE);
        var scaled = ChunkPrioritySelector.select(List.of(diagonal, ahead), 0, 0,
            1000.0, 0.0, 64, Long.MAX_VALUE);

        assertEquals(ahead, unit.key());
        assertEquals(unit.key(), scaled.key());
    }

    @Test
    void normalizesVeryLargeFiniteDirectionWithoutOverflow() {
        long ahead = ChunkPrioritySelector.pack(3, 0);
        long behind = ChunkPrioritySelector.pack(-3, 0);
        var result = ChunkPrioritySelector.select(List.of(behind, ahead), 0, 0,
            Double.MAX_VALUE, Double.MAX_VALUE, 64, Long.MAX_VALUE);

        assertEquals(ahead, result.key());
    }

    @Test
    void zeroDirectionFallsBackToDistanceOnlyOrdering() {
        long near = ChunkPrioritySelector.pack(1, 0);
        long far = ChunkPrioritySelector.pack(0, 4);
        var result = ChunkPrioritySelector.select(List.of(far, near), 0, 0,
            0.0, 0.0, 64, Long.MAX_VALUE);

        assertEquals(near, result.key());
    }

    @Test
    void nonFiniteMotionFallsBackToDistanceOnlyOrdering() {
        long near = ChunkPrioritySelector.pack(2, 0);
        long far = ChunkPrioritySelector.pack(7, 0);

        var nanResult = ChunkPrioritySelector.select(List.of(far, near), 0, 0,
            Double.NaN, Double.POSITIVE_INFINITY, 64, Long.MAX_VALUE);
        assertEquals(near, nanResult.key());

        var infiniteResult = ChunkPrioritySelector.select(List.of(far, near), 0, 0,
            Double.NEGATIVE_INFINITY, Double.NaN, 64, Long.MAX_VALUE);
        assertEquals(near, infiniteResult.key());
    }

    @Test
    void nonFiniteDirectionDoesNotPreventQueueProgress() {
        long first = ChunkPrioritySelector.pack(1, 0);
        long second = ChunkPrioritySelector.pack(2, 0);

        var result = ChunkPrioritySelector.select(List.of(first, second), 0, 0,
            Double.NaN, Double.NaN, 1, Long.MAX_VALUE);

        assertEquals(first, result.key());
        assertEquals(1, result.scannedCandidates());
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
