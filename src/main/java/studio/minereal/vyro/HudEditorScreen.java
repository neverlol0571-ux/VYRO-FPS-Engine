package studio.minereal.vyro;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/** Drag-and-drop editor for the main VYRO HUD panels. */
public final class HudEditorScreen extends Screen {
    private static final int ORANGE = 0xFFF97316;
    private static final List<Element> ELEMENTS = List.of(
        new Element("equipment", "ARMOR / EFFECTS", 150, 128, Anchor.TOP_LEFT),
        new Element("performance", "PERFORMANCE", 294, 59, Anchor.BOTTOM_LEFT),
        new Element("readiness", "READINESS", 112, 43, Anchor.BOTTOM_LEFT),
        new Element("fps", "FPS COUNTER", 94, 20, Anchor.BOTTOM_CENTER),
        new Element("crop", "SMART FARM", 190, 31, Anchor.CENTER),
        new Element("minimap", "MINIMAP", 112, 129, Anchor.TOP_RIGHT)
    );

    private Element dragging;
    private double dragOffsetX;
    private double dragOffsetY;
    private boolean snapToGrid;

    public HudEditorScreen() {
        super(Text.literal("VYRO HUD Editor"));
        snapToGrid = HudLayout.snapEnabled();
    }

    @Override
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        VyroUiTheme.backdrop(context, width, height, VyroUiTheme.effectsEnabled());
        if (snapToGrid) {
            for (int x = 0; x < width; x += 16) context.fill(x, 58, x + 1, height, 0x1E9B83D5);
            for (int y = 58; y < height; y += 16) context.fill(0, y, width, y + 1, 0x1E9B83D5);
        }
        VyroUiTheme.panel(context, 8, 8, Math.max(1, width - 16), 48);
        context.drawTextWithShadow(textRenderer, Text.literal("VYRO  /  HUD EDITOR"),
            17, 17, VyroUiTheme.ORANGE);
        String hint = "Перетаскивай карточки  ·  S — сетка: " + (snapToGrid ? "ВКЛ" : "ВЫКЛ")
            + "  ·  R — сброс  ·  ESC — выход";
        context.drawTextWithShadow(textRenderer,
            Text.literal(textRenderer.trimToWidth(hint, Math.max(20, width - 34))),
            17, 33, VyroUiTheme.MUTED);

