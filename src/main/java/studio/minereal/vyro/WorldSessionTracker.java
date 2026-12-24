package studio.minereal.vyro;

/** Detects client-world identity transitions without retaining world data. */
final class WorldSessionTracker {
    private Object observedWorld;
    private boolean initialized;

    boolean update(Object currentWorld) {
        if (!initialized || observedWorld != currentWorld) {
            observedWorld = currentWorld;
            initialized = true;
            return true;
        }
        return false;
    }
}
