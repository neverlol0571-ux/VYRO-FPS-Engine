package studio.minereal.vyro;

/** Hard accounting ceiling for VNAE model-owned resident memory. */
public final class VnaeAiMemoryBudget {
    public static final long DEFAULT_LIMIT_BYTES = 1L << 30;
    private final long limitBytes;
    private long reservedBytes;

    public VnaeAiMemoryBudget() { this(DEFAULT_LIMIT_BYTES); }

    public VnaeAiMemoryBudget(long limitBytes) {
        if (limitBytes <= 0L) throw new IllegalArgumentException("limitBytes must be positive");
        this.limitBytes = limitBytes;
    }

    public synchronized boolean tryReserve(long bytes) {
        if (bytes <= 0L || bytes > limitBytes - reservedBytes) return false;
        reservedBytes += bytes;
        return true;
    }

    public synchronized void release(long bytes) {
        if (bytes < 0L || bytes > reservedBytes) throw new IllegalArgumentException("release exceeds reserved memory");
        reservedBytes -= bytes;
    }

    public long limitBytes() { return limitBytes; }
    public synchronized long reservedBytes() { return reservedBytes; }
    public synchronized long availableBytes() { return limitBytes - reservedBytes; }
}
