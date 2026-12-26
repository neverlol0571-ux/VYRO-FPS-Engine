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
    private static final int PANEL = 0xF00B0B12;
    private static final int ACCENT = 0xFFF97316;
    private static final int LIST_TOP = 52;
    private final Screen parent;
    private int scroll;

    public StatisticsScreen(Screen parent) {
        super(Text.literal("VYRO — Статистика"));
        this.parent = parent;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int margin = Math.min(10, Math.max(4, width / 30));
        int x = margin;
        int y = margin;
        int w = Math.max(1, width - margin * 2);
        int h = Math.max(1, height - margin * 2);

        context.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0x663B2B61);
        context.fill(x, y, x + w, y + h, PANEL);
        context.fill(x, y, x + w, y + 2, ACCENT);
        context.drawTextWithShadow(textRenderer, Text.literal("VYRO / СТАТИСТИКА"),
            x + 10, y + 10, 0xFFB7A1FF);
        context.drawTextWithShadow(textRenderer,
            Text.literal("Текущий сервер или мир · ESC — назад · колесо мыши — прокрутка"),
            x + 10, y + 24, 0xFF9CA3AF);

        List<String> lines = List.of(StatisticsService.displayLines(MinecraftClient.getInstance()));
        int lineHeight = 12;
        int listY = y + LIST_TOP;
        int footerY = y + h - 17;
        int visible = visibleRows();
        int maxScroll = Math.max(0, lines.size() - visible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        context.enableScissor(x + 8, listY - 2, x + w - 8, footerY - 2);
        for (int i = 0; i < visible && i + scroll < lines.size(); i++) {
            String line = lines.get(i + scroll);
            int color = i + scroll == 0 ? ACCENT : 0xFFF5F5F5;
            String clipped = textRenderer.trimToWidth(line, Math.max(24, w - 24));
            context.drawTextWithShadow(textRenderer, Text.literal(clipped),
                x + 10, listY + i * lineHeight, color);
        }
        context.disableScissor();

        String position = lines.isEmpty() ? "Нет данных" :
            (scroll + 1) + "–" + Math.min(lines.size(), scroll + visible) + " / " + lines.size();
        context.drawTextWithShadow(textRenderer,
            Text.literal("↑/↓ или колесо мыши · " + position),
            x + 10, footerY, 0xFF9CA3AF);
        super.render(context, mouseX, mouseY, delta);
    }

    private int visibleRows() {
        int margin = Math.min(10, Math.max(4, width / 30));
        int panelHeight = Math.max(1, height - margin * 2);
        int available = panelHeight - LIST_TOP - 19;
        return Math.max(1, available / 12);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int visible = visibleRows();
        int maxScroll = Math.max(0, StatisticsService.displayLines(MinecraftClient.getInstance()).length - visible);
        scroll = Math.max(0, Math.min(maxScroll,
            scroll - (int) Math.signum(verticalAmount) * 3));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            MinecraftClient.getInstance().setScreen(parent);
            return true;
        }
        int visible = Math.max(1, (height - LIST_TOP - 28) / 12);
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
