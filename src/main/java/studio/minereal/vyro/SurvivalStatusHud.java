package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Lightweight survival HUD modules for underwater air and ridden entities. */
public final class SurvivalStatusHud {
    private static final String MOD_ID = "vyro_fps_engine";
    private static boolean oxygenEnabled;
    private static boolean mountEnabled;

    private SurvivalStatusHud() {}

    public static void initialize() {
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "oxygen_status"),
            (context, tickCounter) -> HudScale.renderScaled(context, () -> SurvivalStatusHud.renderOxygen(context, tickCounter))
        );
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "mount_status"),
            (context, tickCounter) -> HudScale.renderScaled(context, () -> SurvivalStatusHud.renderMount(context, tickCounter))
        );
    }

    public static void setOxygenEnabled(boolean enabled) {
        oxygenEnabled = enabled;
    }

    public static void setMountEnabled(boolean enabled) {
        mountEnabled = enabled;
    }

    private static void renderOxygen(DrawContext context, RenderTickCounter tickCounter) {
        if (!oxygenEnabled || VyroClickGui.isMinimalHudEnabled()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        int maxAir = Math.max(1, client.player.getMaxAir());
        int air = Math.max(0, Math.min(maxAir, client.player.getAir()));
        if (air >= maxAir) return;
        float ratio = air / (float) maxAir;
        int color = ratio <= 0.25f ? 0xFFFF7777 : ratio <= 0.5f ? VyroUiTheme.ORANGE : VyroUiTheme.GREEN;
        String label = "AIR  " + Math.round(ratio * 100.0f) + "%";
        int x = 8, y = 8, width = 104, height = 28;
        VyroUiTheme.card(context, x - 5, y - 5, width, height, false);
        context.drawTextWithShadow(client.textRenderer, Text.literal(label), x, y, color);
        context.fill(x, y + 14, x + 94, y + 18, 0xFF393342);
        int filled = Math.round(94 * ratio);
        if (filled > 0) context.fill(x, y + 14, x + filled, y + 18, color);
    }

    private static void renderMount(DrawContext context, RenderTickCounter tickCounter) {
        if (!mountEnabled || VyroClickGui.isMinimalHudEnabled()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        Entity vehicle = client.player.getVehicle();
        if (vehicle == null) return;

        int x = 8, y = 40, panelWidth = 154;
        String name = client.textRenderer.trimToWidth(vehicle.getName().getString(), 126);
        double speed = vehicle.getVelocity().horizontalLength() * 20.0;
        int panelHeight = vehicle instanceof LivingEntity ? 52 : 38;
        VyroUiTheme.panel(context, x - 5, y - 5, panelWidth, panelHeight);
        context.drawTextWithShadow(client.textRenderer, Text.literal("MOUNT  " + name),
            x, y, VyroUiTheme.PURPLE);
        String speedText = String.format(java.util.Locale.ROOT, "SPEED %.1f b/s", speed);
        context.drawTextWithShadow(client.textRenderer, Text.literal(speedText),
            x, y + 12, VyroUiTheme.TEXT);
        if (vehicle instanceof LivingEntity living) {
            float maxHealth = Math.max(1.0f, living.getMaxHealth());
            float health = Math.max(0.0f, Math.min(maxHealth, living.getHealth()));
            float ratio = health / maxHealth;
            int color = ratio <= 0.25f ? 0xFFFF7777 : ratio <= 0.5f
                ? VyroUiTheme.ORANGE : VyroUiTheme.GREEN;
            String value = String.format(java.util.Locale.ROOT, "HP %.1f / %.1f", health, maxHealth);
            context.drawTextWithShadow(client.textRenderer, Text.literal(value), x, y + 24, color);
            context.fill(x, y + 37, x + 126, y + 40, 0xFF393342);
            int filled = Math.round(126 * ratio);
            if (filled > 0) context.fill(x, y + 37, x + filled, y + 40, color);
        } else {
            context.drawTextWithShadow(client.textRenderer, Text.literal("RIDING"),
                x, y + 25, VyroUiTheme.MUTED);
        }
    }
}
