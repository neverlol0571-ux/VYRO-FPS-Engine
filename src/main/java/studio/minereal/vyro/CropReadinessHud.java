package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Property;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.Identifier;

import java.util.Collection;

/**
 * Low-cost crop growth advisor. It inspects only the block currently targeted
 * by the local crosshair; it never scans chunks or changes block state.
 */
public final class CropReadinessHud {
    private static final String MOD_ID = "vyro_fps_engine";
    private static final int PANEL = 0x0014141B; // transparent HUD surface
    private static final int ACCENT = 0xFFB7F0D0;
    private static boolean enabled;

    private CropReadinessHud() {}

    public static void initialize() {
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "crop_readiness"),
            (context, tickCounter) -> HudScale.renderScaled(context, () -> CropReadinessHud.render(context, tickCounter))
        );
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (VyroClickGui.isMinimalHudEnabled() || !enabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity player = client.player;
        if (player == null || client.world == null || client.options.hudHidden) return;
        if (!(client.crosshairTarget instanceof BlockHitResult hit)
            || hit.getType() != HitResult.Type.BLOCK) return;
        BlockState state = client.world.getBlockState(hit.getBlockPos());
        Growth growth = findGrowth(state);
        if (growth == null) return;

        String name = state.getBlock().getName().getString();
        String status = growth.age >= growth.maxAge
            ? "ГОТОВО К СБОРУ" : "РАСТЁТ  " + growth.age + "/" + growth.maxAge;
        int color = growth.age >= growth.maxAge ? VyroUiTheme.GREEN : VyroUiTheme.ORANGE;
        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        String title = client.textRenderer.trimToWidth(name, Math.min(150, screenWidth - 28));
        String detail = status;
        int width = Math.min(Math.max(client.textRenderer.getWidth(title),
            client.textRenderer.getWidth(detail)) + 18, screenWidth - 14);
        int[] position = HudLayout.position("crop", (screenWidth - width) / 2,
            Math.max(8, screenHeight / 2 + 22), width, 34, screenWidth, screenHeight);
        int x = position[0], y = position[1];
        VyroUiTheme.card(context, x, y, width, 34, false);
        context.fill(x + 1, y + 2, x + 3, y + 32, VyroUiTheme.GREEN);
        context.drawTextWithShadow(client.textRenderer, Text.literal(title),
            x + 8, y + 5, VyroUiTheme.TEXT);
        context.drawTextWithShadow(client.textRenderer, Text.literal(detail),
            x + 8, y + 18, color);
    }

    private static Growth findGrowth(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (!"age".equals(property.getName())) continue;
            if (property instanceof IntProperty ageProperty) return readAge(state, ageProperty);
            return null;
        }
        return null;
    }

    private static Growth readAge(BlockState state, IntProperty property) {
        Collection<Integer> values = property.getValues();
        int maxAge = -1;
        for (int value : values) maxAge = Math.max(maxAge, value);
        if (maxAge < 1) return null;
        return new Growth(state.get(property), maxAge);
    }

    private record Growth(int age, int maxAge) {}
}
