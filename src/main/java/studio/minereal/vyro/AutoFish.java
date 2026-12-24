package studio.minereal.vyro;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.sound.SoundEvents;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/**
 * Client-side AutoFish. Uses the same server splash sound signal as Aoba,
 * but only reacts to the local player's own fishing bobber.
 */
public final class AutoFish {
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir()
        .resolve("vyro-autofish.properties");
    private static boolean initialized;
    private static boolean enabled;
    private static boolean autoSwitch = true;
    private static boolean autoToggle;
    private static long lastSplashNanos;

    private AutoFish() {}

    public static void initialize() {
        if (initialized) return;
        initialized = true;
        load();
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        lastSplashNanos = 0L;
        if (value) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null && !selectRod(client)) {
                if (autoToggle) enabled = false;
            }
        }
    }

    public static boolean isEnabled() { return enabled; }
    public static boolean isAutoSwitch() { return autoSwitch; }
    public static boolean isAutoToggle() { return autoToggle; }

    public static void setAutoSwitch(boolean value) {
        autoSwitch = value;
        save();
    }

    public static void setAutoToggle(boolean value) {
        autoToggle = value;
        save();
    }

    /** Called from the packet mixin on the Minecraft client thread. */
    public static void onPlaySound(PlaySoundS2CPacket packet) {
        if (!enabled || packet.getSound().value() != SoundEvents.ENTITY_FISHING_BOBBER_SPLASH) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.interactionManager == null
            || client.currentScreen != null || client.player.fishHook == null) return;

        // Ignore splash packets belonging to other players' bobbers.
        double dx = client.player.fishHook.getX() - packet.getX();
        double dy = client.player.fishHook.getY() - packet.getY();
        double dz = client.player.fishHook.getZ() - packet.getZ();
        if (dx * dx + dy * dy + dz * dz > 16.0) return;

        long now = System.nanoTime();
        if (now - lastSplashNanos < 750_000_000L) return;
        lastSplashNanos = now;

        if (autoSwitch && !selectRod(client)) {
            if (autoToggle) enabled = false;
            return;
        }
        if (!client.player.getMainHandStack().isOf(Items.FISHING_ROD)) return;

        // First interaction reels in; the second casts again, matching Aoba's flow.
        client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
        client.player.swingHand(Hand.MAIN_HAND);
        client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
        client.player.swingHand(Hand.MAIN_HAND);
    }

    private static boolean selectRod(MinecraftClient client) {
        if (client.player == null) return false;
        if (client.player.getMainHandStack().isOf(Items.FISHING_ROD)) return true;
        if (!autoSwitch) return false;

        for (int slot = 0; slot < 9; slot++) {
            if (client.player.getInventory().getStack(slot).isOf(Items.FISHING_ROD)) {
                client.player.getInventory().setSelectedSlot(slot);
                return true;
            }
        }
        return false;
    }

    private static void load() {
        if (!Files.isRegularFile(CONFIG)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(CONFIG)) {
            properties.load(input);
            autoSwitch = Boolean.parseBoolean(properties.getProperty("auto_switch", "true"));
            autoToggle = Boolean.parseBoolean(properties.getProperty("auto_toggle", "false"));
        } catch (IOException exception) {
            autoSwitch = true;
            autoToggle = false;
            VyroFpsEngine.LOGGER.warn("Could not load AutoFish settings; using defaults", exception);
        }
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("auto_switch", Boolean.toString(autoSwitch));
        properties.setProperty("auto_toggle", Boolean.toString(autoToggle));
        Path temporary = CONFIG.resolveSibling(CONFIG.getFileName() + ".tmp");
        try {
            Files.createDirectories(CONFIG.getParent());
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "VYRO AutoFish settings");
            }
            try {
                Files.move(temporary, CONFIG, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporary, CONFIG, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            VyroFpsEngine.LOGGER.warn("Could not save AutoFish settings", exception);
        } finally {
            try { Files.deleteIfExists(temporary); } catch (IOException ignored) { }
        }
    }
}
