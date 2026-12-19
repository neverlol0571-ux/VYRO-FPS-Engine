package studio.minereal.vyro;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.management.ManagementFactory;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Initial, deliberately conservative runtime foundation.
 *
 * It observes the client and reports diagnostics. It does not patch rendering,
 * alter Sodium settings, or change the player's graphics configuration.
 */
public final class VyroFpsEngine implements ClientModInitializer {
    public static final String MOD_ID = "vyro_fps_engine";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final AtomicLong CLIENT_TICKS = new AtomicLong();
    private static volatile long lastTickNanos;
    private static volatile long lastTickDurationNanos;
    private static volatile long maxTickDurationNanos;

    @Override
    public void onInitializeClient() {
        LOGGER.info("VYRO FPS Engine {} starting (client-only)", getVersion());
        logPlatformProfile();
        registerTickMonitor();
        registerCommands();
        LOGGER.info("VYRO FPS Engine initialized. No graphics settings were modified.");
    }

    private static void registerTickMonitor() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long now = System.nanoTime();
            if (lastTickNanos != 0L) {
                long duration = now - lastTickNanos;
                lastTickDurationNanos = duration;
                if (duration > maxTickDurationNanos) {
                    maxTickDurationNanos = duration;
                }
            }
            lastTickNanos = now;
            CLIENT_TICKS.incrementAndGet();
        });
    }

    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("vyrofps")
                .then(ClientCommandManager.literal("status")
                    .executes(context -> {
                        Runtime runtime = Runtime.getRuntime();
                        long usedMiB = (runtime.totalMemory() - runtime.freeMemory()) / 1_048_576L;
                        long maxMiB = runtime.maxMemory() / 1_048_576L;
                        long tickMs = lastTickDurationNanos / 1_000_000L;
                        String platform = platformName();
                        context.getSource().sendFeedback(Text.literal(
                            "VYRO FPS Engine | " + getVersion()
                                + " | " + platform
                                + " | Heap: " + usedMiB + "/" + maxMiB + " MiB"
                                + " | Last client tick: " + tickMs + " ms"
                                + " | Samples: " + CLIENT_TICKS.get()
                        ));
                        return 1;
                    }))
            )
        );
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
        LOGGER.info("Management bean count: {}", ManagementFactory.getRuntimeMXBean().getName());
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
        return VyroFpsEngine.class.getPackage().getImplementationVersion() == null
            ? "0.1.0-dev"
            : VyroFpsEngine.class.getPackage().getImplementationVersion();
    }
}
