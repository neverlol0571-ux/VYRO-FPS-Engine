package studio.minereal.vyro;

import net.fabricmc.fabric.api.event.player.ClientPlayerBlockBreakEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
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

    private MiningHelper() {}

    public static void initialize() {
        load();
        ClientPlayerBlockBreakEvents.AFTER.register((world, player, pos, state) -> {
            String id = net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).toString();
            if (!COUNTS.containsKey(id) && COUNTS.size() >= MAX_TRACKED_BLOCKS) {
                String oldest = COUNTS.keySet().iterator().next();
                COUNTS.remove(oldest);
            }
            COUNTS.put(id, COUNTS.getOrDefault(id, 0L) + 1L);
            totalMined++;
            lastBlock = id;
            save();
        });
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(VyroFpsEngine.MOD_ID, "mining_helper"),
            MiningHelper::render
        );
    }

    public static void setEnabled(boolean value) {
        enabled = value;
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
            totalMined = Long.parseLong(properties.getProperty("total", "0"));
            lastBlock = properties.getProperty("last", "");
            for (String key : properties.stringPropertyNames()) {
                if (!key.startsWith("block.")) continue;
                String id = key.substring("block.".length());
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
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "VYRO FPS Engine local mining statistics");
            }
        } catch (IOException exception) {
            VyroFpsEngine.LOGGER.warn("Could not save VYRO mining statistics", exception);
        }
    }
}
