package studio.minereal.vyro;

import net.minecraft.world.chunk.ChunkSection;

/**
 * Resumable scalar-only cursor for chunk section metadata capture.
 * It deliberately retains no Chunk or ChunkSection references between slices.
 */
final class ChunkSectionProfileCapture {
    private final int sectionCount;
    private int nextSection;
    private int nonEmptySections;
    private int randomBlockTickSections;
    private int randomFluidTickSections;

    ChunkSectionProfileCapture(int sectionCount) {
        if (sectionCount < 0) throw new IllegalArgumentException("sectionCount cannot be negative");
        this.sectionCount = sectionCount;
    }

    /**
     * Processes at least one section per invocation, then respects the shared deadline.
     * This guarantees forward progress even when the remaining budget is already exhausted.
     */
    boolean advance(ChunkSection[] sections, long deadlineNanos) {
        if (sections == null) throw new IllegalArgumentException("sections cannot be null");
        if (sections.length != sectionCount) {
            throw new IllegalArgumentException("section array length changed during capture");
        }

        int processedThisSlice = 0;
        while (nextSection < sectionCount) {
            if (processedThisSlice > 0 && System.nanoTime() >= deadlineNanos) return false;
            ChunkSection section = sections[nextSection++];
            processedThisSlice++;
            if (section == null) continue;
            if (!section.isEmpty()) nonEmptySections++;
            if (section.hasRandomBlockTicks()) randomBlockTickSections++;
            if (section.hasRandomFluidTicks()) randomFluidTickSections++;
        }
        return true;
    }

    ChunkSectionProfile toProfile(long capturedAtNanos) {
        if (nextSection != sectionCount) {
            throw new IllegalStateException("Cannot finalize an incomplete section profile");
        }
        return new ChunkSectionProfile(sectionCount, nonEmptySections,
            randomBlockTickSections, randomFluidTickSections, capturedAtNanos);
    }

    boolean matchesSectionCount(int candidateSectionCount) {
        return sectionCount == candidateSectionCount;
    }

    int nextSectionIndex() {
        return nextSection;
    }
}
