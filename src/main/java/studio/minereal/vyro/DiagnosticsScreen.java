package studio.minereal.vyro;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Read-only, scrollable in-game view of the same local diagnostics used by the report exporter. */
public final class DiagnosticsScreen extends Screen {
    private static final int PANEL = 0xE0101018;
    private static final int ACCENT = 0xFFF97316;
    private List<String> lines = List.of();
    private int scroll;
    private String notice = "Колесо мыши — прокрутка";

    public DiagnosticsScreen() {
        super(Text.literal("VYRO Diagnostics"));
    }

    @Override
    protected void init() {
        lines = VyroFpsEngine.diagnosticScreenLines();
        addDrawableChild(ButtonWidget.builder(Text.literal("Обновить"), button -> {
            lines = VyroFpsEngine.diagnosticScreenLines();
            scroll = 0;
        }).dimensions(width - 154, 12, 68, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Копировать"), button -> {
            MinecraftClient.getInstance().keyboard.setClipboard(String.join("\n", lines));
            notice = "Диагностика скопирована в буфер обмена";
        }).dimensions(width - 228, 12, 68, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Экспорт"), button -> {
            try {
                Path report = VyroFpsEngine.exportDiagnostics();
                notice = "Отчёт сохранён: " + report.getFileName();
            } catch (IOException failure) {
                VyroFpsEngine.LOGGER.warn("Could not export diagnostics from screen", failure);
                notice = "Не удалось сохранить отчёт — проверьте latest.log";
            }
        }).dimensions(width - 302, 12, 68, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), button ->
            MinecraftClient.getInstance().setScreen(null)
        ).dimensions(width - 80, 12, 68, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.fill(10, 8, width - 10, height - 8, PANEL);
        context.fill(10, 8, width - 10, 11, ACCENT);
        context.drawTextWithShadow(textRenderer, Text.literal("VYRO  /  ДИАГНОСТИКА"),
            20, 17, 0xFFFFFFFF);

        int lineHeight = 12;
        int top = 43;
        int visible = Math.max(1, (height - top - 18) / lineHeight);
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
        context.drawTextWithShadow(textRenderer,
            Text.literal(notice + "  ·  " + (lines.isEmpty() ? "Нет данных" : (scroll + 1) + "/" + lines.size())),
            20, height - 20, 0xFF9CA3AF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll = Math.max(0, scroll - (int) Math.signum(verticalAmount) * 3);
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
