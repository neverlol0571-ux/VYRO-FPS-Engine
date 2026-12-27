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
        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        int width = Math.min(104, Math.max(1, screenWidth - 8));
        int height = 28;
        int x = Math.max(4, screenWidth - width - 4);
        int y = Math.max(4, Math.min(64, screenHeight - height - 4));
        int barWidth = Math.max(1, width - 10);
        label = client.textRenderer.trimToWidth(label, Math.max(0, width - 10));
        VyroUiTheme.card(context, x - 5, y - 5, width, height, false);
        context.drawTextWithShadow(client.textRenderer, Text.literal(label), x, y, color);
        context.fill(x, y + 14, x + barWidth, y + 18, 0xFF393342);
        int filled = Math.round(barWidth * ratio);
        if (filled > 0) context.fill(x, y + 14, x + filled, y + 18, color);
    }

    private static void renderMount(DrawContext context, RenderTickCounter tickCounter) {
        if (!mountEnabled || VyroClickGui.isMinimalHudEnabled()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        Entity vehicle = client.player.getVehicle();
        if (vehicle == null) return;

        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        int panelWidth = Math.min(154, Math.max(1, screenWidth - 8));
        int x = Math.max(4, screenWidth - panelWidth - 4);
        double speed = vehicle.getVelocity().horizontalLength() * 20.0;
        int panelHeight = vehicle instanceof LivingEntity ? 52 : 38;
        // Stack mount information below the oxygen card, leaving the food panel
        // in the upper-right corner and keeping all three within the viewport.
        int y = Math.max(4, Math.min(100, screenHeight - panelHeight - 4));
        int textWidth = Math.max(0, panelWidth - 28);
        String name = client.textRenderer.trimToWidth(vehicle.getName().getString(), textWidth);
        VyroUiTheme.panel(context, x - 5, y - 5, panelWidth, panelHeight);
        context.drawTextWithShadow(client.textRenderer,
            Text.literal(client.textRenderer.trimToWidth("MOUNT  " + name, textWidth)),
            x, y, VyroUiTheme.PURPLE);
        String speedText = client.textRenderer.trimToWidth(
            String.format(java.util.Locale.ROOT, "SPEED %.1f b/s", speed), textWidth);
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
            int barWidth = Math.max(1, panelWidth - 28);
            context.fill(x, y + 37, x + barWidth, y + 40, 0xFF393342);
            int filled = Math.round(barWidth * ratio);
            if (filled > 0) context.fill(x, y + 37, x + filled, y + 40, color);
        } else {
            context.drawTextWithShadow(client.textRenderer, Text.literal("RIDING"),
                x, y + 25, VyroUiTheme.MUTED);
        }
    }
}
