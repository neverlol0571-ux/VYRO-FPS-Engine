package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Opt-in client-side sprint helper. Double-tapping forward toggles walk mode;
 * no packets, movement spoofing, or server-side state manipulation are used.
 */
public final class AutoSprint {
    private static final long DOUBLE_TAP_WINDOW_MS = 320L;
    private static boolean enabled;
    private static boolean walkMode;
    private static boolean forwardWasDown;
    private static boolean autoStartedSprint;
    private static long lastForwardPress;

    private AutoSprint() {}

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(AutoSprint::tick);
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        walkMode = false;
        forwardWasDown = false;
        lastForwardPress = 0L;
        if (!value) stopOwnedSprint(MinecraftClient.getInstance().player);
        autoStartedSprint = false;
    }

    public static boolean isWalkMode() {
        return walkMode;
    }

    private static void tick(MinecraftClient client) {
        PlayerEntity player = client.player;
        if (!enabled || player == null || client.world == null || client.currentScreen != null) {
            forwardWasDown = false;
            if (player == null) autoStartedSprint = false;
            else if (client.currentScreen != null) stopOwnedSprint(player);
            return;
        }

        boolean forwardDown = client.options.forwardKey.isPressed();
        long now = System.currentTimeMillis();

        if (forwardDown && !forwardWasDown) {
            if (lastForwardPress != 0L && now - lastForwardPress <= DOUBLE_TAP_WINDOW_MS) {
                walkMode = !walkMode;
                lastForwardPress = 0L;
            } else {
                lastForwardPress = now;
            }
        }
        forwardWasDown = forwardDown;

        boolean canAutoSprint = forwardDown
            && !walkMode
            && !player.isSneaking()
            && !player.hasVehicle()
            && !player.isSpectator()
            && player.getHungerManager().getFoodLevel() > 6
            && !player.horizontalCollision;

        if (canAutoSprint) {
            player.setSprinting(true);
            autoStartedSprint = true;
        } else if (autoStartedSprint) {
            stopOwnedSprint(player);
        }
    }

    private static void stopOwnedSprint(PlayerEntity player) {
        if (player != null && autoStartedSprint) {
            player.setSprinting(false);
        }
        autoStartedSprint = false;
    }
}
