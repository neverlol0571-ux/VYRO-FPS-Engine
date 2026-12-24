package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
 * Client-side AutoFish. Uses the server splash sound signal and only reacts
 * to the local player's own fishing bobber. Reel-in and recast are separated
 * across client ticks so the second interaction cannot race the first packet.
 */
public final class AutoFish {
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir()
        .resolve("vyro-autofish.properties");
    private static final long SPLASH_DEBOUNCE_NANOS = 750_000_000L;
    private static final long RECAST_DELAY_NANOS = 250_000_000L;
    private static boolean initialized;
    private static boolean enabled;
    private static boolean autoSwitch = true;
    private static boolean autoToggle;
    private static long lastSplashNanos;
    private static long recastAtNanos;
    private static boolean reelPending;
    private static boolean recastPending;

    private AutoFish() {}

    public static void initialize() {
        if (initialized) return;
        initialized = true;
        load();
        ClientTickEvents.END_CLIENT_TICK.register(AutoFish::tick);
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        clearPendingActions();
        if (value) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null && !selectRod(client) && autoToggle) enabled = false;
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

    /** Packet callback; all world and inventory access is marshalled to the client thread. */
    public static void onPlaySound(PlaySoundS2CPacket packet) {
        if (packet.getSound().value() != SoundEvents.ENTITY_FISHING_BOBBER_SPLASH) return;
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> queueSplash(client, packet));
    }

    private static void queueSplash(MinecraftClient client, PlaySoundS2CPacket packet) {
        if (!enabled || client.player == null || client.world == null
            || client.interactionManager == null || client.currentScreen != null
            || client.player.fishHook == null || reelPending || recastPending) return;

        double dx = client.player.fishHook.getX() - packet.getX();
        double dy = client.player.fishHook.getY() - packet.getY();
        double dz = client.player.fishHook.getZ() - packet.getZ();
        if (dx * dx + dy * dy + dz * dz > 16.0) return;

        long now = System.nanoTime();
        if (now - lastSplashNanos < SPLASH_DEBOUNCE_NANOS) return;
        if (autoSwitch && !selectRod(client)) {
            if (autoToggle) setEnabled(false);
            return;
        }
        if (!client.player.getMainHandStack().isOf(Items.FISHING_ROD)) return;

        lastSplashNanos = now;
        reelPending = true;
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
            || client.interactionManager == null || client.currentScreen != null) {
            clearPendingActions();
            return;
        }

        long now = System.nanoTime();
        if (reelPending) {
            if (!client.player.getMainHandStack().isOf(Items.FISHING_ROD)
                && (!autoSwitch || !selectRod(client))) {
                clearPendingActions();
                if (autoToggle) setEnabled(false);
                return;
            }
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            client.player.swingHand(Hand.MAIN_HAND);
            reelPending = false;
            recastPending = true;
            recastAtNanos = now + RECAST_DELAY_NANOS;
            return;
        }

        if (recastPending && now >= recastAtNanos) {
            if (!client.player.getMainHandStack().isOf(Items.FISHING_ROD)
                && (!autoSwitch || !selectRod(client))) {
                clearPendingActions();
                if (autoToggle) setEnabled(false);
                return;
            }
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            client.player.swingHand(Hand.MAIN_HAND);
            recastPending = false;
            recastAtNanos = 0L;
        }
    }

    private static void clearPendingActions() {
        reelPending = false;
        recastPending = false;
        recastAtNanos = 0L;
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
