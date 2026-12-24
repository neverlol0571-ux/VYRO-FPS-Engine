package studio.minereal.vyro;

/**
 * Bounded, allocation-free selector for client-loaded chunk metadata candidates.
 * The caller owns queue mutation; this class only inspects at most the supplied limit.
 */
final class ChunkPrioritySelector {
    private ChunkPrioritySelector() {}

    static Selection select(Iterable<Long> candidates,
                            int playerChunkX, int playerChunkZ,
                            double directionX, double directionZ,
                            int maxCandidates, long deadlineNanos) {
        if (candidates == null || maxCandidates <= 0) {
            return new Selection(null, 0, false);
        }

        // Motion telemetry can briefly contain non-finite values during world transitions
        // or when another client component supplies an invalid velocity sample.
        // Fall back to distance-only ordering instead of allowing NaN scores to stall selection.
        double directionLength = Math.hypot(directionX, directionZ);
        double safeDirectionX = Double.isFinite(directionLength) && directionLength > 1.0e-9
            ? directionX / directionLength : 0.0;
        double safeDirectionZ = Double.isFinite(directionLength) && directionLength > 1.0e-9
            ? directionZ / directionLength : 0.0;

        Long bestKey = null;
        double bestScore = Double.MAX_VALUE;
        int scanned = 0;
        boolean deadlineReached = false;

        for (Long key : candidates) {
            if (System.nanoTime() >= deadlineNanos) {
                deadlineReached = true;
                break;
            }
            if (key == null) continue;
            scanned++;
            double dx = (double) unpackX(key) - playerChunkX;
            double dz = (double) unpackZ(key) - playerChunkZ;
            double distanceSquared = dx * dx + dz * dz;
            double forwardProjection = dx * safeDirectionX + dz * safeDirectionZ;
            double score = distanceSquared - Math.max(0.0, forwardProjection) * 1.5;
            if (!Double.isFinite(score)) score = distanceSquared;
            if (score < bestScore) {
                bestScore = score;
                bestKey = key;
            }
            if (scanned >= maxCandidates) break;
        }
        if (System.nanoTime() >= deadlineNanos) deadlineReached = true;
        return new Selection(bestKey, scanned, deadlineReached);
    }

    static long pack(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    private static int unpackX(long key) { return (int) (key >> 32); }
    private static int unpackZ(long key) { return (int) key; }

    record Selection(Long key, int scannedCandidates, boolean deadlineReached) {}
}
