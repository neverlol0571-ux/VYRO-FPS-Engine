package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VnaeBoundedCacheTest {
    private static VnaeBoundedCache<String, String> cache(long budget) {
        return new VnaeBoundedCache<>(budget, (key, value) -> value.length());
    }

    @Test void evictsLeastRecentlyUsedUntilWithinByteBudget() {
        var cache = cache(5);
        assertTrue(cache.put("a", "aa"));
        assertTrue(cache.put("b", "bb"));
        assertEquals("aa", cache.get("a")); // b is now least recently used
        assertTrue(cache.put("c", "cc"));
        assertEquals("aa", cache.get("a"));
        assertNull(cache.get("b"));
        assertEquals(4, cache.usedBytes());
        assertEquals(1, cache.evictionCount());
    }

    @Test void rejectsAnEntryLargerThanTheWholeBudget() {
        var cache = cache(2);
        assertFalse(cache.put("large", "oversized"));
        assertEquals(0, cache.size());
        assertEquals(0, cache.usedBytes());
    }

    @Test void replacementAdjustsAccounting() {
        var cache = cache(10);
        cache.put("x", "1234");
        cache.put("x", "12");
        assertEquals(2, cache.usedBytes());
        assertEquals(1, cache.size());
    }

    @Test void removeAndClearReleaseOnlyOwnedEntries() {
        var cache = cache(10);
        cache.put("a", "123");
        cache.put("b", "4567");
        assertTrue(cache.remove("a"));
        assertEquals(4, cache.usedBytes());
        cache.clear();
        assertEquals(0, cache.usedBytes());
        assertEquals(0, cache.size());
    }

    @Test void zeroBudgetAcceptsOnlyZeroWeightMetadata() {
        var cache = cache(0);
        assertTrue(cache.put("empty", ""));
        assertFalse(cache.put("nonempty", "x"));
        assertEquals(0, cache.usedBytes());
    }
}
