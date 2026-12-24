package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSessionTrackerTest {
    @Test
    void firstObservationStartsASession() {
        WorldSessionTracker tracker = new WorldSessionTracker();
        assertTrue(tracker.update(new Object()));
    }

    @Test
    void sameWorldIdentityDoesNotResetSession() {
        WorldSessionTracker tracker = new WorldSessionTracker();
        Object world = new Object();
        assertTrue(tracker.update(world));
        assertFalse(tracker.update(world));
    }

    @Test
    void switchingWorldOrDisconnectingStartsANewSession() {
        WorldSessionTracker tracker = new WorldSessionTracker();
        Object firstWorld = new Object();
        Object secondWorld = new Object();
        assertTrue(tracker.update(firstWorld));
        assertTrue(tracker.update(secondWorld));
        assertFalse(tracker.update(secondWorld));
        assertTrue(tracker.update(null));
        assertFalse(tracker.update(null));
        assertTrue(tracker.update(firstWorld));
    }
}
