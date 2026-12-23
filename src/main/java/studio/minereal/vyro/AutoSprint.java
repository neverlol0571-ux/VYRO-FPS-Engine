package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Opt-in client-side sprint helper. Double-tapping forward toggles walk mode;
 * no packets, movement spoofing, or server-side state manipulation are used.
 */
public final class AutoSprint {
    private static final long DOUBLE_TAP_WINDOW_MS = 320L;
    private static final String MOD_ID = "vyro_fps_engine";
    private static boolean enabled;
    private static boolean walkMode;
    private static boolean forwardWasDown;
    private static boolean autoStartedSprint;
    private static long lastForwardPress;

    private AutoSprint() {}

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(AutoSprint::tick);
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "auto_sprint_status"),
            AutoSprint::renderStatus
        );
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
            lastForwardPress = 0L;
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
            // Do not claim ownership of a sprint that the player already started.
            // This prevents the helper from cancelling a manually initiated sprint
            // when its own conditions later become false.
            if (!player.isSprinting()) {
                player.setSprinting(true);
                autoStartedSprint = true;
            }
        } else if (autoStartedSprint) {
            stopOwnedSprint(player);
        }
    }

    private static void renderStatus(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.player == null || client.options.hudHidden) return;
        String status = walkMode ? "VYRO  WALK MODE" : "VYRO  AUTO SPRINT";
        int color = walkMode ? 0xFFF97316 : 0xFFA3E635;
        int x = client.getWindow().getScaledWidth() - client.textRenderer.getWidth(status) - 8;
        context.drawTextWithShadow(client.textRenderer, Text.literal(status), x, 8, color);
    }

    private static void stopOwnedSprint(PlayerEntity player) {
        if (player != null && autoStartedSprint) {
            player.setSprinting(false);
        }
        autoStartedSprint = false;
    }
}
