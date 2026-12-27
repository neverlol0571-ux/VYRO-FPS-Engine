package studio.minereal.vyro;

import net.minecraft.client.gui.DrawContext;

/**
 * Original VYRO visual language. Uses lightweight vanilla DrawContext primitives:
 * glass-like layered panels (not a framebuffer blur), restrained accents and sparse stars.
 */
final class VyroUiTheme {
    static final int BACKGROUND = 0xF5070810;
    static final int PANEL = 0xE510101D;
    static final int PANEL_RAISED = 0xE91A1729;
    static final int PANEL_HOVER = 0xE92B2340;
    static final int PURPLE = 0xFF956BFF;
    static final int PURPLE_DARK = 0xFF38245E;
    static final int ORANGE = 0xFFFF873D;
    static final int GREEN = 0xFFB7F58A;
    static final int TEXT = 0xFFF4F1FF;
    static final int MUTED = 0xFFAAA5BA;
    static final int BORDER = 0x668D72C5;
    private static final int STAR = 0x667F75A8;
    private static boolean effectsEnabled = true;

    static boolean effectsEnabled() { return effectsEnabled; }
    static void setEffectsEnabled(boolean enabled) { effectsEnabled = enabled; }

    private VyroUiTheme() {}

    static void backdrop(DrawContext context, int width, int height, boolean effects) {
        if (!effects) {
            context.fill(0, 0, width, height, BACKGROUND);
            return;
        }
        context.fillGradient(0, 0, width, height, 0xFF090812, BACKGROUND);
        context.fillGradient(0, 0, width, Math.max(1, height / 3), 0x30271B50, 0x001B1238);
        context.fill(0, Math.max(0, height - height / 4), width, height, 0x181B102A);
        // Deterministic sparse stars: no particle objects, allocations, or per-frame RNG.
        for (int i = 0; i < 28; i++) {
            int x = Math.floorMod(i * 97 + 31, Math.max(1, width));
            int y = Math.floorMod(i * 53 + 17, Math.max(1, height));
            int pulse = (int) ((System.currentTimeMillis() / 900L + i * 7L) % 4L);
            int color = pulse == 0 ? 0x99C7B5FF : STAR;
            context.fill(x, y, x + (i % 7 == 0 ? 2 : 1), y + 1, color);
        }
        context.fill(Math.max(0, width - 3), 0, width, height, 0x081C0D35);
    }

    static void panel(DrawContext context, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        if (!effectsEnabled) {
            context.fill(x, y, x + width, y + height, PANEL);
            context.fill(x, y, x + width, y + 2, PURPLE_DARK);
            context.fill(x, y, x + 2, y + height, PURPLE_DARK);
            return;
        }
        context.fill(x - 3, y - 3, x + width + 3, y + height + 3, 0x55000000);
        context.fill(x + 2, y - 1, x + width - 2, y + height + 1, BORDER);
        context.fill(x, y + 2, x + width, y + height - 2, BORDER);
        context.fill(x + 1, y + 2, x + width - 1, y + height - 2, PANEL);
        context.fill(x + 2, y, x + width - 2, y + height, PANEL);
        context.fillGradient(x + 2, y + 2, x + width - 2, y + height - 2, 0xEF211B35, PANEL);
        context.fill(x + 3, y + 2, x + width - 3, y + 3, 0x44FFFFFF);
        context.fill(x + 2, y, x + width - 2, y + 2, PURPLE);
        context.fill(x + 1, y + 3, x + width - 1, y + 4, 0x443B285C);
    }

    static void card(DrawContext context, int x, int y, int width, int height, boolean highlighted) {
        if (width <= 0 || height <= 0) return;
        if (!effectsEnabled) {
            context.fill(x, y, x + width, y + height, highlighted ? PANEL_HOVER : PANEL_RAISED);
            context.fill(x, y, x + width, y + 1, BORDER);
            return;
        }
        int fill = highlighted ? PANEL_HOVER : PANEL_RAISED;
        context.fill(x + 1, y, x + width - 1, y + height, fill);
        context.fill(x, y + 1, x + width, y + height - 1, fill);
        context.fill(x + 2, y, x + width - 2, y + 1, highlighted ? 0x889E7AFF : 0x445C4A80);
        context.fill(x + 2, y + height - 1, x + width - 2, y + height, 0x332F2940);
    }

    static void button(DrawContext context, int x, int y, int width, int height,
                       boolean selected, boolean hovered) {
        int fill = selected ? 0xCC38265C : hovered ? PANEL_HOVER : 0x77302A40;
        context.fill(x, y, x + width, y + height, fill);
        context.fill(x, y, x + width, y + 1, selected ? ORANGE : BORDER);
        if (selected) context.fill(x, y, x + 2, y + height, PURPLE);
    }
}
