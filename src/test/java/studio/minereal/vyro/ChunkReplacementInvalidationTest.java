package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChunkReplacementInvalidationTest {
    @Test
    void replacementClearsProfilesCursorsPrioritiesAndEveryQueuedWorkItem() {
        long key = ChunkPrioritySelector.pack(-17, 29);
        var priorities = new BoundedMemoryCache<Long, String>(2, 64L, String::length);
        var profiles = new BoundedMemoryCache<Long, ChunkSectionProfile>(2, 64L, ignored -> 32L);
        var captures = new BoundedMemoryCache<Long, ChunkSectionProfileCapture>(2, 64L, ignored -> 32L);
        var pending = new BoundedChunkWorkQueue(4);
        var deferred = new BoundedChunkWorkQueue(4);
        var refresh = new BoundedChunkWorkQueue(4);

        assertTrue(priorities.put(key, "old"));
        assertTrue(profiles.put(key, new ChunkSectionProfile(4, 2, 1, 1, 10L)));
        assertTrue(captures.put(key, new ChunkSectionProfileCapture(4)));
        assertTrue(pending.add(key));
        assertTrue(deferred.add(key));
        assertTrue(refresh.add(key));

        ChunkPreparationCoordinator.invalidateChunkWorkState(
            key, priorities, profiles, captures, pending, deferred, refresh);

        assertFalse(priorities.containsKey(key));
        assertFalse(profiles.containsKey(key));
        assertFalse(captures.containsKey(key));
        assertFalse(pending.contains(key));
        assertFalse(deferred.contains(key));
        assertFalse(refresh.contains(key));
        assertEquals(0L, priorities.estimatedWeight());
        assertEquals(0L, profiles.estimatedWeight());
        assertEquals(0L, captures.estimatedWeight());
    }

    @Test
    void replacementInvalidationLeavesOtherChunkCoordinatesUntouched() {
        long replaced = ChunkPrioritySelector.pack(-17, 29);
        long retained = ChunkPrioritySelector.pack(-16, 29);
        var priorities = new BoundedMemoryCache<Long, String>(2, 64L, String::length);
        var profiles = new BoundedMemoryCache<Long, ChunkSectionProfile>(2, 64L, ignored -> 32L);
        var captures = new BoundedMemoryCache<Long, ChunkSectionProfileCapture>(2, 64L, ignored -> 32L);
        var pending = new BoundedChunkWorkQueue(4);
        var deferred = new BoundedChunkWorkQueue(4);
        var refresh = new BoundedChunkWorkQueue(4);

        assertTrue(priorities.put(replaced, "old"));
        assertTrue(priorities.put(retained, "keep"));
        assertTrue(profiles.put(retained, new ChunkSectionProfile(4, 2, 1, 1, 10L)));
        assertTrue(captures.put(retained, new ChunkSectionProfileCapture(4)));
        assertTrue(pending.add(retained));
        assertTrue(deferred.add(retained));
        assertTrue(refresh.add(retained));

        ChunkPreparationCoordinator.invalidateChunkWorkState(
            replaced, priorities, profiles, captures, pending, deferred, refresh);

        assertFalse(priorities.containsKey(replaced));
        assertTrue(priorities.containsKey(retained));
        assertTrue(profiles.containsKey(retained));
        assertTrue(captures.containsKey(retained));
        assertTrue(pending.contains(retained));
        assertTrue(deferred.contains(retained));
        assertTrue(refresh.contains(retained));
    }
}
