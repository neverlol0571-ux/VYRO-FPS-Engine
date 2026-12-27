package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Optional local-only readiness panel.
 * It reads only the local player's normal client-visible state.
 * It never inspects remote entities, predicts attacks, or automates input.
 */
public final class FieldReadinessOverlay {
    private static final String MOD_ID = "vyro_fps_engine";
    private static boolean enabled = false;
    private static long lastRenderNanos;
    private static int cachedPing = -1;
    private static int cachedHealthHalfHearts = -1;
    private static int cachedArmor = -1;
    private static int[] cachedDurability = new int[] {-1, -1, -1, -1};

    private FieldReadinessOverlay() {}

    public static void initialize() {
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "field_readiness"),
            (context, tickCounter) -> HudScale.renderScaled(context, () -> FieldReadinessOverlay.render(context, tickCounter))
        );
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static void toggle() {
        enabled = !enabled;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (VyroClickGui.isMinimalHudEnabled()) return;
        if (!enabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden || client.player == null) return;

        long now = System.nanoTime();
        if (now - lastRenderNanos >= 200_000_000L) {
            refreshSnapshot(client);
            lastRenderNanos = now;
        }

        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        int panelWidth = Math.max(1, Math.min(112, screenWidth));
        int height = 43;
        int[] position = HudLayout.position("readiness", 8, screenHeight - 83,
            panelWidth, height, screenWidth, screenHeight);
        int x = position[0];
        int y = position[1];
        VyroUiTheme.card(context, x, y, panelWidth, height, false);

        int textWidth = Math.max(0, panelWidth - 14);
        String health = client.textRenderer.trimToWidth(cachedHealthHalfHearts < 0
            ? "HP --" : "HP " + (cachedHealthHalfHearts / 2.0f), textWidth);
        String armor = client.textRenderer.trimToWidth(cachedArmor < 0
            ? "ARM --" : "ARM " + cachedArmor, textWidth);
        String ping = client.textRenderer.trimToWidth(cachedPing < 0
            ? "PING --" : "PING " + cachedPing + "ms", textWidth);

        context.drawTextWithShadow(client.textRenderer, Text.literal(health), x + 7, y + 5, healthColor());
        context.drawTextWithShadow(client.textRenderer, Text.literal(armor), x + 7, y + 17, 0xFFE6E0F2);
        context.drawTextWithShadow(client.textRenderer, Text.literal(ping), x + 7, y + 29, pingColor());

        // Hide the optional durability bars when there is not enough horizontal
        // room; never let them spill beyond the card on narrow GUI viewports.
        if (panelWidth >= 88) {
            int barWidth = Math.min(42, panelWidth - 70);
            int barX = x + panelWidth - barWidth - 8;
            int barY = y + 19;
            for (int i = 0; i < cachedDurability.length; i++) {
                int value = cachedDurability[i];
                int barColor = value < 0 ? 0xFF514A5B : value <= 15 ? 0xFFFF5555 : value <= 35 ? 0xFFFFC04D : 0xFF67D99A;
                context.fill(barX, barY + i * 5, barX + barWidth, barY + i * 5 + 3, 0xFF393342);
                if (value >= 0) {
                    int filled = Math.max(1, value * barWidth / 100);
                    context.fill(barX, barY + i * 5, barX + filled, barY + i * 5 + 3, barColor);
                }
            }
        }
    }

    private static void refreshSnapshot(MinecraftClient client) {
        var player = client.player;
        if (player == null) return;

        cachedHealthHalfHearts = Math.max(0, Math.round(player.getHealth() * 2.0f));
        cachedArmor = Math.max(0, player.getArmor());
        cachedDurability = new int[] {
            durability(player.getEquippedStack(EquipmentSlot.HEAD)),
            durability(player.getEquippedStack(EquipmentSlot.CHEST)),
            durability(player.getEquippedStack(EquipmentSlot.LEGS)),
            durability(player.getEquippedStack(EquipmentSlot.FEET))
        };

        cachedPing = -1;
        if (client.getNetworkHandler() != null) {
            var entry = client.getNetworkHandler().getPlayerListEntry(player.getUuid());
            if (entry != null) cachedPing = Math.max(0, entry.getLatency());
        }
    }

    private static int durability(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageable()) return -1;
        int max = stack.getMaxDamage();
        if (max <= 0) return -1;
        return Math.max(0, Math.min(100, (max - stack.getDamage()) * 100 / max));
    }

    private static int healthColor() {
        if (cachedHealthHalfHearts < 0) return 0xFFE6E0F2;
        return cachedHealthHalfHearts <= 6 ? 0xFFFF5555
            : cachedHealthHalfHearts <= 12 ? 0xFFFFC04D : 0xFF72E0A2;
    }

    private static int pingColor() {
        if (cachedPing < 0) return 0xFFAAA2B8;
        return cachedPing <= 80 ? 0xFF72E0A2
            : cachedPing <= 160 ? 0xFFFFC04D : 0xFFFF7777;
    }
}
