package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TaskGenerationTest {
    @Test
    void currentTokenRemainsValidUntilLifecycleChanges() {
        TaskGeneration generation = new TaskGeneration();
        long token = generation.current();

        assertTrue(generation.isCurrent(token));
        assertEquals(1L, generation.advance());
        assertFalse(generation.isCurrent(token));
        assertTrue(generation.isCurrent(generation.current()));
    }

    @Test
    void multipleLifecycleChangesInvalidateEveryOlderToken() {
        TaskGeneration generation = new TaskGeneration();
        long first = generation.current();
        long second = generation.advance();
        long third = generation.advance();

        assertFalse(generation.isCurrent(first));
        assertFalse(generation.isCurrent(second));
        assertTrue(generation.isCurrent(third));
    }
}
