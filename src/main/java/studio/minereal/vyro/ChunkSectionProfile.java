package studio.minereal.vyro;

import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;

/**
 * Immutable, compact point-in-time summary of a loaded chunk's section metadata.
 * Captured on the client thread; it never retains Minecraft objects.
 */
public record ChunkSectionProfile(
    int sectionCount,
    int nonEmptySections,
    int randomBlockTickSections,
    int randomFluidTickSections,
    long capturedAtNanos
) {
    public ChunkSectionProfile {
        if (sectionCount < 0
            || nonEmptySections < 0 || nonEmptySections > sectionCount
            || randomBlockTickSections < 0 || randomBlockTickSections > sectionCount
            || randomFluidTickSections < 0 || randomFluidTickSections > sectionCount) {
            throw new IllegalArgumentException("Section profile counts must be within sectionCount");
        }
    }

    private static final byte NON_EMPTY = 1;
    private static final byte RANDOM_BLOCK_TICKS = 1 << 1;
    private static final byte RANDOM_FLUID_TICKS = 1 << 2;

    public static ChunkSectionProfile capture(Chunk chunk, long nowNanos) {
        ChunkSectionProfile profile = captureWithinDeadline(chunk, nowNanos, Long.MAX_VALUE);
        if (profile == null) throw new IllegalStateException("Unbounded section capture unexpectedly expired");
        return profile;
    }

    /**
     * Captures a compact summary without allocating a temporary flags array.
     * Returns null when the caller's cooperative time budget expires.
     */
    static ChunkSectionProfile captureWithinDeadline(Chunk chunk, long nowNanos, long deadlineNanos) {
        ChunkSection[] sections = chunk.getSectionArray();
        int nonEmpty = 0;
        int randomBlockTicks = 0;
        int randomFluidTicks = 0;

        for (ChunkSection section : sections) {
            if (System.nanoTime() >= deadlineNanos) return null;
            if (section == null) continue;
            if (!section.isEmpty()) nonEmpty++;
            if (section.hasRandomBlockTicks()) randomBlockTicks++;
            if (section.hasRandomFluidTicks()) randomFluidTicks++;
        }

        return new ChunkSectionProfile(sections.length, nonEmpty, randomBlockTicks,
            randomFluidTicks, nowNanos);
    }

    static ChunkSectionProfile fromFlags(byte[] flags, long nowNanos) {
        if (flags == null) throw new IllegalArgumentException("Section flags cannot be null");

        int nonEmpty = 0;
        int randomBlockTicks = 0;
        int randomFluidTicks = 0;
        for (byte flag : flags) {
            if ((flag & NON_EMPTY) != 0) nonEmpty++;
            if ((flag & RANDOM_BLOCK_TICKS) != 0) randomBlockTicks++;
            if ((flag & RANDOM_FLUID_TICKS) != 0) randomFluidTicks++;
        }
        return new ChunkSectionProfile(flags.length, nonEmpty, randomBlockTicks, randomFluidTicks, nowNanos);
    }
}
