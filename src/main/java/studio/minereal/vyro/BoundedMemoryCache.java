package studio.minereal.vyro;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToLongFunction;

/**
 * Small access-ordered cache with strict entry-count and estimated-byte limits.
 * Intended only for VYRO-owned derived data, never authoritative world state or GPU resources.
 */
public final class BoundedMemoryCache<K, V> {
    private final int maxEntries;
    private final long maxWeight;
    private final ToLongFunction<V> weigh;
    private final LinkedHashMap<K, Entry<V>> entries = new LinkedHashMap<>(16, 0.75f, true);
    private long currentWeight;
    private long evictions;

    public BoundedMemoryCache(int maxEntries, long maxWeight, ToLongFunction<V> weigh) {
        if (maxEntries < 1 || maxWeight < 1L || weigh == null) {
            throw new IllegalArgumentException("Cache limits and weigher must be valid");
        }
        this.maxEntries = maxEntries;
        this.maxWeight = maxWeight;
        this.weigh = weigh;
    }

    public synchronized V get(K key) {
        Entry<V> entry = entries.get(key);
        return entry == null ? null : entry.value;
    }

    /** Returns false if the value cannot fit even in an empty cache. */
    public synchronized boolean put(K key, V value) {
        if (key == null || value == null) return false;
        long weight = Math.max(0L, weigh.applyAsLong(value));
        if (weight > maxWeight) return false;

        Entry<V> previous = entries.remove(key);
        if (previous != null) currentWeight -= previous.weight;

        // Make room before adding so currentWeight + weight can never overflow.
        while (entries.size() >= maxEntries || currentWeight > maxWeight - weight) {
            evictOldest();
        }
        entries.put(key, new Entry<>(value, weight));
        currentWeight += weight;
        return true;
    }

    public synchronized boolean containsKey(K key) {
        return entries.containsKey(key);
    }

    public synchronized void invalidate(K key) {
        Entry<V> removed = entries.remove(key);
        if (removed != null) currentWeight -= removed.weight;
    }

    public synchronized void clear() {
        entries.clear();
        currentWeight = 0L;
    }

    public synchronized int size() {
        return entries.size();
    }

    public synchronized long estimatedWeight() {
        return currentWeight;
    }

    public synchronized long evictionCount() {
        return evictions;
    }

    private void evictOldest() {
        Map.Entry<K, Entry<V>> eldest = entries.entrySet().iterator().next();
        currentWeight -= eldest.getValue().weight;
        entries.remove(eldest.getKey());
        evictions++;
    }

    private record Entry<V>(V value, long weight) {}
}
