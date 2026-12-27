package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Lightweight local hunger and saturation indicator. */
public final class FoodStatusHud {
    private static final String MOD_ID = "vyro_fps_engine";
    private static boolean enabled;
    private static int foodLevel = -1;
    private static float saturation;
    private static int tickDivider;

    private FoodStatusHud() {}

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (++tickDivider < 10) return;
            tickDivider = 0;
            if (client.player == null) {
                foodLevel = -1;
                saturation = 0.0f;
                return;
            }
            var hunger = client.player.getHungerManager();
            foodLevel = Math.max(0, Math.min(20, hunger.getFoodLevel()));
            saturation = Math.max(0.0f, Math.min(20.0f, hunger.getSaturationLevel()));
        });
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "food_status"),
            (context, tickCounter) -> HudScale.renderScaled(context, () -> FoodStatusHud.render(context, tickCounter))
        );
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (!enabled || VyroClickGui.isMinimalHudEnabled()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        int screenWidth = client.getWindow().getScaledWidth();
        int panelWidth = Math.max(1, Math.min(116, screenWidth));
        int panelX = screenWidth - panelWidth;
        int x = panelX + Math.min(5, panelWidth - 1);
        int y = 8;
        int barWidth = Math.max(1, panelWidth - 10);
        int filled = Math.round(barWidth * foodLevel / 20.0f);
        int color = foodLevel <= 6 ? 0xFFFF7777
            : foodLevel <= 12 ? VyroUiTheme.ORANGE : VyroUiTheme.GREEN;
        String food = foodLevel < 0 ? "FOOD --" : "FOOD " + foodLevel + "/20";
        String sat = String.format(java.util.Locale.ROOT, "SAT %.1f", saturation);
        int textWidth = Math.max(0, panelWidth - 10);
        food = client.textRenderer.trimToWidth(food, textWidth);
        sat = client.textRenderer.trimToWidth(sat, textWidth);
        int saturationFilled = Math.round(barWidth * saturation / 20.0f);
        boolean critical = foodLevel <= 6;
        VyroUiTheme.panel(context, panelX, y - 5, panelWidth, critical ? 56 : 48);
        context.drawTextWithShadow(client.textRenderer, Text.literal(food), x, y,
            critical ? 0xFFFF7777 : color);
        context.drawTextWithShadow(client.textRenderer, Text.literal(sat), x, y + 13, VyroUiTheme.MUTED);
        context.fill(x, y + 26, x + barWidth, y + 30, 0xFF393342);
        if (filled > 0) context.fill(x, y + 26, x + filled, y + 30, color);
        context.fill(x, y + 34, x + barWidth, y + 38, 0xFF393342);
        if (saturationFilled > 0) context.fill(x, y + 34, x + saturationFilled, y + 38, VyroUiTheme.PURPLE);
        if (critical) context.drawTextWithShadow(client.textRenderer,
            Text.literal(client.textRenderer.trimToWidth("LOW FOOD  •  EAT SOON", textWidth)),
            x, y + 42, 0xFFFF7777);
    }
}