        float scale = layoutScale();
        var matrices = context.getMatrices();
        for (Element element : ELEMENTS) {
            int[] p = position(element);
            int x = p[0], y = p[1];
            int elementWidth = elementWidth(element);
            int elementHeight = elementHeight(element);
            boolean selected = element == dragging;
            VyroUiTheme.card(context, x, y, elementWidth, elementHeight, selected);
            matrices.pushMatrix();
            try {
                matrices.translate(x, y);
                matrices.scale(scale, scale);
                matrices.translate(-x, -y);
                context.fill(x + 2, y + 2, x + element.width - 2, y + 4,
                    selected ? VyroUiTheme.ORANGE : VyroUiTheme.PURPLE_DARK);
                context.drawTextWithShadow(textRenderer, Text.literal(element.label),
                    x + 7, y + 7, selected ? VyroUiTheme.ORANGE : VyroUiTheme.TEXT);
                renderPreview(context, element, x, y);
                context.drawTextWithShadow(textRenderer, Text.literal("↔"),
                    x + element.width - 12, y + 6, VyroUiTheme.GREEN);
            } finally {
                matrices.popMatrix();
            }
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (int i = ELEMENTS.size() - 1; i >= 0; i--) {
                Element element = ELEMENTS.get(i);
                int[] p = position(element);
                if (click.x() >= p[0] && click.x() <= p[0] + elementWidth(element)
                    && click.y() >= p[1] && click.y() <= p[1] + elementHeight(element)) {
                    dragging = element;
                    dragOffsetX = click.x() - p[0];
                    dragOffsetY = click.y() - p[1];
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        if (dragging == null) return super.mouseDragged(click, deltaX, deltaY);
        int x = (int) Math.round(click.x() - dragOffsetX);
        int y = (int) Math.round(click.y() - dragOffsetY);
        if (snapToGrid) {
            x = snap(x);
            y = snap(y);
        }
        HudLayout.setPosition(dragging.id, x, y, elementWidth(dragging), elementHeight(dragging), width, height);
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) {
            HudLayout.savePositions();
            dragging = null;
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        if (input.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_R) {
            HudLayout.reset();
            return true;
        }
        if (input.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_S) {
            snapToGrid = !snapToGrid;
            HudLayout.setSnapEnabled(snapToGrid);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        dragging = null;
        MinecraftClient.getInstance().setScreen(null);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    /** Lightweight representative content makes panel identity and scale clear while editing. */
    private void renderPreview(DrawContext context, Element element, int x, int y) {
        int textColor = 0xFFBDB5C8;
        switch (element.id) {
            case "equipment" -> {
                context.drawText(textRenderer, Text.literal("HEALTH  ♥ ♥ ♥"), x + 6, y + 22, 0xFFFF7777, false);
                context.drawText(textRenderer, Text.literal("ARMOR  ▰ ▰ ▰ ▰"), x + 6, y + 36, 0xFF9BC7FF, false);
                context.drawText(textRenderer, Text.literal("SWORD  92%"), x + 6, y + 50, 0xFFFFC078, false);
                context.drawText(textRenderer, Text.literal("EFFECTS  00:42"), x + 6, y + 64, textColor, false);
                context.drawText(textRenderer, Text.literal("TOTEMS  2"), x + 6, y + 78, 0xFFFFD66B, false);
            }
            case "performance" -> {
                context.drawText(textRenderer, Text.literal("FPS  60  •  FRAME  16 ms"), x + 6, y + 22, 0xFF9FE6A0, false);
                context.drawText(textRenderer, Text.literal("P95  22 ms  •  HEAP  48%"), x + 6, y + 36, textColor, false);
            }
            case "readiness" -> {
                context.drawText(textRenderer, Text.literal("HP  20/20  •  ARMOR  18"), x + 6, y + 22, 0xFFFFA0A0, false);
                context.drawText(textRenderer, Text.literal("PING  42 ms"), x + 6, y + 35, textColor, false);
            }
            case "fps" -> context.drawText(textRenderer, Text.literal("FPS  60"), x + 6, y + 6, 0xFF9FE6A0, false);
            case "crop" -> {
                context.drawText(textRenderer, Text.literal("WHEAT  READY TO HARVEST"), x + 6, y + 22, 0xFFB7E58B, false);
            }
            case "minimap" -> MiniMapHud.renderMapOnly(context, x + 6, y + 22, 3);
            default -> { }
        }
    }

    private static int snap(int value) {
        return Math.round(value / 16.0f) * 16;
    }

    private float layoutScale() {
        float widthScale = Math.max(0.35f, (width - 20.0f) / 294.0f);
        float heightScale = Math.max(0.35f, (height - 72.0f) / 150.0f);
        return Math.min(1.0f, Math.min(widthScale, heightScale));
    }

    private int elementWidth(Element element) {
        return Math.max(1, Math.round(element.width * layoutScale()));
    }

    private int elementHeight(Element element) {
        return Math.max(1, Math.round(element.height * layoutScale()));
    }

    private int[] position(Element element) {
        int scaledWidth = elementWidth(element);
        int scaledHeight = elementHeight(element);
        int defaultX;
        int defaultY;
        switch (element.anchor) {
            case TOP_LEFT -> { defaultX = 8; defaultY = 64; }
            case BOTTOM_LEFT -> {
                defaultX = 7;
                defaultY = Math.max(64, height - scaledHeight - 12);
            }
            case BOTTOM_CENTER -> {
                defaultX = (width - scaledWidth) / 2;
                defaultY = Math.max(64, height - scaledHeight - 12);
            }
            case TOP_RIGHT -> {
                defaultX = Math.max(8, width - scaledWidth - 8);
                defaultY = 64;
            }
            case CENTER -> {
                defaultX = (width - scaledWidth) / 2;
                defaultY = Math.max(64, (height + 58 - scaledHeight) / 2);
            }
            default -> { defaultX = 8; defaultY = 64; }
        }
        return HudLayout.position(element.id, defaultX, defaultY, scaledWidth, scaledHeight, width, height);
    }

    private enum Anchor { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_CENTER, CENTER }
    private record Element(String id, String label, int width, int height, Anchor anchor) {}
}
