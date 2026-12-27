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
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        VyroUiTheme.backdrop(context, width, height, VyroUiTheme.effectsEnabled());
        panelWidth = Math.max(140, Math.min(330, width - 16));
        panelLeft = (width - panelWidth) / 2;
        panelTop = Math.max(6, Math.min(height - 140, height / 2 - 67));
        VyroUiTheme.panel(context, panelLeft, panelTop, panelWidth, 134);
        context.drawTextWithShadow(textRenderer, Text.literal("VYRO  /  HUD SCALE"),
            panelLeft + 14, panelTop + 13, VyroUiTheme.ORANGE);
        context.drawCenteredTextWithShadow(textRenderer,
            Text.literal(Math.round(HudScale.getScale() * 100) + "%"),
            width / 2, panelTop + 43, VyroUiTheme.TEXT);

        int trackLeft = panelLeft + 24;
        int trackRight = panelLeft + panelWidth - 24;
        int trackY = panelTop + 78;
        VyroUiTheme.card(context, trackLeft, trackY - 5, trackRight - trackLeft, 14, false);
        context.fill(trackLeft + 2, trackY, trackRight - 2, trackY + 4, 0xFF393342);
        int knobX = trackLeft + Math.round((trackRight - trackLeft)
            * (HudScale.getScale() - 0.60f) / 0.80f);
        context.fill(trackLeft + 2, trackY, knobX, trackY + 4, VyroUiTheme.PURPLE);
        context.fill(knobX - 4, trackY - 4, knobX + 5, trackY + 8, VyroUiTheme.ORANGE);

        context.drawTextWithShadow(textRenderer, Text.literal("−  60%"),
            trackLeft, panelTop + 96, VyroUiTheme.MUTED);
        String maximum = "140%  +";
        context.drawTextWithShadow(textRenderer, Text.literal(maximum),
            trackRight - textRenderer.getWidth(maximum), panelTop + 96, VyroUiTheme.MUTED);
        context.drawCenteredTextWithShadow(textRenderer,
            Text.literal("← / → или колёсико  ·  R — сброс  ·  ESC — выход"),
            width / 2, panelTop + 116, VyroUiTheme.MUTED);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0 || click.button() == 1) {
            int trackLeft = panelLeft + 24;
            int trackRight = panelLeft + panelWidth - 24;
            int trackY = panelTop + 78;
            if (click.y() >= trackY - 8 && click.y() <= trackY + 12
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
