package studio.minereal.vyro;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Android-first diagnostics and compatibility inventory.
 * This module is deliberately read-only: it never changes user settings or patches other mods.
 */
public final class VyroFpsEngine implements ClientModInitializer {
    public static final String MOD_ID = "vyro_fps_engine";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final int WINDOW_SIZE = 120;
    private static final long[] TICK_INTERVALS = new long[WINDOW_SIZE];
    private static final long[] WORLD_PASS_TIMES = new long[WINDOW_SIZE];
    private static final Set<String> LOADED_MOD_IDS = new HashSet<>();
    private static int sampleCursor;
    private static int sampleCount;
    private static long totalTicks;
    private static long lastTickNanos;
    private static long lastTickIntervalNanos;
    private static long longestTickIntervalNanos;
    private static int worldPassCursor;
    private static int worldPassCount;
    private static long worldPassStartNanos;
    private static long lastWorldPassNanos;
    private static long longestWorldPassNanos;

    private static final List<ModFamily> MOD_FAMILIES = List.of(
        new ModFamily("Rendering pipeline", List.of("sodium", "sodium-extra", "indium", "iris", "trender")),
        new ModFamily("World and chunk processing", List.of("lithium", "c2me", "noisium", "modernfix")),
        new ModFamily("Memory management", List.of("ferritecore", "modernfix")),
        new ModFamily("Entity and block visibility", List.of("entityculling", "moreculling", "aoba")),
        new ModFamily("Rendering overhead", List.of("immediatelyfast", "badoptimizations")),
        new ModFamily("Network", List.of("krypton")),
        new ModFamily("Background performance", List.of("dynamic_fps")),
        new ModFamily("Item entity merging", List.of("clumps"))
    );

    @Override
    public void onInitializeClient() {
        LOGGER.info("VYRO FPS Engine {} starting (client-only)", getVersion());
        refreshModInventory();
        logPlatformProfile();
        registerTickMonitor();
        registerWorldPassMonitor();
        registerCommands();
        LOGGER.info("VYRO FPS Engine initialized. Diagnostics are read-only; graphics settings are untouched.");
    }

