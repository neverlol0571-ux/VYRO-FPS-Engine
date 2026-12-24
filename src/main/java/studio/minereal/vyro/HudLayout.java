package studio.minereal.vyro;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Persistent normalized positions for movable VYRO HUD panels. */
public final class HudLayout {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("vyro-hud-layout.properties");
    private static final Properties POSITIONS = new Properties();

    private HudLayout() {}

    public static void initialize() {
        if (!Files.isRegularFile(FILE)) return;
        try (InputStream input = Files.newInputStream(FILE)) {
            POSITIONS.load(input);
        } catch (IOException | IllegalArgumentException exception) {
            POSITIONS.clear();
            VyroFpsEngine.LOGGER.warn("Could not load VYRO HUD layout; using defaults", exception);
        }
    }

    public static int[] position(String id, int defaultX, int defaultY,
                                 int elementWidth, int elementHeight,
                                 int screenWidth, int screenHeight) {
        double nx = read(id + ".x", Double.NaN);
        double ny = read(id + ".y", Double.NaN);
        int maxX = Math.max(0, screenWidth - elementWidth);
        int maxY = Math.max(0, screenHeight - elementHeight);
        int x = Double.isFinite(nx) ? (int) Math.round(nx * maxX) : defaultX;
        int y = Double.isFinite(ny) ? (int) Math.round(ny * maxY) : defaultY;
        return new int[] { clamp(x, 0, maxX), clamp(y, 0, maxY) };
    }

    public static void setPosition(String id, int x, int y, int elementWidth,
                                   int elementHeight, int screenWidth, int screenHeight) {
        int maxX = Math.max(1, screenWidth - elementWidth);
        int maxY = Math.max(1, screenHeight - elementHeight);
        POSITIONS.setProperty(id + ".x", Double.toString(clamp(x, 0, maxX) / (double) maxX));
        POSITIONS.setProperty(id + ".y", Double.toString(clamp(y, 0, maxY) / (double) maxY));
    }

    /** Persist the latest in-memory layout once a drag operation is complete. */
    public static void savePositions() {
        save();
    }

    public static boolean snapEnabled() {
        return Boolean.parseBoolean(POSITIONS.getProperty("snap_enabled", "true"));
    }

    public static void setSnapEnabled(boolean enabled) {
        POSITIONS.setProperty("snap_enabled", Boolean.toString(enabled));
        save();
    }

    public static void reset() {
        POSITIONS.clear();
        save();
    }

    private static double read(String key, double fallback) {
        try {
            double value = Double.parseDouble(POSITIONS.getProperty(key, ""));
            return Double.isFinite(value) ? Math.max(0.0, Math.min(1.0, value)) : fallback;
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Path temporary = FILE.resolveSibling(FILE.getFileName() + ".tmp");
            try (OutputStream output = Files.newOutputStream(temporary)) {
                POSITIONS.store(output, "VYRO draggable HUD positions (normalized)");
            }
            try {
                Files.move(temporary, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporary, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            VyroFpsEngine.LOGGER.warn("Could not save VYRO HUD layout", exception);
            try {
                Files.deleteIfExists(FILE.resolveSibling(FILE.getFileName() + ".tmp"));
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
        }
    }
}
