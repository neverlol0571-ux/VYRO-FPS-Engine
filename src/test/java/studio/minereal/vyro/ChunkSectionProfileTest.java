package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChunkSectionProfileTest {
    @Test
    void summarizesSectionFlagsWithoutRetainingSourceArray() {
        byte[] flags = {1, 3, 5, 7, 0};
        ChunkSectionProfile profile = ChunkSectionProfile.fromFlags(flags, 123L);

        flags[0] = 0;

        assertEquals(5, profile.sectionCount());
        assertEquals(4, profile.nonEmptySections());
        assertEquals(2, profile.randomBlockTickSections());
        assertEquals(2, profile.randomFluidTickSections());
        assertEquals(123L, profile.capturedAtNanos());
    }

    @Test
    void emptySectionArrayProducesZeroCounts() {
        ChunkSectionProfile profile = ChunkSectionProfile.fromFlags(new byte[0], 456L);

        assertEquals(0, profile.sectionCount());
        assertEquals(0, profile.nonEmptySections());
        assertEquals(0, profile.randomBlockTickSections());
        assertEquals(0, profile.randomFluidTickSections());
    }

    @Test
    void rejectsNullSectionFlags() {
        assertThrows(IllegalArgumentException.class,
            () -> ChunkSectionProfile.fromFlags(null, 0L));
    }
}
