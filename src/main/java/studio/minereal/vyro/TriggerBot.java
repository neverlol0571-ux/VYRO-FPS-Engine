package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.UUID;

/**
 * Client-side trigger helper. It only issues the ordinary Minecraft attack
 * action against a player entity already selected by the vanilla crosshair.
 */
public final class TriggerBot {
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir()
        .resolve("vyro-trigger-bot.properties");
    private static boolean initialized;
    private static boolean enabled;
    // Module availability and automatic-hit permission are deliberately independent.
    private static boolean autoAttackEnabled = true;
    private static int delayMs = 50;
    private static UUID trackedTarget;
    private static long targetSinceNanos;
    private static long nextAttackNanos;

    private TriggerBot() {}

    public static void initialize() {
        if (initialized) return;
        initialized = true;
        load();
        ClientTickEvents.END_CLIENT_TICK.register(TriggerBot::tick);
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        trackedTarget = null;
        targetSinceNanos = 0L;
        nextAttackNanos = 0L;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean isAutoAttackEnabled() {
        return autoAttackEnabled;
    }

    public static void setAutoAttackEnabled(boolean value) {
        autoAttackEnabled = value;
        trackedTarget = null;
        targetSinceNanos = 0L;
        nextAttackNanos = 0L;
        save();
    }

    public static int getDelayMs() {
        return delayMs;
    }

    public static void setDelayMs(int value) {
        delayMs = Math.max(0, Math.min(200, value));
        save();
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || !autoAttackEnabled || client.player == null || client.world == null
            || client.interactionManager == null || client.currentScreen != null
           ) {
            trackedTarget = null;
            targetSinceNanos = 0L;
            return;
        }

        if (!(client.crosshairTarget instanceof EntityHitResult hit)
            || !(hit.getEntity() instanceof PlayerEntity target)
            || target == client.player || !target.isAlive()
            || target.isSpectator() || client.player.isSpectator()) {
            trackedTarget = null;
            targetSinceNanos = 0L;
            return;
        }

        long now = System.nanoTime();
        UUID targetId = target.getUuid();
        if (!targetId.equals(trackedTarget)) {
            trackedTarget = targetId;
            targetSinceNanos = now;
            return;
        }

        long delayNanos = delayMs * 1_000_000L;
        if (now - targetSinceNanos < delayNanos || now < nextAttackNanos) return;
        if (client.player.getAttackCooldownProgress(0.0F) < 1.0F) return;

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        nextAttackNanos = now + 50_000_000L;
        targetSinceNanos = now;
    }

    private static void load() {
        if (!Files.isRegularFile(CONFIG)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(CONFIG)) {
            properties.load(input);
            delayMs = Math.max(0, Math.min(200,
                Integer.parseInt(properties.getProperty("delay_ms", "50"))));
            autoAttackEnabled = Boolean.parseBoolean(properties.getProperty("auto_attack_enabled", "true"));
        } catch (IOException | NumberFormatException exception) {
            delayMs = 50;
            VyroFpsEngine.LOGGER.warn("Could not load Trigger Bot settings; using 50 ms delay", exception);
        }
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("delay_ms", Integer.toString(delayMs));
        properties.setProperty("auto_attack_enabled", Boolean.toString(autoAttackEnabled));
        Path temporary = CONFIG.resolveSibling(CONFIG.getFileName() + ".tmp");
        try {
            Files.createDirectories(CONFIG.getParent());
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "VYRO Trigger Bot settings");
            }
            try {
                Files.move(temporary, CONFIG, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporary, CONFIG, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            VyroFpsEngine.LOGGER.warn("Could not save Trigger Bot settings", exception);
        } finally {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
                // Best-effort temporary-file cleanup.
            }
        }
    }
}
