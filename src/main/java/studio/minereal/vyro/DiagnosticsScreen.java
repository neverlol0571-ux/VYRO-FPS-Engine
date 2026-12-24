package studio.minereal.vyro;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Read-only, scrollable in-game view of the same local diagnostics used by the report exporter. */
public final class DiagnosticsScreen extends Screen {
    private static final int PANEL = 0xE0101018;
    private static final int ACCENT = 0xFFF97316;
    private static final int LIST_TOP = 65;
    private List<String> allLines = List.of();
    private List<String> lines = List.of();
    private TextFieldWidget searchField;
    private int scroll;
    private String notice = "R — обновить  ·  C — копировать  ·  E — экспорт  ·  Esc — закрыть";

    public DiagnosticsScreen() {
        super(Text.literal("VYRO Diagnostics"));
    }

    @Override
    protected void init() {
        allLines = VyroFpsEngine.diagnosticScreenLines();
        applyFilter();
        searchField = new TextFieldWidget(textRenderer, 20, 38, Math.max(60, width - 40), 18,
            Text.literal("Поиск"));
        searchField.setMaxLength(80);
        searchField.setPlaceholder(Text.literal("Поиск по диагностике…"));
        searchField.setChangedListener(query -> applyFilter());
        addDrawableChild(searchField);
        addDrawableChild(ButtonWidget.builder(Text.literal("Обновить"), button -> refresh())
            .dimensions(width - 154, 12, 68, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Копировать"), button -> copy())
            .dimensions(width - 228, 12, 68, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Экспорт"), button -> export())
            .dimensions(width - 302, 12, 68, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), button ->
            MinecraftClient.getInstance().setScreen(null)
        ).dimensions(width - 80, 12, 68, 20).build());
    }

    private void applyFilter() {
        String query = searchField == null ? "" : searchField.getText();
        lines = DiagnosticsFilter.filter(allLines, query);
        scroll = 0;
    }

    private void refresh() {
        allLines = VyroFpsEngine.diagnosticScreenLines();
        applyFilter();
        scroll = 0;
        notice = "Диагностика обновлена";
    }

    private void copy() {
        MinecraftClient.getInstance().keyboard.setClipboard(String.join("\n", lines));
        notice = "Диагностика скопирована в буфер обмена";
    }

    private void export() {
        try {
            Path report = VyroFpsEngine.exportDiagnostics();
            notice = "Отчёт сохранён: " + report.getFileName();
        } catch (IOException failure) {
            VyroFpsEngine.LOGGER.warn("Could not export diagnostics from screen", failure);
            notice = "Не удалось сохранить отчёт — проверьте latest.log";
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.fill(10, 8, width - 10, height - 8, PANEL);
        context.fill(10, 8, width - 10, 11, ACCENT);
        context.drawTextWithShadow(textRenderer, Text.literal("VYRO  /  ДИАГНОСТИКА"),
            20, 17, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer,
            Text.literal("Найдено строк: " + lines.size() + " / " + allLines.size()),
            20, 58, 0xFF9CA3AF);

        int lineHeight = 12;
        int top = LIST_TOP;
        int visible = Math.max(1, (height - LIST_TOP - 18) / lineHeight);
        int maxScroll = Math.max(0, lines.size() - visible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        context.enableScissor(18, top - 3, width - 18, height - 14);
        for (int i = 0; i < visible && i + scroll < lines.size(); i++) {
            String line = lines.get(i + scroll);
            boolean heading = line.startsWith("---") || line.contains("VYRO FPS Engine");
            int color = heading ? ACCENT : 0xFFE5E7EB;
            context.drawTextWithShadow(textRenderer, Text.literal(textRenderer.trimToWidth(line, Math.max(40, width - 42))),
                20, top + i * lineHeight, color);
        }
        context.disableScissor();
        String position = lines.isEmpty() ? "Нет совпадений" : (scroll + 1) + "–"
            + Math.min(lines.size(), scroll + visible) + " / " + lines.size();
        context.drawTextWithShadow(textRenderer, Text.literal(notice + "  ·  " + position),
            20, height - 20, 0xFF9CA3AF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int visible = Math.max(1, (height - LIST_TOP - 18) / 12);
        int maxScroll = Math.max(0, lines.size() - visible);
        scroll = Math.max(0, Math.min(maxScroll,
            scroll - (int) Math.signum(verticalAmount) * 3));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (searchField != null && searchField.isFocused() && !searchField.getText().isEmpty()) {
                searchField.setText("");
                searchField.setFocused(false);
                return true;
            }
            close();
            return true;
        }
        if (searchField != null && searchField.isFocused()) {
            return super.keyPressed(input);
        }
        if (key == GLFW.GLFW_KEY_R) {
            refresh();
            return true;
        }
        if (key == GLFW.GLFW_KEY_C) {
            copy();
            return true;
        }
        if (key == GLFW.GLFW_KEY_E) {
            export();
            return true;
        }
        int visible = Math.max(1, (height - LIST_TOP - 18) / 12);
        int maxScroll = Math.max(0, lines.size() - visible);
        if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN
            || key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN
            || key == GLFW.GLFW_KEY_HOME || key == GLFW.GLFW_KEY_END) {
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
