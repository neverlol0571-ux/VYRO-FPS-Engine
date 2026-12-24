package studio.minereal.vyro;

import java.util.Iterator;
import java.util.LinkedHashMap;

/** Bounded FIFO index with constant-time keyed removal for chunk lifecycle events. */
final class BoundedChunkWorkQueue implements Iterable<Long> {
    private final int capacity;
    private final LinkedHashMap<Long, Boolean> entries = new LinkedHashMap<>();
    BoundedChunkWorkQueue(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
        this.capacity = capacity;
    }
    boolean add(long key) {
        if (entries.containsKey(key) || entries.size() >= capacity) return false;
        entries.put(key, Boolean.TRUE);
        return true;
    }
    boolean contains(long key) { return entries.containsKey(key); }
    boolean remove(long key) { return entries.remove(key) != null; }
    Long removeOldest() {
        Iterator<Long> iterator = entries.keySet().iterator();
        if (!iterator.hasNext()) return null;
        Long oldest = iterator.next();
        iterator.remove();
        return oldest;
    }
    void clear() { entries.clear(); }
    int size() { return entries.size(); }
    boolean isEmpty() { return entries.isEmpty(); }
    @Override public Iterator<Long> iterator() { return entries.keySet().iterator(); }
}
