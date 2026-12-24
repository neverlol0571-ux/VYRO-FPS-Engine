package studio.minereal.vyro;

import net.minecraft.world.chunk.ChunkSection;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChunkSectionProfileCaptureTest {
    @Test
    void makesForwardProgressWhenDeadlineIsAlreadyExpired() {
        var capture = new ChunkSectionProfileCapture(4);
        ChunkSection[] sections = new ChunkSection[4];

        assertFalse(capture.advance(sections, Long.MIN_VALUE));
        assertEquals(1, capture.nextSectionIndex());
        assertFalse(capture.advance(sections, Long.MIN_VALUE));
        assertEquals(2, capture.nextSectionIndex());
        assertFalse(capture.advance(sections, Long.MIN_VALUE));
        assertEquals(3, capture.nextSectionIndex());
        assertTrue(capture.advance(sections, Long.MIN_VALUE));
        assertEquals(4, capture.nextSectionIndex());

        ChunkSectionProfile profile = capture.toProfile(123L);
        assertEquals(4, profile.sectionCount());
        assertEquals(0, profile.nonEmptySections());
        assertEquals(123L, profile.capturedAtNanos());
    }

    @Test
    void completesEmptySectionArrayImmediately() {
        var capture = new ChunkSectionProfileCapture(0);
        assertTrue(capture.advance(new ChunkSection[0], Long.MIN_VALUE));
        assertEquals(0, capture.toProfile(10L).sectionCount());
    }

    @Test
    void rejectsChangingSectionArrayLength() {
        var capture = new ChunkSectionProfileCapture(2);
        assertThrows(IllegalArgumentException.class,
            () -> capture.advance(new ChunkSection[3], Long.MAX_VALUE));
    }

    @Test
    void detectsWhenAReplacedChunkHasDifferentSectionCount() {
        var capture = new ChunkSectionProfileCapture(4);
        assertTrue(capture.matchesSectionCount(4));
        assertFalse(capture.matchesSectionCount(5));
        assertFalse(capture.matchesSectionCount(0));
    }

    @Test
    void refusesToFinalizeBeforeAllSectionsAreVisited() {
        var capture = new ChunkSectionProfileCapture(1);
        assertThrows(IllegalStateException.class, () -> capture.toProfile(1L));
    }
}
