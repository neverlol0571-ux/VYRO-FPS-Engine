package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChunkSectionProfileValidationTest {
    @Test
    void acceptsEmptyAndBoundaryProfiles() {
        assertEquals(0, new ChunkSectionProfile(0, 0, 0, 0, 1L).sectionCount());
        assertEquals(4, new ChunkSectionProfile(4, 4, 4, 4, 2L).nonEmptySections());
    }

    @Test
    void rejectsNegativeSectionCounts() {
        assertThrows(IllegalArgumentException.class,
            () -> new ChunkSectionProfile(4, -1, 0, 0, 1L));
        assertThrows(IllegalArgumentException.class,
            () -> new ChunkSectionProfile(4, 0, -1, 0, 1L));
        assertThrows(IllegalArgumentException.class,
            () -> new ChunkSectionProfile(4, 0, 0, -1, 1L));
    }

    @Test
    void rejectsCountsLargerThanSectionArray() {
        assertThrows(IllegalArgumentException.class,
            () -> new ChunkSectionProfile(4, 5, 0, 0, 1L));
        assertThrows(IllegalArgumentException.class,
            () -> new ChunkSectionProfile(4, 0, 5, 0, 1L));
        assertThrows(IllegalArgumentException.class,
            () -> new ChunkSectionProfile(4, 0, 0, 5, 1L));
    }

    @Test
    void flagsFactoryProducesValidatedCounts() {
        ChunkSectionProfile profile = ChunkSectionProfile.fromFlags(
            new byte[] {1, 2, 4, 7}, 123L);

        assertEquals(4, profile.sectionCount());
        assertEquals(2, profile.nonEmptySections());
        assertEquals(2, profile.randomBlockTickSections());
        assertEquals(2, profile.randomFluidTickSections());
        assertEquals(123L, profile.capturedAtNanos());
    }

    @Test
    void zeroSectionCaptureCompletesWithoutReadingMinecraftObjects() {
        ChunkSectionProfileCapture capture = new ChunkSectionProfileCapture(0);

        assertTrue(capture.advance(new net.minecraft.world.chunk.ChunkSection[0], Long.MIN_VALUE));
        assertEquals(new ChunkSectionProfile(0, 0, 0, 0, 123L), capture.toProfile(123L));
    }

    @Test
    void captureRejectsChangedSectionArrayLength() {
        ChunkSectionProfileCapture capture = new ChunkSectionProfileCapture(2);

        assertThrows(IllegalArgumentException.class,
            () -> capture.advance(new net.minecraft.world.chunk.ChunkSection[1], Long.MAX_VALUE));
    }
}
