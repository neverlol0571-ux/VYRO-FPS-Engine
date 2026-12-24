package studio.minereal.vyro;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Scales only VYRO's custom HUD render callbacks; vanilla HUD remains untouched. */
public final class HudScale {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("vyro-hud-scale.properties");
    private static final float MIN = 0.60f;
    private static final float MAX = 1.40f;
    private static final float STEP = 0.05f;
    private static float scale = 1.0f;

    private HudScale() {}

    public static void initialize() {
        if (!Files.isRegularFile(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            setScale(Float.parseFloat(properties.getProperty("scale", "1.0")), false);
        } catch (IOException | IllegalArgumentException exception) {
            VyroFpsEngine.LOGGER.warn("Could not load VYRO HUD scale; using 100%", exception);
            scale = 1.0f;
        }
    }

    public static float getScale() { return scale; }

    public static void adjust(float amount) {
        setScale(scale + amount, true);
    }

    public static void reset() {
        setScale(1.0f, true);
    }

    private static void setScale(float value, boolean persist) {
        if (!Float.isFinite(value)) value = 1.0f;
        scale = Math.max(MIN, Math.min(MAX, Math.round(value / STEP) * STEP));
        if (persist) save();
    }

    /** Apply a screen-centred transform to one VYRO HUD callback only. */
    public static void renderScaled(DrawContext context, Runnable renderer) {
        if (scale == 1.0f) {
            renderer.run();
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        float centerX = client.getWindow().getScaledWidth() / 2.0f;
        float centerY = client.getWindow().getScaledHeight() / 2.0f;
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        try {
            matrices.translate(centerX, centerY);
            matrices.scale(scale, scale);
            matrices.translate(-centerX, -centerY);
            renderer.run();
        } finally {
            matrices.popMatrix();
        }
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("scale", Float.toString(scale));
        try {
            Files.createDirectories(FILE.getParent());
            Path temporary = FILE.resolveSibling(FILE.getFileName() + ".tmp");
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "VYRO custom HUD scale");
            }
            try {
                Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            VyroFpsEngine.LOGGER.warn("Could not save VYRO HUD scale", exception);
            try {
                Files.deleteIfExists(FILE.resolveSibling(FILE.getFileName() + ".tmp"));
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
        }
    }
}

/** Small in-game settings screen for the custom HUD scale. */
final class HudScaleScreen extends Screen {
    private static final int ORANGE = 0xFFF97316;
    private int panelLeft;
    private int panelTop;
    private int panelWidth;

    HudScaleScreen() {
        super(Text.literal("VYRO HUD Scale"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xA9000000);
        panelWidth = Math.min(330, width - 24);
        panelLeft = (width - panelWidth) / 2;
        panelTop = height / 2 - 67;
        context.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 134, 0xF0111111);
        context.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 3, ORANGE);
        context.drawTextWithShadow(textRenderer, Text.literal("VYRO HUD SCALE"),
            panelLeft + 16, panelTop + 16, ORANGE);
        context.drawCenteredTextWithShadow(textRenderer,
            Text.literal(Math.round(HudScale.getScale() * 100) + "%"),
            width / 2, panelTop + 47, 0xFFFFFFFF);

        int trackLeft = panelLeft + 24;
        int trackRight = panelLeft + panelWidth - 24;
        int trackY = panelTop + 78;
        context.fill(trackLeft, trackY, trackRight, trackY + 4, 0xFF45404A);
        int knobX = trackLeft + Math.round((trackRight - trackLeft)
            * (HudScale.getScale() - 0.60f) / 0.80f);
        context.fill(trackLeft, trackY, knobX, trackY + 4, ORANGE);
        context.fill(knobX - 4, trackY - 4, knobX + 5, trackY + 8, 0xFFFFC08A);

        context.drawTextWithShadow(textRenderer, Text.literal("−  60%"), trackLeft, panelTop + 94, 0xFFBDB5C8);
        String maximum = "140%  +";
        context.drawTextWithShadow(textRenderer, Text.literal(maximum),
            trackRight - textRenderer.getWidth(maximum), panelTop + 94, 0xFFBDB5C8);
        context.drawCenteredTextWithShadow(textRenderer,
            Text.literal("← / → или колёсико мыши  •  R — сброс  •  ESC — выход"),
            width / 2, panelTop + 116, 0xFF9CA3AF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0 || click.button() == 1) {
            int trackLeft = panelLeft + 24;
            int trackRight = panelLeft + panelWidth - 24;
            int trackY = panelTop + 68;
            if (click.y() >= trackY && click.y() <= trackY + 22
                && click.x() >= trackLeft && click.x() <= trackRight) {
                float fraction = (float) ((click.x() - trackLeft) / (double) (trackRight - trackLeft));
                float value = 0.60f + fraction * 0.80f;
                HudScale.adjust(Math.round((value - HudScale.getScale()) / 0.05f) * 0.05f);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        HudScale.adjust(verticalAmount > 0 ? 0.05f : verticalAmount < 0 ? -0.05f : 0.0f);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_LEFT) { HudScale.adjust(-0.05f); return true; }
        if (input.key() == GLFW.GLFW_KEY_RIGHT) { HudScale.adjust(0.05f); return true; }
        if (input.key() == GLFW.GLFW_KEY_R) { HudScale.reset(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(null);
    }

    @Override
    public boolean shouldPause() { return false; }
}
