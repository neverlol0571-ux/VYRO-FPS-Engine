package studio.minereal.vyro;

/**
 * Invalidates queued cooperative work when its owning world or feature lifecycle changes.
 * Tokens are monotonic and are only compared on the client thread.
 */
final class TaskGeneration {
    private long value;

    long current() {
        return value;
    }

    long advance() {
        return ++value;
    }

    boolean isCurrent(long token) {
        return token == value;
    }
}
