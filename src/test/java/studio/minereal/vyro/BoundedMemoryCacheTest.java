package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BoundedMemoryCacheTest {
    @Test
    void evictsLeastRecentlyUsedEntryWhenEntryLimitIsReached() {
        var cache = new BoundedMemoryCache<Integer, String>(2, 100L, value -> 1L);
        cache.put(1, "one");
        cache.put(2, "two");
        assertEquals("one", cache.get(1));
        cache.put(3, "three");
        assertTrue(cache.containsKey(1));
        assertFalse(cache.containsKey(2));
        assertTrue(cache.containsKey(3));
        assertEquals(1L, cache.evictionCount());
    }

    @Test
    void enforcesEstimatedWeightLimit() {
        var cache = new BoundedMemoryCache<Integer, String>(10, 5L, String::length);
        cache.put(1, "abc");
        cache.put(2, "def");
        assertFalse(cache.containsKey(1));
        assertTrue(cache.containsKey(2));
        assertEquals(3L, cache.estimatedWeight());
    }

    @Test
    void rejectsValueLargerThanEntireCache() {
        var cache = new BoundedMemoryCache<Integer, String>(2, 3L, String::length);
        assertFalse(cache.put(1, "oversized"));
        assertEquals(0, cache.size());
    }

    @Test
    void preventsWeightOverflowBeforeInsertingLargeEntries() {
        long entryWeight = Long.MAX_VALUE / 2L + 1L;
        var cache = new BoundedMemoryCache<Integer, String>(
            4, Long.MAX_VALUE, ignored -> entryWeight);

        assertTrue(cache.put(1, "first"));
        assertTrue(cache.put(2, "second"));

        assertFalse(cache.containsKey(1));
        assertTrue(cache.containsKey(2));
        assertEquals(entryWeight, cache.estimatedWeight());
        assertEquals(1L, cache.evictionCount());
    }

    @Test
    void membershipCheckDoesNotRefreshLruPosition() {
        var cache = new BoundedMemoryCache<Integer, String>(2, 10L, value -> 1L);
        cache.put(1, "one");
        cache.put(2, "two");
        assertTrue(cache.containsKey(1));
        cache.put(3, "three");
        assertFalse(cache.containsKey(1));
        assertTrue(cache.containsKey(2));
    }

    @Test
    void invalidationAndClearResetWeight() {
        var cache = new BoundedMemoryCache<Integer, String>(4, 10L, String::length);
        cache.put(1, "abc");
        cache.invalidate(1);
        assertEquals(0L, cache.estimatedWeight());
        cache.put(2, "xy");
        cache.clear();
        assertEquals(0, cache.size());
        assertEquals(0L, cache.estimatedWeight());
    }
}
