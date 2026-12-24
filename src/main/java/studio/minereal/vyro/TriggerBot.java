package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Aoba TriggerBot logic ported into VYRO's Fabric lifecycle.
 *
 * Original project: Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 * Original source: src/main/java/net/aoba/module/modules/combat/TriggerBot.java
 * Upstream revision: 2b2e38d2b613b93252f0448bd6a263a06966e6ac
 *
 * This file is distributed under GPL-3.0-or-later, in accordance with
 * the upstream project's license. The attack decision logic intentionally
 * follows the upstream implementation; only its module/event/settings
 * plumbing is adapted to Fabric and VYRO.
 */
public final class TriggerBot {
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir()
        .resolve("vyro-trigger-bot.properties");

    private static boolean initialized;
    private static boolean enabled;
    // VYRO's B key controls permission to auto-hit, not module availability.
    private static boolean autoAttackEnabled = true;

    // Aoba settings and defaults.
    private static float radius = 5.0F; // Present in Aoba; its current attack handler does not read it.
    private static boolean targetAnimals;
    private static boolean targetMonsters = true;
    private static boolean targetPlayers = true;
    private static boolean targetFriends; // Present in Aoba; its current attack handler does not read it.
    private static float attackDelayMs;
    private static float randomness;

    private static long lastAttackTime;

    private TriggerBot() {}

    public static void initialize() {
        if (initialized) return;
        initialized = true;
        load();
        // Aoba dispatches TickEvent.Pre at MinecraftClient.tick HEAD.
        ClientTickEvents.START_CLIENT_TICK.register(TriggerBot::onPreTick);
        VyroFpsEngine.LOGGER.info("Aoba TriggerBot logic initialized through VYRO/Fabric compatibility.");
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean isAutoAttackEnabled() {
        return autoAttackEnabled;
    }

    public static void setAutoAttackEnabled(boolean value) {
        autoAttackEnabled = value;
        save();
    }

    public static int getDelayMs() {
        return Math.round(attackDelayMs);
    }

    public static void setDelayMs(int value) {
        setAttackDelayMs(Math.max(0, Math.min(500, value)));
    }

    public static float getRadius() { return radius; }
    public static void setRadius(float value) {
        radius = clamp(value, 0.1F, 10.0F);
        save();
    }

    public static boolean isTargetAnimals() { return targetAnimals; }
    public static void setTargetAnimals(boolean value) { targetAnimals = value; save(); }

    public static boolean isTargetMonsters() { return targetMonsters; }
    public static void setTargetMonsters(boolean value) { targetMonsters = value; save(); }

    public static boolean isTargetPlayers() { return targetPlayers; }
    public static void setTargetPlayers(boolean value) { targetPlayers = value; save(); }

    public static boolean isTargetFriends() { return targetFriends; }
    public static void setTargetFriends(boolean value) { targetFriends = value; save(); }

    public static float getAttackDelayMs() { return attackDelayMs; }
    public static void setAttackDelayMs(float value) {
        attackDelayMs = clamp(value, 0.0F, 500.0F);
        save();
    }

    public static float getRandomness() { return randomness; }
    public static void setRandomness(float value) {
        randomness = clamp(value, 0.0F, 60.0F);
        save();
    }

    private static float clamp(float value, float min, float max) {
        if (!Float.isFinite(value)) return min;
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Faithful port of Aoba TriggerBot.onTick(TickEvent.Pre).
     * It uses the vanilla crosshair target and normal Minecraft attack action.
     */
    private static void onPreTick(MinecraftClient client) {
        if (!enabled || !autoAttackEnabled || client.world == null || client.player == null
            || client.interactionManager == null) return;

        int randomnessValue = Math.round(randomness);
        boolean state = randomnessValue == 0
            || (Math.round(Math.random() * 60.0D) % randomnessValue) == 0;

        if (client.player.getAttackCooldownProgress(0.0F) != 1.0F || !state) return;

        HitResult ray = client.crosshairTarget;
        if (ray == null || ray.getType() != HitResult.Type.ENTITY
            || !(ray instanceof EntityHitResult entityResult)) return;

        Entity entity = entityResult.getEntity();
        if (!(entity instanceof LivingEntity)) return;

        if (entity instanceof AnimalEntity && !targetAnimals) return;
        if (entity instanceof PlayerEntity && !targetPlayers) return;
        if (entity instanceof Monster && !targetMonsters) return;

        long now = System.currentTimeMillis();
        if (now - lastAttackTime >= attackDelayMs) {
            client.interactionManager.attackEntity(client.player, entity);
            client.player.swingHand(Hand.MAIN_HAND);
            lastAttackTime = now;
        }
    }

    private static void load() {
        if (!Files.isRegularFile(CONFIG)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(CONFIG)) {
            properties.load(input);
            autoAttackEnabled = Boolean.parseBoolean(properties.getProperty("auto_attack_enabled", "true"));
            radius = clamp(Float.parseFloat(properties.getProperty("radius", "5.0")), 0.1F, 10.0F);
            targetAnimals = Boolean.parseBoolean(properties.getProperty("target_animals", "false"));
            targetMonsters = Boolean.parseBoolean(properties.getProperty("target_monsters", "true"));
            targetPlayers = Boolean.parseBoolean(properties.getProperty("target_players", "true"));
            targetFriends = Boolean.parseBoolean(properties.getProperty("target_friends", "false"));
            attackDelayMs = clamp(Float.parseFloat(properties.getProperty("attack_delay_ms", "0.0")), 0.0F, 500.0F);
            randomness = clamp(Float.parseFloat(properties.getProperty("randomness", "0.0")), 0.0F, 60.0F);
        } catch (IOException | NumberFormatException exception) {
            VyroFpsEngine.LOGGER.warn("Could not load Aoba-compatible TriggerBot settings; using defaults.", exception);
        }
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("auto_attack_enabled", Boolean.toString(autoAttackEnabled));
        properties.setProperty("radius", Float.toString(radius));
        properties.setProperty("target_animals", Boolean.toString(targetAnimals));
        properties.setProperty("target_monsters", Boolean.toString(targetMonsters));
        properties.setProperty("target_players", Boolean.toString(targetPlayers));
        properties.setProperty("target_friends", Boolean.toString(targetFriends));
        properties.setProperty("attack_delay_ms", Float.toString(attackDelayMs));
        properties.setProperty("randomness", Float.toString(randomness));

        Path temporary = CONFIG.resolveSibling(CONFIG.getFileName() + ".tmp");
        try {
            Files.createDirectories(CONFIG.getParent());
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "VYRO Aoba-compatible TriggerBot settings");
            }
            try {
                Files.move(temporary, CONFIG, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporary, CONFIG, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            VyroFpsEngine.LOGGER.warn("Could not save Aoba-compatible TriggerBot settings.", exception);
        } finally {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
                // Best-effort temporary-file cleanup.
            }
        }
    }
}
