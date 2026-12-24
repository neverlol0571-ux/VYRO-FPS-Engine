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
    private static final byte NON_EMPTY = 1;
    private static final byte RANDOM_BLOCK_TICKS = 1 << 1;
    private static final byte RANDOM_FLUID_TICKS = 1 << 2;

    public static ChunkSectionProfile capture(Chunk chunk, long nowNanos) {
        ChunkSection[] sections = chunk.getSectionArray();
        byte[] flags = new byte[sections.length];

        for (int i = 0; i < sections.length; i++) {
            ChunkSection section = sections[i];
            if (section == null) continue;

            byte value = 0;
            if (!section.isEmpty()) value |= NON_EMPTY;
            if (section.hasRandomBlockTicks()) value |= RANDOM_BLOCK_TICKS;
            if (section.hasRandomFluidTicks()) value |= RANDOM_FLUID_TICKS;
            flags[i] = value;
        }

        return fromFlags(flags, nowNanos);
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