    private static void registerTickMonitor() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long now = System.nanoTime();
            if (lastTickNanos != 0L) {
                long interval = Math.max(0L, now - lastTickNanos);
                lastTickIntervalNanos = interval;
                longestTickIntervalNanos = Math.max(longestTickIntervalNanos, interval);
                TICK_INTERVALS[sampleCursor] = interval;
                sampleCursor = (sampleCursor + 1) % WINDOW_SIZE;
                sampleCount = Math.min(sampleCount + 1, WINDOW_SIZE);
            }
            lastTickNanos = now;
            totalTicks++;
        });
    }

    /**
     * Measures CPU-side wall time between Fabric's main world-pass boundary events.
     * This is not GPU execution time, whole-frame time, or FPS.
     */
    private static void registerWorldPassMonitor() {
        WorldRenderEvents.START_MAIN.register(context -> worldPassStartNanos = System.nanoTime());
        WorldRenderEvents.END_MAIN.register(context -> {
            long start = worldPassStartNanos;
            if (start == 0L) return;
            long elapsed = Math.max(0L, System.nanoTime() - start);
            worldPassStartNanos = 0L;
            lastWorldPassNanos = elapsed;
            longestWorldPassNanos = Math.max(longestWorldPassNanos, elapsed);
            WORLD_PASS_TIMES[worldPassCursor] = elapsed;
            worldPassCursor = (worldPassCursor + 1) % WINDOW_SIZE;
            worldPassCount = Math.min(worldPassCount + 1, WINDOW_SIZE);
        });
    }

    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("vyrofps")
                .then(ClientCommandManager.literal("status")
                    .executes(context -> {
                        sendStatus(context.getSource()::sendFeedback);
                        return 1;
                    }))
                .then(ClientCommandManager.literal("mods")
                    .executes(context -> {
                        sendModInventory(context.getSource()::sendFeedback);
                        return 1;
                    }))
                .then(ClientCommandManager.literal("compatibility")
                    .executes(context -> {
                        sendCompatibility(context.getSource()::sendFeedback);
                        return 1;
                    }))
                .then(ClientCommandManager.literal("report")
                    .executes(context -> {
                        sendStatus(context.getSource()::sendFeedback);
                        sendCompatibility(context.getSource()::sendFeedback);
                        sendModInventory(context.getSource()::sendFeedback);
                        return 1;
                    }))
            )
        );
    }

    private static void sendStatus(Consumer<Text> output) {
        Runtime runtime = Runtime.getRuntime();
        long usedMiB = (runtime.totalMemory() - runtime.freeMemory()) / 1_048_576L;
        long allocatedMiB = runtime.totalMemory() / 1_048_576L;
        long maxMiB = runtime.maxMemory() / 1_048_576L;
        TickStats stats = tickStats();
        TickStats worldStats = worldPassStats();
        MinecraftClient client = MinecraftClient.getInstance();

        output.accept(Text.literal("§6[VYRO FPS Engine] §f" + getVersion()
            + " | " + platformName() + " | " + System.getProperty("os.arch", "unknown")));
        output.accept(Text.literal("Heap: " + usedMiB + " MiB used / " + allocatedMiB
            + " MiB allocated / " + maxMiB + " MiB max"
            + (maxMiB > 0 && usedMiB * 100 / maxMiB >= 85 ? " §c[HIGH]" : "")));
        output.accept(Text.literal("Client-loop interval (not FPS): last "
            + millis(lastTickIntervalNanos) + " ms | avg " + stats.averageMs
            + " ms | p95 " + stats.p95Ms + " ms | max " + millis(longestTickIntervalNanos)
            + " ms | samples " + sampleCount + " | ticks " + totalTicks));
        output.accept(Text.literal("World main-pass CPU time: last " + roundMs(lastWorldPassNanos)
            + " ms | avg " + worldStats.averageMs + " ms | p95 " + worldStats.p95Ms
            + " ms | max " + roundMs(longestWorldPassNanos) + " ms | samples " + worldPassCount));
        output.accept(Text.literal("World: " + (client.world == null ? "not loaded" : "loaded")
            + " | Player: " + (client.player == null ? "not present" : "present")));
        output.accept(Text.literal("Loaded Fabric mods: " + LOADED_MOD_IDS.size()
            + " | Android runtime: " + isAndroidRuntime()));
        output.accept(Text.literal("World-pass timing is CPU-side event duration, not GPU time, whole-frame time, or displayed FPS."));
        output.accept(Text.literal("Client-loop timing is not FPS."));
        output.accept(Text.literal("VYRO does not change render distance, simulation distance, resolution, or mod settings."));
    }

    private static void sendModInventory(Consumer<Text> output) {
        List<String> names = new ArrayList<>();
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            String name = mod.getMetadata().getName();
            String id = mod.getMetadata().getId();
            names.add(name == null || name.isBlank() ? id : name + " (" + id + ")");
        }
        names.sort(Comparator.comparing(value -> value.toLowerCase(Locale.ROOT)));
        output.accept(Text.literal("§6[VYRO] Loaded mods (" + names.size() + "):"));
        for (int i = 0; i < names.size(); i += 4) {
            output.accept(Text.literal(String.join(", ", names.subList(i, Math.min(i + 4, names.size())))));
        }
        if (names.isEmpty()) output.accept(Text.literal("No Fabric mods were reported."));
    }

    private static void sendCompatibility(Consumer<Text> output) {
        refreshModInventory();
        output.accept(Text.literal("§6[VYRO] Compatibility overview"));
        int matchedFamilies = 0;
        for (ModFamily family : MOD_FAMILIES) {
            List<String> present = family.modIds.stream()
                .filter(LOADED_MOD_IDS::contains)
                .sorted()
                .toList();
            if (!present.isEmpty()) {
                matchedFamilies++;
                output.accept(Text.literal("§a" + family.name + "§f: " + String.join(", ", present)));
            }
        }
        if (matchedFamilies == 0) {
            output.accept(Text.literal("No known optimization families were detected."));
        }
        output.accept(Text.literal("Informational only: shared categories do not prove a conflict."));
        output.accept(Text.literal("VYRO does not disable, patch, replace, or duplicate detected mods."));
        if (LOADED_MOD_IDS.contains("aoba") && LOADED_MOD_IDS.contains("sodium")) {
            output.accept(Text.literal("§eAoba + Sodium detected. Check their own versions and logs for compatibility warnings."));
        }
        if (LOADED_MOD_IDS.contains("sodium")) {
            output.accept(Text.literal("Sodium detected: VYRO leaves its renderer and configuration untouched."));
        }
    }

    private static void refreshModInventory() {
        LOADED_MOD_IDS.clear();
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            LOADED_MOD_IDS.add(mod.getMetadata().getId());
        }
    }

    private static TickStats tickStats() {
        if (sampleCount == 0) return new TickStats(0.0, 0.0);
        long[] copy = new long[sampleCount];
        long sum = 0L;
        for (int i = 0; i < sampleCount; i++) {
            copy[i] = TICK_INTERVALS[i];
            sum += copy[i];
        }
        java.util.Arrays.sort(copy);
        int p95Index = Math.min(copy.length - 1, (int) Math.ceil(copy.length * 0.95) - 1);
        return new TickStats(roundMs(sum / (double) sampleCount), roundMs(copy[p95Index] / 1_000_000.0));
    }

    private static double roundMs(double nanos) {
        return Math.round(nanos / 1_000_000.0 * 10.0) / 10.0;
    }

    private static long millis(long nanos) {
        return nanos / 1_000_000L;
    }

    private static void logPlatformProfile() {
        Runtime runtime = Runtime.getRuntime();
        LOGGER.info("Runtime: Java {}, VM {}", System.getProperty("java.version"),
            System.getProperty("java.vm.name"));
        LOGGER.info("OS: {} / {}; architecture: {}; processors reported: {}",
            System.getProperty("os.name"), System.getProperty("os.version"),
            System.getProperty("os.arch"), runtime.availableProcessors());
        LOGGER.info("JVM heap: max={} MiB, total={} MiB",
            runtime.maxMemory() / 1_048_576L, runtime.totalMemory() / 1_048_576L);
        LOGGER.info("Android environment detected: {}", isAndroidRuntime());
        LOGGER.info("Loaded Fabric mods: {}", LOADED_MOD_IDS.size());
    }

    private static boolean isAndroidRuntime() {
        String vm = System.getProperty("java.vm.name", "").toLowerCase(Locale.ROOT);
        String runtime = System.getProperty("java.runtime.name", "").toLowerCase(Locale.ROOT);
        String vendor = System.getProperty("java.vm.vendor", "").toLowerCase(Locale.ROOT);
        return vm.contains("dalvik") || vm.contains("art")
            || runtime.contains("android") || vendor.contains("android");
    }

    private static String platformName() {
        return isAndroidRuntime() ? "Android runtime" : System.getProperty("os.name", "Unknown OS");
    }

    private static String getVersion() {
        String version = VyroFpsEngine.class.getPackage().getImplementationVersion();
        return version == null ? "0.1.0-dev" : version;
    }

    private record TickStats(double averageMs, double p95Ms) {}
    private record ModFamily(String name, List<String> modIds) {}
}
