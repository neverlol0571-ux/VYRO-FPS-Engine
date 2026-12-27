package studio.minereal.vyro;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Responsive, scrollable per-server/world statistics view. */
public final class StatisticsScreen extends Screen {
    private final Screen parent;
    private int scroll;

    public StatisticsScreen(Screen parent) {
        super(Text.literal("VYRO — Статистика"));
        this.parent = parent;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        VyroUiTheme.backdrop(context, width, height, VyroUiTheme.effectsEnabled());
        int margin = Math.max(6, Math.min(14, width / 35));
        int x = margin;
        int y = margin;
        int w = Math.max(1, width - margin * 2);
        int h = Math.max(1, height - margin * 2);
        VyroUiTheme.panel(context, x, y, w, h);

        context.drawTextWithShadow(textRenderer, Text.literal("VYRO  /  СТАТИСТИКА"),
            x + 12, y + 11, VyroUiTheme.PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal("Отдельные данные текущего мира или сервера"),
            x + 12, y + 27, VyroUiTheme.MUTED);

        List<String> lines = List.of(StatisticsService.displayLines(MinecraftClient.getInstance()));
        int rowHeight = height < 300 ? 27 : 36;
        int listY = y + 52;
        int footerY = y + h - 24;
        int visible = Math.max(1, (footerY - listY - 4) / rowHeight);
        int maxScroll = Math.max(0, lines.size() - visible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        context.enableScissor(x + 8, listY, x + w - 8, footerY - 3);
        for (int i = 0; i < visible && i + scroll < lines.size(); i++) {
            int index = i + scroll;
            String line = lines.get(index);
            int rowY = listY + i * rowHeight;
            boolean emphasized = index == 0;
            VyroUiTheme.card(context, x + 8, rowY, Math.max(1, w - 16), rowHeight - 3, emphasized);
            int color = emphasized ? VyroUiTheme.ORANGE
                : line.toLowerCase(java.util.Locale.ROOT).contains("смер")
                    ? 0xFFFF9B87
                    : line.toLowerCase(java.util.Locale.ROOT).contains("убий")
                        ? VyroUiTheme.GREEN : VyroUiTheme.TEXT;
            String clipped = textRenderer.trimToWidth(line, Math.max(20, w - 38));
            context.drawTextWithShadow(textRenderer, Text.literal(clipped), x + 17,
                rowY + Math.max(5, (rowHeight - 8) / 2), color);
        }
        context.disableScissor();

        String position = lines.isEmpty() ? "Нет данных"
            : (scroll + 1) + "–" + Math.min(lines.size(), scroll + visible) + " / " + lines.size();
        context.drawTextWithShadow(textRenderer,
            Text.literal("Прокрутка: колесо / ↑↓ / Page Up / Page Down   ·   " + position),
            x + 12, footerY + 4, VyroUiTheme.MUTED);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int margin = Math.max(6, Math.min(14, width / 35));
        int rowHeight = height < 300 ? 27 : 36;
        int listY = margin + 52;
        int footerY = height - margin - 24;
        int visible = Math.max(1, (footerY - listY - 4) / rowHeight);
        int maxScroll = Math.max(0, StatisticsService.displayLines(MinecraftClient.getInstance()).length - visible);
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(verticalAmount) * 2));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            MinecraftClient.getInstance().setScreen(parent);
            return true;
        }
        int rowHeight = height < 300 ? 27 : 36;
        int margin = Math.max(6, Math.min(14, width / 35));
        int visible = Math.max(1, (height - margin * 2 - 52 - 24 - 4) / rowHeight);
        int maxScroll = Math.max(0, StatisticsService.displayLines(MinecraftClient.getInstance()).length - visible);
        if (key == GLFW.GLFW_KEY_HOME || key == GLFW.GLFW_KEY_END
            || key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN
            || key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            int step = key == GLFW.GLFW_KEY_PAGE_UP ? -visible
                : key == GLFW.GLFW_KEY_PAGE_DOWN ? visible
                : key == GLFW.GLFW_KEY_UP ? -1
                : key == GLFW.GLFW_KEY_DOWN ? 1 : 0;
            scroll = key == GLFW.GLFW_KEY_HOME ? 0
                : key == GLFW.GLFW_KEY_END ? maxScroll
                : Math.max(0, Math.min(maxScroll, scroll + step));
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
