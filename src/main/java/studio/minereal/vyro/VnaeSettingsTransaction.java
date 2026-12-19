package studio.minereal.vyro;

import java.util.EnumMap;
import java.util.Map;

/**
 * Reversible, one-change-at-a-time settings transaction.
 *
 * The Minecraft-version-specific adapter is deliberately injected: this class
 * never reaches into Minecraft or Sodium internals. Only allowlisted visual
 * settings can be changed, and the original user values are retained for restore.
 */
public final class VnaeSettingsTransaction {
    public enum Setting {
        CLOUD_QUALITY(0, 2),
        PARTICLE_DENSITY(0, 2),
        RENDER_DISTANCE(2, 32);

        private final int minimum;
        private final int maximum;

        Setting(int minimum, int maximum) {
            this.minimum = minimum;
            this.maximum = maximum;
        }

        boolean accepts(int value) { return value >= minimum && value <= maximum; }
        int clamp(int value) { return Math.max(minimum, Math.min(maximum, value)); }
        int lowerByOne(int current) { return clamp(current - 1); }
    }

    public interface Access {
        int read(Setting setting);
        void write(Setting setting, int value);
    }

    public enum Result { APPLIED, NO_CHANGE, BUSY, INVALID_SAMPLE, ACCESS_FAILED }
    public enum Verification { PENDING, KEPT, ROLLED_BACK, RESTORE_FAILED, NO_PENDING_CHANGE }

    private static final double MAX_REGRESSION_RATIO = 1.05;
    private static final double MAX_REGRESSION_ABSOLUTE_MS = 1.0;

    private final Access access;
    private final Map<Setting, Integer> originals = new EnumMap<>(Setting.class);
    private Setting pending;
    private int pendingPrevious;
    private double baselineP95Ms;

    public VnaeSettingsTransaction(Access access) {
        if (access == null) throw new IllegalArgumentException("Settings access is required");
        this.access = access;
    }

    public synchronized Result applyOneStep(Setting setting, double baselineP95Ms) {
        if (setting == null) return Result.ACCESS_FAILED;
        if (pending != null) return Result.BUSY;
        if (!Double.isFinite(baselineP95Ms) || baselineP95Ms <= 0.0) return Result.INVALID_SAMPLE;

        final int current;
        try {
            current = access.read(setting);
            if (!setting.accepts(current)) return Result.ACCESS_FAILED;
        } catch (RuntimeException exception) {
            return Result.ACCESS_FAILED;
        }

        int next = setting.lowerByOne(current);
        if (next == current) return Result.NO_CHANGE;

        originals.putIfAbsent(setting, current);
        try {
            access.write(setting, next);
            int actual = access.read(setting);
            if (actual != next) {
                try { access.write(setting, current); } catch (RuntimeException ignored) { }
                return Result.ACCESS_FAILED;
            }
            pending = setting;
            pendingPrevious = current;
            this.baselineP95Ms = baselineP95Ms;
            return Result.APPLIED;
        } catch (RuntimeException exception) {
            try { access.write(setting, current); } catch (RuntimeException ignored) { }
            return Result.ACCESS_FAILED;
        }
    }

    public synchronized Verification verify(double measuredP95Ms) {
        if (pending == null) return Verification.NO_PENDING_CHANGE;
        if (!Double.isFinite(measuredP95Ms) || measuredP95Ms <= 0.0) {
            return rollbackPending() ? Verification.ROLLED_BACK : Verification.RESTORE_FAILED;
        }

        double allowed = Math.max(baselineP95Ms * MAX_REGRESSION_RATIO,
            baselineP95Ms + MAX_REGRESSION_ABSOLUTE_MS);
        if (measuredP95Ms > allowed) {
            return rollbackPending() ? Verification.ROLLED_BACK : Verification.RESTORE_FAILED;
        }

        pending = null;
        return Verification.KEPT;
    }

    /**
     * Restores and verifies each original value. Failed entries remain recorded
     * so a later restore attempt can retry instead of silently losing the user's value.
     */
    public synchronized boolean restoreAll() {
        boolean success = true;
        Map<Setting, Integer> restoreSnapshot = new EnumMap<>(originals);
        for (Map.Entry<Setting, Integer> entry : restoreSnapshot.entrySet()) {
            Setting setting = entry.getKey();
            int original = entry.getValue();
            try {
                access.write(setting, original);
                if (access.read(setting) == original) {
                    originals.remove(setting);
                } else {
                    success = false;
                }
            } catch (RuntimeException exception) {
                success = false;
            }
        }
        if (success && originals.isEmpty()) pending = null;
        return success && originals.isEmpty();
    }

    public synchronized boolean hasPendingChange() { return pending != null; }
    public synchronized int changedSettingCount() { return originals.size(); }
    public synchronized Setting pendingSetting() { return pending; }

    private boolean rollbackPending() {
        if (pending == null) return true;
        try {
            access.write(pending, pendingPrevious);
            if (access.read(pending) != pendingPrevious) return false;
            pending = null;
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
