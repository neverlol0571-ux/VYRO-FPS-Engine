package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Compact, opt-in on-screen view of VYRO's existing frame and heap telemetry. */
public final class PerformanceHud {
    private static final String MOD_ID = "vyro_fps_engine";
    private static final int ORANGE = 0xFFF97316;
    private static final int WHITE = 0xFFF5F5F5;
    private static final int MUTED = 0xFFB8B8B8;
    private static final long REFRESH_INTERVAL_NANOS = 500_000_000L;

    private static boolean frameMonitorEnabled;
    private static boolean memoryMonitorEnabled;
    private static boolean entityMonitorEnabled;
    private static long lastRefreshNanos;
    private static List<String> cachedLines = List.of();

    private PerformanceHud() {}

    public static void initialize() {
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "performance_monitor"),
            (context, tickCounter) -> HudScale.renderScaled(context, () -> PerformanceHud.render(context, tickCounter))
        );
    }

    public static void setFrameMonitorEnabled(boolean enabled) {
        frameMonitorEnabled = enabled;
        lastRefreshNanos = 0L;
    }

    public static void setMemoryMonitorEnabled(boolean enabled) {
        memoryMonitorEnabled = enabled;
        lastRefreshNanos = 0L;
    }

    public static void setEntityMonitorEnabled(boolean enabled) {
        entityMonitorEnabled = enabled;
        lastRefreshNanos = 0L;
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (VyroClickGui.isMinimalHudEnabled()) return;
        if (!frameMonitorEnabled && !memoryMonitorEnabled && !entityMonitorEnabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        long now = System.nanoTime();
        refreshLines(now);
        if (cachedLines.isEmpty()) return;
        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        // Keep the entire panel inside even extremely narrow scaled viewports.
        // Text width is derived from the actual panel rather than forcing a
        // 60px minimum that could push the panel beyond the right screen edge.
        int panelWidth = Math.max(1, Math.min(294, screenWidth));
        int maxTextWidth = Math.max(0, panelWidth - 16);
        int panelHeight = 19 + cachedLines.size() * 10;
        int[] position = HudLayout.position("performance", 7,
            Math.max(7, screenHeight - panelHeight - 78),
            panelWidth, panelHeight, screenWidth, screenHeight);
        int x = position[0], y = position[1];

        VyroUiTheme.panel(context, x, y, panelWidth, panelHeight);
        String heading = client.textRenderer.trimToWidth("VYRO  /  PERFORMANCE", maxTextWidth);
        context.drawTextWithShadow(client.textRenderer, Text.literal(heading),
            x + 8, y + 5, VyroUiTheme.ORANGE);
        int lineY = y + 17;
        for (String line : cachedLines) {
            String clipped = client.textRenderer.trimToWidth(line, maxTextWidth);
            int color = line.toLowerCase(java.util.Locale.ROOT).contains("fps")
                ? VyroUiTheme.GREEN : VyroUiTheme.MUTED;
            context.drawTextWithShadow(client.textRenderer, Text.literal(clipped), x + 8, lineY, color);
            lineY += 10;
        }
    }

    private static void refreshLines(long nowNanos) {
        if (lastRefreshNanos != 0L && nowNanos - lastRefreshNanos < REFRESH_INTERVAL_NANOS) return;

        List<String> source = FrameTelemetry.snapshotLines();
        List<String> lines = new ArrayList<>(8);
        if (frameMonitorEnabled) {
            if (!source.isEmpty()) lines.add(source.get(0));
            if (source.size() > 1) lines.add(source.get(1));
        }
        if (memoryMonitorEnabled && source.size() > 2) {
            lines.add(source.get(2));
        }
        if (entityMonitorEnabled) {
            lines.add("ENTITY LOAD");
            lines.addAll(EntityTelemetry.statusLines());
        }
        cachedLines = List.copyOf(lines);
        lastRefreshNanos = nowNanos;
    }
}
