package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;

/** Client-only saved waypoint list and navigation HUD. */
public final class Waypoints {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
        .resolve("vyro-waypoints.properties");
    public static final int MAX_WAYPOINTS = 256;
    private static final List<Point> POINTS = new ArrayList<>();
    private static boolean enabled;
    private static int selected;

    private Waypoints() {}

    public static void initialize() {
        load();
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(VyroFpsEngine.MOD_ID, "waypoints_navigation"),
            Waypoints::render
        );
    }

    /** Adds a coordinate entered in the graphical VYRO waypoint panel. */
    public static boolean addCoordinates(String input) {
        if (input == null || MinecraftClient.getInstance().world == null) return false;
        String[] values = input.trim().split("[,\\s]+");
        if (values.length < 3 || POINTS.size() >= MAX_WAYPOINTS) return false;
        try {
            int coordinateStart = values.length - 3;
            double x = Double.parseDouble(values[coordinateStart]);
            double y = Double.parseDouble(values[coordinateStart + 1]);
            double z = Double.parseDouble(values[coordinateStart + 2]);
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || Math.abs(x) > 30_000_000 || Math.abs(z) > 30_000_000) return false;
            String name = coordinateStart == 0
                ? "Метка_" + (POINTS.size() + 1)
                : sanitizeName(String.join("_", Arrays.copyOf(values, coordinateStart)));
            add(name, x, y, z,
                MinecraftClient.getInstance().world.getRegistryKey().getValue().toString());
            return true;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    /** Updates an existing named point in the same dimension, avoiding duplicate recovery markers. */
    public static boolean addOrUpdateNamedCoordinates(String name, double x, double y, double z, String dimension) {
        if (MinecraftClient.getInstance().world == null || !Double.isFinite(x) || !Double.isFinite(y)
            || !Double.isFinite(z) || Math.abs(x) > 30_000_000 || Math.abs(z) > 30_000_000) return false;
        String safeDimension = dimension == null ? "" : dimension.trim();
        if (safeDimension.length() > 128 || safeDimension.chars().anyMatch(Character::isISOControl)) return false;
        String cleanName = sanitizeName(name);
        for (int i = 0; i < POINTS.size(); i++) {
            Point point = POINTS.get(i);
            if (point.label.equals(cleanName) && point.dimension.equals(safeDimension)) {
                POINTS.set(i, new Point(cleanName, x, y, z, safeDimension));
                selected = i;
                save();
                return true;
            }
        }
        if (POINTS.size() >= MAX_WAYPOINTS) return false;
        add(cleanName, x, y, z, safeDimension);
        return true;
    }

    /** Adds a named local waypoint, including one originating from a saved death position. */
    public static boolean addNamedCoordinates(String name, double x, double y, double z, String dimension) {
        if (MinecraftClient.getInstance().world == null || POINTS.size() >= MAX_WAYPOINTS
            || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
            || Math.abs(x) > 30_000_000 || Math.abs(z) > 30_000_000) return false;
        String safeDimension = dimension == null ? "" : dimension.trim();
        if (safeDimension.length() > 128 || safeDimension.chars().anyMatch(Character::isISOControl)) return false;
        add(name, x, y, z, safeDimension);
        return true;
    }

    public static int getWaypointCount() {
        return POINTS.size();
    }

    /** Chunk-relative map markers for points in the current dimension. */
    public static List<int[]> getMapOffsets() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return List.of();
        String dimension = client.world.getRegistryKey().getValue().toString();
        int playerChunkX = client.player.getChunkPos().x;
        int playerChunkZ = client.player.getChunkPos().z;
        List<int[]> offsets = new ArrayList<>();
        for (int i = 0; i < POINTS.size(); i++) {
            Point point = POINTS.get(i);
            if (!point.dimension.isEmpty() && !point.dimension.equals(dimension)) continue;
            int chunkX = ((int) Math.floor(point.x)) >> 4;
            int chunkZ = ((int) Math.floor(point.z)) >> 4;
            int subX = Math.floorMod((int) Math.floor(point.x), 16) / 4;
            int subZ = Math.floorMod((int) Math.floor(point.z), 16) / 4;
            offsets.add(new int[]{chunkX - playerChunkX, chunkZ - playerChunkZ,
                subX, subZ, i == selected ? 1 : 0});
        }
        return offsets;
    }

    public static String getWaypointSummary(int index) {
        if (index < 0 || index >= POINTS.size()) return "";
        Point point = POINTS.get(index);
        String name = point.label.length() > 14 ? point.label.substring(0, 14) + "…" : point.label;
        return name + "  " + format(point.x) + " " + format(point.y) + " " + format(point.z);
    }

    /** Compact distance suffix for the waypoint manager; other dimensions are clearly separated. */
    public static String getWaypointDistanceSummary(int index) {
        if (index < 0 || index >= POINTS.size()) return "";
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return "";
        Point point = POINTS.get(index);
        String currentDimension = client.world.getRegistryKey().getValue().toString();
        if (!point.dimension.isEmpty() && !point.dimension.equals(currentDimension)) {
            return " · ДРУГОЕ ИЗМЕРЕНИЕ";
        }
        double dx = point.x - client.player.getX();
        double dy = point.y - client.player.getY();
        double dz = point.z - client.player.getZ();
        return " · " + Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz)) + "м";
    }

    /** Sorts current-dimension waypoints by distance while preserving the active point. */
    public static void sortByDistance() {
        if (POINTS.size() < 2) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        Point active = POINTS.get(Math.min(selected, POINTS.size() - 1));
        String currentDimension = client.world.getRegistryKey().getValue().toString();
        double playerX = client.player.getX();
        double playerY = client.player.getY();
        double playerZ = client.player.getZ();
        POINTS.sort(Comparator
            .comparingInt((Point point) -> point.dimension.isEmpty()
                || point.dimension.equals(currentDimension) ? 0 : 1)
            .thenComparingDouble(point -> {
                double dx = point.x - playerX;
                double dy = point.y - playerY;
                double dz = point.z - playerZ;
                return dx * dx + dy * dy + dz * dz;
            })
            .thenComparing(point -> point.label, String.CASE_INSENSITIVE_ORDER));
        selected = POINTS.indexOf(active);
        if (selected < 0) selected = 0;
        save();
    }

    public static String getWaypointDimensionStatus(int index) {
        if (index < 0 || index >= POINTS.size()) return "НЕТ ВЫБРАННОЙ МЕТКИ";
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return "МИР НЕ ЗАГРУЖЕН";
        String current = client.world.getRegistryKey().getValue().toString();
        String saved = POINTS.get(index).dimension;
        return saved.isEmpty() || saved.equals(current) ? "ТЕКУЩЕЕ ИЗМЕРЕНИЕ" : "ДРУГАЯ РАЗМЕРНОСТЬ";
    }

    public static void select(int index) {
        if (index < 0 || index >= POINTS.size()) return;
        selected = index;
        save();
    }

    public static int getSelectedIndex() {
        return selected;
    }

    /** Returns the selected point in the same editable format accepted by the waypoint input. */
    public static String getSelectedCoordinatesInput() {
        if (POINTS.isEmpty()) return "";
        Point point = POINTS.get(Math.min(selected, POINTS.size() - 1));
        return point.label + " " + format(point.x) + " " + format(point.y) + " " + format(point.z);
    }

    /** Plain-text export of the selected point, suitable for sharing or pasting into the add field. */
    public static String getSelectedExportLine() {
        if (POINTS.isEmpty()) return "";
        Point point = POINTS.get(Math.min(selected, POINTS.size() - 1));
        return point.label + " " + format(point.x) + " " + format(point.y) + " " + format(point.z);
    }

    /** Complete portable backup text; each line preserves the point's dimension as a final field. */
    public static String exportAll() {
        StringBuilder output = new StringBuilder("# VYRO WAYPOINTS v1\n");
        for (Point point : POINTS) {
            output.append(point.label).append(' ')
                .append(format(point.x)).append(' ')
                .append(format(point.y)).append(' ')
                .append(format(point.z)).append(" | ")
                .append(point.dimension).append('\n');
        }
        return output.toString();
    }

    /** Edits the selected point without changing its saved dimension. */
    public static boolean updateSelectedCoordinates(String input) {
        if (input == null || POINTS.isEmpty()) return false;
        String[] values = input.trim().split("[,\\s]+");
        if (values.length < 3) return false;
        try {
            int coordinateStart = values.length - 3;
            double x = Double.parseDouble(values[coordinateStart]);
            double y = Double.parseDouble(values[coordinateStart + 1]);
            double z = Double.parseDouble(values[coordinateStart + 2]);
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || Math.abs(x) > 30_000_000 || Math.abs(z) > 30_000_000) return false;
            Point previous = POINTS.get(Math.min(selected, POINTS.size() - 1));
            String name = coordinateStart == 0 ? previous.label
                : sanitizeName(String.join("_", Arrays.copyOf(values, coordinateStart)));
            POINTS.set(selected, new Point(name, x, y, z, previous.dimension));
            save();
            return true;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    public static void removeSelected() {
        if (POINTS.isEmpty()) return;
        POINTS.remove(Math.min(selected, POINTS.size() - 1));
        selected = POINTS.isEmpty() ? 0 : Math.min(selected, POINTS.size() - 1);
        save();
    }

    public static void selectNext() {
        if (POINTS.isEmpty()) return;
        selected = (selected + 1) % POINTS.size();
        save();
    }

    public static void selectPrevious() {
        if (POINTS.isEmpty()) return;
        selected = Math.floorMod(selected - 1, POINTS.size());
        save();
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    private static void add(String label, double x, double y, double z, String dimension) {
        String clean = sanitizeName(label);
        POINTS.add(new Point(clean, x, y, z, dimension));
        selected = POINTS.size() - 1;
        save();
    }

    private static String sanitizeName(String value) {
        String clean = value == null ? "" : value.replaceAll("[^\\p{L}\\p{N}_\\-]", "_").trim();
        if (clean.isBlank()) clean = "Point";
        return clean.length() > 32 ? clean.substring(0, 32) : clean;
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (!enabled || POINTS.isEmpty()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;
        Point point = POINTS.get(Math.min(selected, POINTS.size() - 1));
        String dimension = client.world.getRegistryKey().getValue().toString();
        String shortLabel = point.label.length() > 14
            ? point.label.substring(0, 14) + "…" : point.label;
        String heading = "VYRO  WAYPOINT  " + (selected + 1) + "/" + POINTS.size() + "  " + shortLabel;
        String line;
        String details;
        if (!point.dimension.isEmpty() && !point.dimension.equals(dimension)) {
            line = "Другая размерность";
            details = "XYZ " + format(point.x) + " " + format(point.y) + " " + format(point.z);
        } else {
            double dx = point.x - client.player.getX();
            double dy = point.y - client.player.getY();
            double dz = point.z - client.player.getZ();
            double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double bearing = Math.toDegrees(Math.atan2(-dx, dz));
            String direction = compass(bearing);
            String proximity = distance <= 4.0 ? " • ЦЕЛЬ ДОСТИГНУТА"
                : distance <= 16.0 ? " • РЯДОМ" : "";
            line = direction + " · " + Math.round(horizontalDistance) + " м" + proximity;
            details = "ΔY " + (dy >= 0 ? "+" : "") + format(dy) + " · XYZ "
                + format(point.x) + " " + format(point.y) + " " + format(point.z);
        }
        // Reserve space for the minimap on narrow screens and trim long labels
        // before measuring the navigation panel.
        int screenWidth = client.getWindow().getScaledWidth();
        int leftClearance = MiniMapHud.isEnabled() ? 130 : 8;
        int maxTextWidth = Math.max(80, screenWidth - leftClearance - 20);
        heading = client.textRenderer.trimToWidth(heading, maxTextWidth);
        line = client.textRenderer.trimToWidth(line, maxTextWidth);
        details = client.textRenderer.trimToWidth(details, maxTextWidth);
        int width = Math.max(client.textRenderer.getWidth(heading),
            Math.max(client.textRenderer.getWidth(line), client.textRenderer.getWidth(details)));
        // Keep navigation separate from the top-left minimap and its XYZ input panel.
        int x = Math.max(leftClearance, screenWidth - width - 13);
        int y = 8;
        context.fill(x - 5, y - 4, x + width + 7, y + 62, 0xB0101010);
        context.fill(x - 5, y - 4, x - 2, y + 62, 0xFFF97316);
        context.drawTextWithShadow(client.textRenderer, Text.literal(heading), x, y, 0xFFF97316);
        context.drawTextWithShadow(client.textRenderer, Text.literal(line), x, y + 16, 0xFFF5F5F5);
        context.drawTextWithShadow(client.textRenderer, Text.literal(details), x, y + 32, 0xFFE5E7EB);
        double distance = point.dimension.isEmpty() || point.dimension.equals(dimension)
            ? Math.sqrt(Math.pow(point.x - client.player.getX(), 2)
                + Math.pow(point.y - client.player.getY(), 2)
                + Math.pow(point.z - client.player.getZ(), 2))
            : Double.POSITIVE_INFINITY;
        int barWidth = Math.max(24, Math.min(120, width));
        int barColor = distance <= 4.0 ? 0xFFA3E635 : distance <= 16.0 ? 0xFF22C55E : 0xFFF97316;
        context.fill(x, y + 52, x + barWidth, y + 56, 0xFF383838);
        if (Double.isFinite(distance)) {
            int fillWidth = (int) Math.round(barWidth * (1.0 - Math.min(1.0, distance / 64.0)));
            if (fillWidth > 0) context.fill(x, y + 52, x + fillWidth, y + 56, barColor);
        }
    }

    private static String compass(double degrees) {
        String[] directions = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};
        int index = (int) Math.round(((degrees % 360 + 360) % 360) / 45.0) % 8;
        return directions[index];
    }

    private static String format(double value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    private static void load() {
        if (!Files.isRegularFile(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            int count;
            try {
                count = Math.max(0, Math.min(MAX_WAYPOINTS, Integer.parseInt(properties.getProperty("count", "0"))));
            } catch (NumberFormatException exception) {
                VyroFpsEngine.LOGGER.warn("Invalid VYRO waypoint count; recovering saved point entries");
                count = MAX_WAYPOINTS;
            }
            for (int i = 0; i < count; i++) {
                String prefix = "point." + i + ".";
                if (!properties.containsKey(prefix + "x") && !properties.containsKey(prefix + "y")
                    && !properties.containsKey(prefix + "z")) break;
                try {
                    double x = Double.parseDouble(properties.getProperty(prefix + "x", "NaN"));
                    double y = Double.parseDouble(properties.getProperty(prefix + "y", "NaN"));
                    double z = Double.parseDouble(properties.getProperty(prefix + "z", "NaN"));
                    if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                        || Math.abs(x) > 30_000_000 || Math.abs(z) > 30_000_000) {
                        VyroFpsEngine.LOGGER.warn("Skipping invalid VYRO waypoint at index {}", i);
                        continue;
                    }
                    String name = sanitizeName(properties.getProperty(prefix + "name", "Point" + (i + 1)));
                    String dimension = properties.getProperty(prefix + "dimension", "");
                    if (dimension.length() > 128 || dimension.chars().anyMatch(Character::isISOControl)) dimension = "";
                    POINTS.add(new Point(name, x, y, z, dimension));
                } catch (NumberFormatException exception) {
                    VyroFpsEngine.LOGGER.warn("Skipping malformed VYRO waypoint at index {}", i);
                }
            }
            if (POINTS.isEmpty()) {
                selected = 0;
            } else {
                try {
                    selected = Math.floorMod(
                        Integer.parseInt(properties.getProperty("selected", "0")), POINTS.size());
                } catch (NumberFormatException exception) {
                    selected = 0;
                    VyroFpsEngine.LOGGER.warn("Invalid selected VYRO waypoint index; using the first point");
                }
            }
        } catch (IOException | NumberFormatException exception) {
            POINTS.clear();
            selected = 0;
            VyroFpsEngine.LOGGER.warn("Could not load VYRO waypoints", exception);
        }
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("count", Integer.toString(POINTS.size()));
        properties.setProperty("selected", Integer.toString(selected));
        for (int i = 0; i < POINTS.size(); i++) {
            Point point = POINTS.get(i);
            String prefix = "point." + i + ".";
            properties.setProperty(prefix + "name", point.label);
            properties.setProperty(prefix + "x", Double.toString(point.x));
            properties.setProperty(prefix + "y", Double.toString(point.y));
            properties.setProperty(prefix + "z", Double.toString(point.z));
            properties.setProperty(prefix + "dimension", point.dimension);
        }
        Path temporary = null;
        try {
            Path directory = FILE.getParent();
            Files.createDirectories(directory);
            temporary = Files.createTempFile(directory, "vyro-waypoints-", ".tmp");
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "VYRO local waypoints");
            }
            try {
                Files.move(temporary, FILE, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            VyroFpsEngine.LOGGER.warn("Could not save VYRO waypoints", exception);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException exception) {
                    VyroFpsEngine.LOGGER.debug("Could not remove temporary VYRO waypoint file", exception);
                }
            }
        }
    }

    private record Point(String label, double x, double y, double z, String dimension) {}
}
