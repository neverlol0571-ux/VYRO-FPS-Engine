package studio.minereal.vyro;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Android-first, read-only diagnostics. No rendering mixins and no automatic
 * graphics changes: measurements are reported before any tuning is considered.
 */
public final class VyroFpsEngine implements ClientModInitializer {
    public static final String MOD_ID = "vyro_fps_engine";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final int WINDOW_SIZE = 120;
    private static final long[] TICK_INTERVALS = new long[WINDOW_SIZE];
    private static int sampleCursor;
    private static int sampleCount;
    private static long totalTicks;
    private static long lastTickNanos;
    private static long lastTickIntervalNanos;
    private static long longestTickIntervalNanos;

    @Override
    public void onInitializeClient() {
        LOGGER.info("VYRO FPS Engine {} starting (client-only)", getVersion());
        logPlatformProfile();
        registerTickMonitor();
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
                .then(ClientCommandManager.literal("report")
                    .executes(context -> {
                        sendStatus(context.getSource()::sendFeedback);
                        sendModInventory(context.getSource()::sendFeedback);
                        return 1;
                    }))
            )
        );
    }

    private static void sendStatus(java.util.function.Consumer<Text> output) {
        Runtime runtime = Runtime.getRuntime();
        long usedMiB = (runtime.totalMemory() - runtime.freeMemory()) / 1_048_576L;
        long allocatedMiB = runtime.totalMemory() / 1_048_576L;
        long maxMiB = runtime.maxMemory() / 1_048_576L;
        TickStats stats = tickStats();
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
        output.accept(Text.literal("World: " + (client.world == null ? "not loaded" : "loaded")
            + " | Player: " + (client.player == null ? "not present" : "present")));
        output.accept(Text.literal("Loaded Fabric mods: " + FabricLoader.getInstance().getAllMods().size()
            + " | Android runtime: " + isAndroidRuntime()));
        output.accept(Text.literal("Note: this build observes only. It does not change render distance, simulation distance, resolution, or mod settings."));
    }

    private static void sendModInventory(java.util.function.Consumer<Text> output) {
        List<String> names = new ArrayList<>();
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            String name = mod.getMetadata().getName();
            String id = mod.getMetadata().getId();
            names.add(name == null || name.isBlank() ? id : name + " (" + id + ")");
        }
        names.sort(Comparator.comparing(String::toLowerCase));
        output.accept(Text.literal("§6[VYRO] Loaded mods (" + names.size() + "):"));
        for (int i = 0; i < names.size(); i += 4) {
            output.accept(Text.literal(String.join(", ", names.subList(i, Math.min(i + 4, names.size())))));
        }
        if (names.isEmpty()) output.accept(Text.literal("No Fabric mods were reported."));
        output.accept(Text.literal("Compatibility inventory is informational; no mod is patched or disabled."));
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
        LOGGER.info("Loaded Fabric mods: {}", FabricLoader.getInstance().getAllMods().size());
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
}
