package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

/**
 * Lightweight crosshair block inspector. Reads only the block already targeted
 * by the player; it never searches or loads chunks.
 */
public final class BlockInspector {
    private static final String MOD_ID = "vyro_fps_engine";
    private static final long REFRESH_INTERVAL_NANOS = 100_000_000L;
    private static boolean enabled;
    private static long lastRefreshNanos;
    private static String cachedName = "";
    private static String cachedPosition = "";
    private static BlockPos cachedBlockPos;

    private BlockInspector() {}

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!enabled || client.player == null || client.world == null
                || client.options.hudHidden || client.currentScreen != null) {
                cachedBlockPos = null;
                cachedName = "";
                cachedPosition = "";
                return;
            }

            long now = System.nanoTime();
            if (now - lastRefreshNanos < REFRESH_INTERVAL_NANOS) return;
            lastRefreshNanos = now;

            if (!(client.crosshairTarget instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
                cachedBlockPos = null;
                cachedName = "";
                cachedPosition = "";
                return;
            }

            BlockPos pos = hit.getBlockPos();
            if (pos.equals(cachedBlockPos)) return;
            cachedBlockPos = pos.toImmutable();
            var state = client.world.getBlockState(cachedBlockPos);
            cachedName = client.textRenderer.trimToWidth(
                state.getBlock().getName().getString(), 172);
            cachedPosition = "XYZ  " + pos.getX() + "  " + pos.getY() + "  " + pos.getZ();
        });

        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "block_inspector"),
            (context, tickCounter) -> HudScale.renderScaled(context, () -> BlockInspector.render(context, tickCounter))
        );
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        if (!value) {
            cachedBlockPos = null;
            cachedName = "";
            cachedPosition = "";
        }
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (!enabled || VyroClickGui.isMinimalHudEnabled()
            || cachedBlockPos == null || cachedName.isEmpty()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        int width = Math.max(client.textRenderer.getWidth(cachedName),
            client.textRenderer.getWidth(cachedPosition)) + 16;
        width = Math.min(width, Math.max(80, client.getWindow().getScaledWidth() - 16));
        int height = 32;
        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        int[] position = HudLayout.position("block_inspector",
            8, Math.max(8, screenHeight - 118), width, height, screenWidth, screenHeight);
        int x = position[0];
        int y = position[1];

        context.fill(x, y, x + width, y + height, 0xC9101018);
        context.fill(x, y, x + 2, y + height, 0xFFF97316);
        context.drawTextWithShadow(client.textRenderer, Text.literal(cachedName),
            x + 7, y + 5, 0xFFF5F5F5);
        context.drawTextWithShadow(client.textRenderer, Text.literal(cachedPosition),
            x + 7, y + 17, 0xFFA3E635);
    }
}
