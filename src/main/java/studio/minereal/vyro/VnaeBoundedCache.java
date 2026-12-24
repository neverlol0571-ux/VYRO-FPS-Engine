package studio.minereal.vyro;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Byte-budgeted LRU cache for VYRO-owned immutable metadata only.
 * Never use it for Minecraft worlds, chunks, entities, textures, or renderer objects.
 */
public final class VnaeBoundedCache<K, V> {
    @FunctionalInterface
    public interface Weigher<K, V> {
        long weightOf(K key, V value);
    }

    private final long maximumBytes;
    private final Weigher<K, V> weigher;
    private final LinkedHashMap<K, Entry<V>> entries = new LinkedHashMap<>(16, 0.75f, true);
    private long usedBytes;
    private long evictions;

    public VnaeBoundedCache(long maximumBytes, Weigher<K, V> weigher) {
        if (maximumBytes < 0L) throw new IllegalArgumentException("maximumBytes must be non-negative");
        this.maximumBytes = maximumBytes;
        this.weigher = Objects.requireNonNull(weigher, "weigher");
    }

    /** Returns false if the item is invalid or larger than the entire cache budget. */
    public synchronized boolean put(K key, V value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        long weight = weigher.weightOf(key, value);
        if (weight < 0L || weight > maximumBytes) return false;

        Entry<V> previous = entries.remove(key);
        if (previous != null) usedBytes -= previous.weight;
        entries.put(key, new Entry<>(value, weight));
        usedBytes += weight;
        evictToBudget();
        return entries.containsKey(key);
    }

    public synchronized V get(K key) {
        Entry<V> entry = entries.get(key);
        return entry == null ? null : entry.value;
    }

    public synchronized boolean remove(K key) {
        Entry<V> removed = entries.remove(key);
        if (removed == null) return false;
        usedBytes -= removed.weight;
        return true;
    }

    public synchronized void clear() {
        entries.clear();
        usedBytes = 0L;
    }

    public synchronized long usedBytes() { return usedBytes; }
    public long maximumBytes() { return maximumBytes; }
    public synchronized int size() { return entries.size(); }
    public synchronized long evictionCount() { return evictions; }

    private void evictToBudget() {
        var iterator = entries.entrySet().iterator();
        while (usedBytes > maximumBytes && iterator.hasNext()) {
            Map.Entry<K, Entry<V>> eldest = iterator.next();
            usedBytes -= eldest.getValue().weight;
            iterator.remove();
            evictions++;
        }
    }

    private record Entry<V>(V value, long weight) {}
}
