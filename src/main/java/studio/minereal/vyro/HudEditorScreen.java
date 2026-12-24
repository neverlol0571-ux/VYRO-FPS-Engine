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
        new Element("equipment", "ARMOR / EFFECTS", 126, 104, Anchor.TOP_LEFT),
        new Element("performance", "PERFORMANCE", 174, 54, Anchor.BOTTOM_LEFT),
        new Element("readiness", "READINESS", 120, 49, Anchor.BOTTOM_LEFT),
        new Element("fps", "FPS COUNTER", 94, 20, Anchor.BOTTOM_CENTER),
        new Element("crop", "SMART FARM", 156, 36, Anchor.CENTER)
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
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xA9000000);
        if (snapToGrid) {
            for (int x = 0; x < width; x += 16) context.fill(x, 58, x + 1, height, 0x1EFFFFFF);
            for (int y = 58; y < height; y += 16) context.fill(0, y, width, y + 1, 0x1EFFFFFF);
        }
        context.fill(8, 8, width - 8, 37, 0xF0111111);
        context.fill(8, 8, width - 8, 10, ORANGE);
        context.drawTextWithShadow(textRenderer, Text.literal("VYRO HUD EDITOR"), 17, 19, ORANGE);
        String hint = "Перетаскивай панели  •  S — сетка: " + (snapToGrid ? "ВКЛ" : "ВЫКЛ") + "  •  R — сброс  •  ESC — выход";
        context.drawTextWithShadow(textRenderer, Text.literal(textRenderer.trimToWidth(hint, Math.max(30, width - 34))),
            17, 43, 0xFFE0E0E0);

        for (Element element : ELEMENTS) {
            int[] p = position(element);
            int x = p[0], y = p[1];
            boolean selected = element == dragging;
            int fill = selected ? 0xE0442A16 : 0xD01A1720;
            context.fill(x, y, x + element.width, y + element.height, fill);
            context.fill(x, y, x + element.width, y + 2, selected ? 0xFFFFB36B : ORANGE);
            int border = selected ? 0xFFFFD1A1 : 0xFF8A654A;
            context.fill(x, y, x + element.width, y + 1, border);
            context.fill(x, y + element.height - 1, x + element.width, y + element.height, border);
            context.fill(x, y, x + 1, y + element.height, border);
            context.fill(x + element.width - 1, y, x + element.width, y + element.height, border);
            String label = element.label;
            context.drawTextWithShadow(textRenderer, Text.literal(label), x + 5, y + 6, 0xFFF5F5F5);
            context.drawTextWithShadow(textRenderer, Text.literal("↔"), x + element.width - 12, y + 6, ORANGE);
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (int i = ELEMENTS.size() - 1; i >= 0; i--) {
                Element element = ELEMENTS.get(i);
                int[] p = position(element);
                if (click.x() >= p[0] && click.x() <= p[0] + element.width
                    && click.y() >= p[1] && click.y() <= p[1] + element.height) {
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
        HudLayout.setPosition(dragging.id, x, y, dragging.width, dragging.height, width, height);
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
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

    private static int snap(int value) {
        return Math.round(value / 16.0f) * 16;
    }

    private int[] position(Element element) {
        int defaultX;
        int defaultY;
        switch (element.anchor) {
            case TOP_LEFT -> { defaultX = 8; defaultY = 8; }
            case BOTTOM_LEFT -> { defaultX = 7; defaultY = Math.max(8, height - element.height - 78); }
            case BOTTOM_CENTER -> { defaultX = (width - element.width) / 2; defaultY = Math.max(8, height - 57); }
            case CENTER -> { defaultX = (width - element.width) / 2; defaultY = Math.max(8, height / 2 + 22); }
            default -> { defaultX = 8; defaultY = 8; }
        }
        return HudLayout.position(element.id, defaultX, defaultY, element.width, element.height, width, height);
    }

    private enum Anchor { TOP_LEFT, BOTTOM_LEFT, BOTTOM_CENTER, CENTER }
    private record Element(String id, String label, int width, int height, Anchor anchor) {}
}
