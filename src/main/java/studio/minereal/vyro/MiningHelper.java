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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/** Local mining statistics based only on successful client-observed block breaks. */
public final class MiningHelper {
    private static final int MAX_TRACKED_BLOCKS = 64;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
        .resolve("vyro-mining-stats.properties");
    private static final Map<String, Long> COUNTS = new LinkedHashMap<>();
    private static boolean enabled;
    private static long totalMined;
    private static String lastBlock = "";
    private static BlockPos observedTarget;
    private static String observedBlockId = "";
    private static String observedDimension = "";

    private MiningHelper() {}

    public static void initialize() {
        load();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!enabled || client.player == null || client.world == null || client.interactionManager == null) {
                observedTarget = null;
                observedBlockId = "";
                return;
            }

            String currentDimension = client.world.getRegistryKey().getValue().toString();
            if (!observedDimension.equals(currentDimension)) {
                observedTarget = null;
                observedBlockId = "";
                observedDimension = currentDimension;
            }

            // Count a client-observed transition to air while the attack key is held.
            if (observedTarget != null && !observedBlockId.isEmpty()
                && client.options.attackKey.isPressed()
                && client.world.getBlockState(observedTarget).isAir()) {
                recordBreak(observedBlockId);
                observedTarget = null;
                observedBlockId = "";
            }

            if (client.crosshairTarget instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK) {
                BlockPos pos = hit.getBlockPos().toImmutable();
                var state = client.world.getBlockState(pos);
                if (!state.isAir()) {
                    observedTarget = pos;
                    observedDimension = currentDimension;
                    observedBlockId = net.minecraft.registry.Registries.BLOCK
                        .getId(state.getBlock()).toString();
                }
            } else if (observedTarget != null && client.world.getBlockState(observedTarget).isAir()) {
                observedTarget = null;
                observedBlockId = "";
            }
        });
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(VyroFpsEngine.MOD_ID, "mining_helper"),
            MiningHelper::render
        );
    }

    private static void recordBreak(String id) {
        if (!COUNTS.containsKey(id) && COUNTS.size() >= MAX_TRACKED_BLOCKS) {
            String oldest = COUNTS.keySet().iterator().next();
            COUNTS.remove(oldest);
        }
        COUNTS.put(id, COUNTS.getOrDefault(id, 0L) + 1L);
        totalMined++;
        lastBlock = id;
        save();
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        if (!value) {
            observedTarget = null;
            observedBlockId = "";
            observedDimension = "";
        }
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (!enabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;

        int x = 8;
        int y = 8;
        String heading = "VYRO  MINING";
        String total = "Всего добыто: " + totalMined;
        String recent = lastBlock.isEmpty() ? "Последний блок: —"
            : "Последний: " + shortName(lastBlock) + " ×" + COUNTS.getOrDefault(lastBlock, 0L);
        int width = Math.max(client.textRenderer.getWidth(heading),
            Math.max(client.textRenderer.getWidth(total), client.textRenderer.getWidth(recent)));
        context.fill(x - 5, y - 4, x + width + 7, y + 44, 0xB0101010);
        context.fill(x - 5, y - 4, x - 2, y + 44, 0xFFF97316);
        context.drawTextWithShadow(client.textRenderer, Text.literal(heading), x, y, 0xFFF97316);
        context.drawTextWithShadow(client.textRenderer, Text.literal(total), x, y + 14, 0xFFF5F5F5);
        context.drawTextWithShadow(client.textRenderer, Text.literal(recent), x, y + 28, 0xFFBDBDBD);
    }

    private static String shortName(String id) {
        int separator = id.indexOf(':');
        return separator >= 0 ? id.substring(separator + 1) : id;
    }

    private static void load() {
        if (!Files.isRegularFile(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            totalMined = Math.max(0L, Long.parseLong(properties.getProperty("total", "0")));
            lastBlock = properties.getProperty("last", "");
            if (lastBlock.length() > 256 || lastBlock.chars().anyMatch(Character::isISOControl)) lastBlock = "";
            for (String key : properties.stringPropertyNames()) {
                if (!key.startsWith("block.")) continue;
                String id = key.substring("block.".length());
                if (id.isBlank() || id.length() > 256 || id.chars().anyMatch(Character::isISOControl)) continue;
                long count = Long.parseLong(properties.getProperty(key, "0"));
                if (count > 0 && COUNTS.size() < MAX_TRACKED_BLOCKS) COUNTS.put(id, count);
            }
        } catch (IOException | NumberFormatException exception) {
            VyroFpsEngine.LOGGER.warn("Could not load VYRO mining statistics", exception);
            COUNTS.clear();
            totalMined = 0;
            lastBlock = "";
        }
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("total", Long.toString(totalMined));
        properties.setProperty("last", lastBlock);
        COUNTS.forEach((id, count) -> properties.setProperty("block." + id, Long.toString(count)));
        Path temporary = null;
        try {
            Path directory = FILE.getParent();
            Files.createDirectories(directory);
            temporary = Files.createTempFile(directory, "vyro-mining-", ".tmp");
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "VYRO FPS Engine local mining statistics");
            }
            try {
                Files.move(temporary, FILE, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            VyroFpsEngine.LOGGER.warn("Could not save VYRO mining statistics", exception);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException exception) {
                    VyroFpsEngine.LOGGER.debug("Could not remove temporary VYRO mining file", exception);
                }
            }
        }
    }
}
