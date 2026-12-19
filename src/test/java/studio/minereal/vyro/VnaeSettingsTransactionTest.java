package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import java.util.EnumMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class VnaeSettingsTransactionTest {
    private static final class FakeAccess implements VnaeSettingsTransaction.Access {
        private final Map<VnaeSettingsTransaction.Setting, Integer> values =
            new EnumMap<>(VnaeSettingsTransaction.Setting.class);
        private boolean failNextWrite;
        FakeAccess() {
            values.put(VnaeSettingsTransaction.Setting.CLOUD_QUALITY, 2);
            values.put(VnaeSettingsTransaction.Setting.PARTICLE_DENSITY, 2);
            values.put(VnaeSettingsTransaction.Setting.RENDER_DISTANCE, 12);
        }
        @Override public int read(VnaeSettingsTransaction.Setting setting) { return values.get(setting); }
        @Override public void write(VnaeSettingsTransaction.Setting setting, int value) {
            if (failNextWrite) { failNextWrite = false; throw new IllegalStateException("simulated adapter failure"); }
            values.put(setting, value);
        }
    }

    @Test void appliesOnlyOneStepAndWaitsForVerification() {
        FakeAccess access = new FakeAccess();
        var tx = new VnaeSettingsTransaction(access);
        assertEquals(VnaeSettingsTransaction.Result.APPLIED, tx.applyOneStep(VnaeSettingsTransaction.Setting.CLOUD_QUALITY, 30.0));
        assertEquals(1, access.read(VnaeSettingsTransaction.Setting.CLOUD_QUALITY));
        assertEquals(VnaeSettingsTransaction.Result.BUSY, tx.applyOneStep(VnaeSettingsTransaction.Setting.PARTICLE_DENSITY, 30.0));
        assertEquals(VnaeSettingsTransaction.Verification.KEPT, tx.verify(29.0));
        assertFalse(tx.hasPendingChange());
    }

    @Test void rollsBackWhenFramePacingGetsWorse() {
        FakeAccess access = new FakeAccess();
        var tx = new VnaeSettingsTransaction(access);
        tx.applyOneStep(VnaeSettingsTransaction.Setting.PARTICLE_DENSITY, 30.0);
        assertEquals(VnaeSettingsTransaction.Verification.ROLLED_BACK, tx.verify(33.0));
        assertEquals(2, access.read(VnaeSettingsTransaction.Setting.PARTICLE_DENSITY));
    }

    @Test void invalidMeasurementRollsBack() {
        FakeAccess access = new FakeAccess();
        var tx = new VnaeSettingsTransaction(access);
        tx.applyOneStep(VnaeSettingsTransaction.Setting.RENDER_DISTANCE, 30.0);
        assertEquals(VnaeSettingsTransaction.Verification.ROLLED_BACK, tx.verify(Double.NaN));
        assertEquals(12, access.read(VnaeSettingsTransaction.Setting.RENDER_DISTANCE));
    }

    @Test void restoresOriginalUserValueAfterSeveralAcceptedSteps() {
        FakeAccess access = new FakeAccess();
        var tx = new VnaeSettingsTransaction(access);
        tx.applyOneStep(VnaeSettingsTransaction.Setting.CLOUD_QUALITY, 30.0);
        assertEquals(VnaeSettingsTransaction.Verification.KEPT, tx.verify(29.0));
        tx.applyOneStep(VnaeSettingsTransaction.Setting.CLOUD_QUALITY, 29.0);
        assertEquals(VnaeSettingsTransaction.Verification.KEPT, tx.verify(28.0));
        assertTrue(tx.restoreAll());
        assertEquals(2, access.read(VnaeSettingsTransaction.Setting.CLOUD_QUALITY));
        assertEquals(0, tx.changedSettingCount());
    }

    @Test void failedRestoreRetainsOriginalForRetry() {
        FakeAccess access = new FakeAccess();
        var tx = new VnaeSettingsTransaction(access);
        assertEquals(VnaeSettingsTransaction.Result.APPLIED, tx.applyOneStep(VnaeSettingsTransaction.Setting.CLOUD_QUALITY, 30.0));
        assertEquals(VnaeSettingsTransaction.Verification.KEPT, tx.verify(29.0));
        access.failNextWrite = true;
        assertFalse(tx.restoreAll());
        assertEquals(1, tx.changedSettingCount());
        assertTrue(tx.restoreAll());
        assertEquals(2, access.read(VnaeSettingsTransaction.Setting.CLOUD_QUALITY));
        assertEquals(0, tx.changedSettingCount());
    }

    @Test void failedRollbackRemainsPendingAndCanBeRetriedByRestore() {
        FakeAccess access = new FakeAccess();
        var tx = new VnaeSettingsTransaction(access);
        tx.applyOneStep(VnaeSettingsTransaction.Setting.CLOUD_QUALITY, 30.0);
        access.failNextWrite = true;
        assertEquals(VnaeSettingsTransaction.Verification.RESTORE_FAILED, tx.verify(40.0));
        assertTrue(tx.hasPendingChange());
        assertTrue(tx.restoreAll());
        assertEquals(2, access.read(VnaeSettingsTransaction.Setting.CLOUD_QUALITY));
    }

    @Test void rejectsInvalidSamplesAndDoesNotLowerBelowMinimum() {
        FakeAccess access = new FakeAccess();
        var tx = new VnaeSettingsTransaction(access);
        assertEquals(VnaeSettingsTransaction.Result.INVALID_SAMPLE, tx.applyOneStep(VnaeSettingsTransaction.Setting.CLOUD_QUALITY, Double.NaN));
        access.values.put(VnaeSettingsTransaction.Setting.RENDER_DISTANCE, 2);
        assertEquals(VnaeSettingsTransaction.Result.NO_CHANGE, tx.applyOneStep(VnaeSettingsTransaction.Setting.RENDER_DISTANCE, 30.0));
    }
}
