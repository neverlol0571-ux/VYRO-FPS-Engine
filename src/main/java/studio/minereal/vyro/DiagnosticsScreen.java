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
    private int listTop = 83;
    private List<String> allLines = List.of();
    private List<String> lines = List.of();
    private TextFieldWidget searchField;
    private int scroll;
    private String notice = "R — обновить  ·  C — копировать  ·  E — экспорт  ·  Esc — закрыть";

    public DiagnosticsScreen() {
        super(Text.literal("VYRO Diagnostics"));
    }

    @Override
    @Override
    protected void init() {
        allLines = VyroFpsEngine.diagnosticScreenLines();
        applyFilter();
        int margin = width < 220 ? 6 : 12;
        int buttonGap = 4;
        int columns = width < 180 ? 1 : width < 260 ? 2 : 4;
        int rows = (4 + columns - 1) / columns;
        int buttonWidth = Math.max(30, (width - margin * 2 - buttonGap * (columns - 1)) / columns);
        int buttonY = 34;
        String[] labels = {"Обн.", "Коп.", "Эксп.", "Закрыть"};
        for (int i = 0; i < labels.length; i++) {
            final int action = i;
            int column = i % columns, row = i / columns;
            int x = margin + column * (buttonWidth + buttonGap), y = buttonY + row * 24;
            addDrawableChild(ButtonWidget.builder(Text.literal(labels[i]), button -> {
                switch (action) {
                    case 0 -> refresh();
                    case 1 -> copy();
                    case 2 -> export();
                    default -> MinecraftClient.getInstance().setScreen(null);
                }
            }).dimensions(x, y, Math.min(buttonWidth, Math.max(1, width - x - margin)), 20).build());
        }
        int searchY = buttonY + rows * 24 + 1;
        listTop = searchY + 24;
        searchField = new TextFieldWidget(textRenderer, margin, searchY, Math.max(1, width - margin * 2),
            18, Text.literal("Поиск"));
        searchField.setMaxLength(80);
        searchField.setPlaceholder(Text.literal("Поиск по диагностике…"));
        searchField.setChangedListener(query -> applyFilter());
        addDrawableChild(searchField);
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
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        VyroUiTheme.backdrop(context, width, height, VyroUiTheme.effectsEnabled());
        VyroUiTheme.panel(context, 8, 8, Math.max(1, width - 16), Math.max(1, height - 16));
        context.drawTextWithShadow(textRenderer, Text.literal("VYRO  /  ДИАГНОСТИКА"), 18, 17, VyroUiTheme.ORANGE);
        context.drawTextWithShadow(textRenderer, Text.literal("Найдено строк: " + lines.size() + " / " + allLines.size()),
            18, listTop - 15, VyroUiTheme.MUTED);
        int lineHeight = 12, top = listTop;
        int visible = Math.max(1, (height - listTop - 32) / lineHeight);
        int maxScroll = Math.max(0, lines.size() - visible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        int clipBottom = Math.max(top + 1, height - 30);
        context.enableScissor(14, Math.max(0, top - 3), Math.max(15, width - 14), clipBottom);
        for (int i = 0; i < visible && i + scroll < lines.size(); i++) {
            String line = lines.get(i + scroll);
            boolean heading = line.startsWith("---") || line.contains("VYRO FPS Engine");
            int color = heading ? VyroUiTheme.PURPLE : VyroUiTheme.TEXT;
            context.drawTextWithShadow(textRenderer, Text.literal(textRenderer.trimToWidth(line, Math.max(1, width - 42))),
                18, top + i * lineHeight, color);
        }
        context.disableScissor();
        String position = lines.isEmpty() ? "Нет совпадений" : (scroll + 1) + "–"
            + Math.min(lines.size(), scroll + visible) + " / " + lines.size();
        String footer = notice + "  ·  " + position;
        context.drawTextWithShadow(textRenderer, Text.literal(textRenderer.trimToWidth(footer, Math.max(1, width - 36))),
            18, Math.max(0, height - 20), VyroUiTheme.MUTED);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int visible = Math.max(1, (height - listTop - 18) / 12);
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
        int visible = Math.max(1, (height - listTop - 18) / 12);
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
