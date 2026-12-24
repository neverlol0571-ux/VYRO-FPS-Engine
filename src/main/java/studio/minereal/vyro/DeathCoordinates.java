package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
import java.util.Properties;

/** Stores the last locally observed death position; no network or server data is used. */
public final class DeathCoordinates {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
        .resolve("vyro-death-coordinates.properties");
    private static boolean enabled;
    private static boolean deathCaptured;
    private static String worldId = "";
    private static int deathX;
    private static int deathY;
    private static int deathZ;
    private static boolean hasPosition;

    private DeathCoordinates() {}

    public static void initialize() {
        load();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) {
                deathCaptured = false;
                return;
            }
            String currentWorld = client.world.getRegistryKey().getValue().toString();
            if (client.player.getHealth() <= 0.0F && !deathCaptured) {
                deathX = client.player.getBlockX();
                deathY = client.player.getBlockY();
                deathZ = client.player.getBlockZ();
                worldId = currentWorld;
                hasPosition = true;
                deathCaptured = true;
                save();
            } else if (client.player.getHealth() > 0.0F) {
                deathCaptured = false;
            }
        });
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(VyroFpsEngine.MOD_ID, "death_coordinates"),
            DeathCoordinates::render
        );
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    /** Copies the last death position into the normal waypoint list for navigation. */
    public static boolean addAsWaypoint() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!hasPosition || client.world == null) return false;
        String currentWorld = client.world.getRegistryKey().getValue().toString();
        if (!worldId.equals(currentWorld)) return false;
        return Waypoints.addOrUpdateNamedCoordinates("Последняя_смерть", deathX, deathY, deathZ, worldId);
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (!enabled || !hasPosition) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;
        String currentWorld = client.world.getRegistryKey().getValue().toString();
        if (!worldId.equals(currentWorld)) return;

        String title = "VYRO  LAST DEATH";
        String coords = "X " + deathX + "   Y " + deathY + "   Z " + deathZ;
        int width = Math.max(client.textRenderer.getWidth(title), client.textRenderer.getWidth(coords));
        int right = client.getWindow().getScaledWidth() - 8;
        int x = right - width - 12;
        int y = 8;
        context.fill(x - 5, y - 4, right + 5, y + 29, 0xB0101010);
        context.fill(x - 5, y - 4, x - 2, y + 29, 0xFFF97316);
        context.drawTextWithShadow(client.textRenderer, Text.literal(title), x, y, 0xFFF97316);
        context.drawTextWithShadow(client.textRenderer, Text.literal(coords), x, y + 14, 0xFFF5F5F5);
    }

    private static void load() {
        if (!Files.isRegularFile(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            worldId = properties.getProperty("world", "");
            deathX = Integer.parseInt(properties.getProperty("x", "0"));
            deathY = Integer.parseInt(properties.getProperty("y", "0"));
            deathZ = Integer.parseInt(properties.getProperty("z", "0"));
            hasPosition = !worldId.isBlank() && worldId.length() <= 128
                && !worldId.chars().anyMatch(Character::isISOControl)
                && Math.abs((long) deathX) <= 30_000_000L
                && Math.abs((long) deathZ) <= 30_000_000L
                && Boolean.parseBoolean(properties.getProperty("present", "false"));
        } catch (IOException | NumberFormatException exception) {
            VyroFpsEngine.LOGGER.warn("Could not load VYRO death coordinates", exception);
            hasPosition = false;
        }
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("world", worldId);
        properties.setProperty("x", Integer.toString(deathX));
        properties.setProperty("y", Integer.toString(deathY));
        properties.setProperty("z", Integer.toString(deathZ));
        properties.setProperty("present", Boolean.toString(hasPosition));
        Path temporary = null;
        try {
            Path directory = FILE.getParent();
            Files.createDirectories(directory);
            temporary = Files.createTempFile(directory, "vyro-death-", ".tmp");
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "VYRO FPS Engine local death coordinates");
            }
            try {
                Files.move(temporary, FILE, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            VyroFpsEngine.LOGGER.warn("Could not save VYRO death coordinates", exception);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException exception) {
                    VyroFpsEngine.LOGGER.debug("Could not remove temporary VYRO death file", exception);
                }
            }
        }
    }
}
