package studio.minereal.vyro;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Client-only saved waypoint list and navigation HUD. */
public final class Waypoints {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
        .resolve("vyro-waypoints.properties");
    private static final List<Point> POINTS = new ArrayList<>();
    private static boolean enabled;
    private static int selected;

    private Waypoints() {}

    public static void initialize() {
        load();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("vyrowaypoint")
                .then(ClientCommandManager.literal("add")
                    .then(ClientCommandManager.argument("name", StringArgumentType.word())
                        .executes(context -> {
                            MinecraftClient client = MinecraftClient.getInstance();
                            if (client.player == null || client.world == null) {
                                context.getSource().sendFeedback(Text.literal("Зайди в мир, чтобы сохранить текущую точку."));
                                return 0;
                            }
                            add(StringArgumentType.getString(context, "name"),
                                client.player.getX(), client.player.getY(), client.player.getZ(),
                                client.world.getRegistryKey().getValue().toString());
                            context.getSource().sendFeedback(Text.literal("Точка сохранена: " + POINTS.get(POINTS.size() - 1).label));
                            return 1;
                        })
                        .then(ClientCommandManager.argument("x", DoubleArgumentType.doubleArg())
                            .then(ClientCommandManager.argument("y", DoubleArgumentType.doubleArg())
                                .then(ClientCommandManager.argument("z", DoubleArgumentType.doubleArg())
                                    .executes(context -> {
                                        MinecraftClient client = MinecraftClient.getInstance();
                                        String dimension = client.world == null ? "" : client.world.getRegistryKey().getValue().toString();
                                        add(StringArgumentType.getString(context, "name"),
                                            DoubleArgumentType.getDouble(context, "x"),
                                            DoubleArgumentType.getDouble(context, "y"),
                                            DoubleArgumentType.getDouble(context, "z"), dimension);
                                        context.getSource().sendFeedback(Text.literal("Точка сохранена: " + POINTS.get(POINTS.size() - 1).label));
                                        return 1;
                                    })))))))
                .then(ClientCommandManager.literal("next").executes(context -> {
                    if (POINTS.isEmpty()) {
                        context.getSource().sendFeedback(Text.literal("Список точек пуст. Используй /vyrowaypoint add <имя>."));
                        return 0;
                    }
                    selected = (selected + 1) % POINTS.size();
                    save();
                    context.getSource().sendFeedback(Text.literal("Активная точка: " + POINTS.get(selected).label));
                    return 1;
                }))
                .then(ClientCommandManager.literal("remove").executes(context -> {
                    if (POINTS.isEmpty()) return 0;
                    Point removed = POINTS.remove(Math.min(selected, POINTS.size() - 1));
                    selected = POINTS.isEmpty() ? 0 : selected % POINTS.size();
                    save();
                    context.getSource().sendFeedback(Text.literal("Удалена точка: " + removed.label));
                    return 1;
                }))
                .then(ClientCommandManager.literal("list").executes(context -> {
                    context.getSource().sendFeedback(Text.literal("§6[VYRO] Сохранённые точки: " + POINTS.size()));
                    for (int i = 0; i < POINTS.size(); i++) {
                        Point point = POINTS.get(i);
                        context.getSource().sendFeedback(Text.literal((i == selected ? "§a▶ " : "§7• ")
                            + point.label + " — " + format(point.x) + " " + format(point.y) + " " + format(point.z)));
                    }
                    return 1;
                }))
                .then(ClientCommandManager.literal("hud").executes(context -> {
                    enabled = !enabled;
                    context.getSource().sendFeedback(Text.literal("VYRO Waypoints HUD: " + (enabled ? "ON" : "OFF")));
                    return 1;
                }))
            )
        );
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(VyroFpsEngine.MOD_ID, "waypoints_navigation"),
            Waypoints::render
        );
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    private static void add(String label, double x, double y, double z, String dimension) {
        String clean = label.replaceAll("[^A-Za-z0-9_\\-]", "_");
        if (clean.isBlank()) clean = "Point";
        POINTS.add(new Point(clean, x, y, z, dimension));
        selected = POINTS.size() - 1;
        save();
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (!enabled || POINTS.isEmpty()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;
        Point point = POINTS.get(Math.min(selected, POINTS.size() - 1));
        String dimension = client.world.getRegistryKey().getValue().toString();
        String heading = "VYRO  WAYPOINT  " + point.label;
        String line;
        if (!point.dimension.isEmpty() && !point.dimension.equals(dimension)) {
            line = "Другая размерность · " + format(point.x) + " " + format(point.y) + " " + format(point.z);
        } else {
            double dx = point.x - client.player.getX();
            double dy = point.y - client.player.getY();
            double dz = point.z - client.player.getZ();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double bearing = Math.toDegrees(Math.atan2(-dx, dz));
            String direction = compass(bearing);
            line = direction + " · " + Math.round(distance) + " м · XYZ "
                + format(point.x) + " " + format(point.y) + " " + format(point.z);
        }
        int width = Math.max(client.textRenderer.getWidth(heading), client.textRenderer.getWidth(line));
        int x = 8;
        int y = 62;
        context.fill(x - 5, y - 4, x + width + 7, y + 34, 0xB0101010);
        context.fill(x - 5, y - 4, x - 2, y + 34, 0xFFF97316);
        context.drawTextWithShadow(client.textRenderer, Text.literal(heading), x, y, 0xFFF97316);
        context.drawTextWithShadow(client.textRenderer, Text.literal(line), x, y + 16, 0xFFF5F5F5);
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
            int count = Math.min(256, Integer.parseInt(properties.getProperty("count", "0")));
            for (int i = 0; i < count; i++) {
                String prefix = "point." + i + ".";
                POINTS.add(new Point(properties.getProperty(prefix + "name", "Point" + (i + 1)),
                    Double.parseDouble(properties.getProperty(prefix + "x", "0")),
                    Double.parseDouble(properties.getProperty(prefix + "y", "0")),
                    Double.parseDouble(properties.getProperty(prefix + "z", "0")),
                    properties.getProperty(prefix + "dimension", "")));
            }
            selected = POINTS.isEmpty() ? 0 : Math.floorMod(Integer.parseInt(properties.getProperty("selected", "0")), POINTS.size());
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
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "VYRO local waypoints");
            }
        } catch (IOException exception) {
            VyroFpsEngine.LOGGER.warn("Could not save VYRO waypoints", exception);
        }
    }

    private record Point(String label, double x, double y, double z, String dimension) {}
}
