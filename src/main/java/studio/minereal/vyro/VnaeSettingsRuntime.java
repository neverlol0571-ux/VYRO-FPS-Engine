package studio.minereal.vyro;

import net.minecraft.client.MinecraftClient;

/** Owns explicit, reversible VNAE settings changes for the current client session. */
public final class VnaeSettingsRuntime {
    private static VnaeSettingsTransaction transaction;

    private VnaeSettingsRuntime() {}

    public static VnaeSettingsTransaction.Result applySuggested(
        MinecraftClient client, double frameP95Ms, double heapPercent
    ) {
        requireClientThread(client);
        VnaeSettingsAdvisor.Action action = VnaeSettingsAdvisor.recommend(frameP95Ms, heapPercent);
        VnaeSettingsTransaction.Setting setting = switch (action) {
            case REDUCE_CLOUD_QUALITY -> VnaeSettingsTransaction.Setting.CLOUD_QUALITY;
            case REDUCE_PARTICLE_DENSITY -> VnaeSettingsTransaction.Setting.PARTICLE_DENSITY;
            case REDUCE_RENDER_DISTANCE_ONE_STEP -> VnaeSettingsTransaction.Setting.RENDER_DISTANCE;
            case NO_CHANGE -> null;
        };
        if (setting == null) return VnaeSettingsTransaction.Result.NO_CHANGE;
        VnaeSettingsTransaction.Result result = transaction(client).applyOneStep(setting, frameP95Ms);
        if (result == VnaeSettingsTransaction.Result.APPLIED) {
            VnaeController.startVerificationWindow();
        }
        return result;
    }

    /** Called from the lightweight sampler; verification completes after 60 fresh frame intervals. */
    public static VnaeSettingsTransaction.Verification onFrameSample() {
        if (transaction == null || !transaction.hasPendingChange()) {
            return VnaeSettingsTransaction.Verification.NO_PENDING_CHANGE;
        }
        double measuredP95Ms = VnaeController.verificationP95Ms();
        if (!Double.isFinite(measuredP95Ms)) return VnaeSettingsTransaction.Verification.PENDING;
        VnaeSettingsTransaction.Verification result = transaction.verify(measuredP95Ms);
        VnaeController.cancelVerificationWindow();
        return result;
    }

    public static boolean restore(MinecraftClient client) {
        VnaeController.cancelVerificationWindow();
        if (client == null || !client.isOnThread()) return false;
        if (transaction == null) return true;
        boolean restored = transaction.restoreAll();
        transaction = null;
        return restored;
    }

    public static int changedSettingCount() {
        return transaction == null ? 0 : transaction.changedSettingCount();
    }

    private static VnaeSettingsTransaction transaction(MinecraftClient client) {
        if (transaction == null) {
            transaction = new VnaeSettingsTransaction(new VnaeMinecraftOptionsAccess(client));
        }
        return transaction;
    }

    private static void requireClientThread(MinecraftClient client) {
        if (client == null || !client.isOnThread()) {
            throw new IllegalStateException("VNAE settings commands must run on the Minecraft client thread");
        }
    }
}
