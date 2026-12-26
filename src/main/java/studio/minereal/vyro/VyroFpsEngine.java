package studio.minereal.vyro;

import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Android-first diagnostics and compatibility inventory.
 * Read-only with respect to other mods and graphics settings.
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
    private static boolean initialized;
    private static volatile VnaeAiRuntime VNAE_AI_RUNTIME = new VnaeAiRuntime();
    private static long lastAiInferenceDispatchNanos;
    private static final long AI_INFERENCE_DISPATCH_INTERVAL_NANOS = 1_000_000_000L;

    private static boolean fpsHudEnabled = true;
    private static long lastHudFrameNanos;
    private static long lastHudTextUpdateNanos;
    private static double smoothedFps;
    private static Text cachedFpsText = Text.literal("FPS: --");
    private static int cachedFpsTextWidth;
    private static int cachedFpsColor = 0xFF55FF55;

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
        if (initialized) {
            LOGGER.warn("VYRO FPS Engine initialization was requested more than once; skipping duplicate registrations.");
            return;
        }
        initialized = true;
        StatisticsService.initialize();
        ClientTickEvents.END_CLIENT_TICK.register(StatisticsService::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> StatisticsService.shutdown());
        LOGGER.info("VYRO FPS Engine {} starting (client-only)", getVersion());
        refreshModInventory();
        logPlatformProfile();
        // Lightweight sampler keeps adaptive budgeting informed even when VNAE is disabled.
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "frame_telemetry_sampler"),
            (context, tickCounter) -> {
                MinecraftClient client = MinecraftClient.getInstance();
                if (client.player != null && !client.options.hudHidden) {
                    FrameTelemetry.recordFrame(System.nanoTime());
                }
            }
        );
        // No-draw sampler: it returns immediately unless VNAE is explicitly enabled.
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "vnae_sampler"),
            (context, tickCounter) -> {
                if (VnaeController.isEnabled()) {
                    long now = System.nanoTime();
                    VnaeController.recordFrame(now);
                    dispatchAiInference(now);
                    var verification = VnaeSettingsRuntime.onFrameSample();
                    if (verification == VnaeSettingsTransaction.Verification.KEPT
                        || verification == VnaeSettingsTransaction.Verification.ROLLED_BACK) {
                        LOGGER.info("VNAE settings verification completed: {}", verification);
                    }
                }
            }
        );
        ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register((client, world) -> {
            FrameTelemetry.resetWorld();
            if (world == null) VnaeSettingsRuntime.restore(client);
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            VnaeSettingsRuntime.restore(client);
            VNAE_AI_RUNTIME.close();
        });
        registerChunkLifecycleMonitor();
        registerTickMonitor();
        registerWorldPassMonitor();
        registerCommands();
        LOGGER.info("VYRO FPS Engine initialized. Diagnostics are read-only; graphics settings are untouched.");
    }

    /** Throttled background model inference; recommendations are logged, never auto-applied. */
    private static void dispatchAiInference(long nowNanos) {
        if (nowNanos - lastAiInferenceDispatchNanos < AI_INFERENCE_DISPATCH_INTERVAL_NANOS) return;
        lastAiInferenceDispatchNanos = nowNanos;
        VnaeAiRuntime runtime = VNAE_AI_RUNTIME;
        if (!runtime.isModelLoaded()) return;

        VnaeAiProposal previous = runtime.pollProposal();
        if (previous != null) {
            LOGGER.info("VNAE ONNX advisory: action={}, confidence={}, reason={}; no settings changed.",
                previous.action(), previous.confidence(), previous.reason());
        }
        VnaeAiObservation observation = VnaeController.currentObservation();
        if (observation != null) runtime.requestInference(observation, nowNanos);
    }

    /** Tracks client chunk lifecycle without retaining chunk objects or touching renderer state. */
    private static void registerChunkLifecycleMonitor() {
        ClientChunkEvents.CHUNK_LOAD.register(ChunkPreparationCoordinator::onChunkLoad);
        ClientChunkEvents.CHUNK_UNLOAD.register(ChunkPreparationCoordinator::onChunkUnload);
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
            EntityTelemetry.tick(client, now);
            BackgroundTaskScheduler.tick(client);
            ChunkPreparationCoordinator.tick(client);
        });
    }

    /** Measures CPU-side wall time between Fabric main-world-pass events, not GPU or full-frame time. */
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

    private static void registerFpsHud() {
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "fps_counter"),
            VyroFpsEngine::renderFpsHud
        );
    }

    private static void renderFpsHud(DrawContext context, RenderTickCounter tickCounter) {
        if (!fpsHudEnabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden || client.player == null) return;

        long now = System.nanoTime();
        if (lastHudFrameNanos != 0L) {
            long frameNanos = now - lastHudFrameNanos;
            if (frameNanos > 0L) {
                double instantFps = 1_000_000_000.0 / frameNanos;
                if (Double.isFinite(instantFps) && instantFps > 0.0 && instantFps < 1000.0) {
                    smoothedFps = smoothedFps == 0.0 ? instantFps : smoothedFps * 0.82 + instantFps * 0.18;
                }
            }
        }
        lastHudFrameNanos = now;

        if (now - lastHudTextUpdateNanos >= 250_000_000L && smoothedFps > 0.0) {
            int roundedFps = (int) Math.round(smoothedFps);
            cachedFpsText = Text.literal(roundedFps + " FPS");
            cachedFpsTextWidth = client.textRenderer.getWidth(cachedFpsText);
            cachedFpsColor = roundedFps >= 50 ? 0xFF55FF55 : roundedFps >= 30 ? 0xFFFFD34E : 0xFFFF5555;
            lastHudTextUpdateNanos = now;
        }

        int width = client.getWindow().getScaledWidth();
        int height = client.getWindow().getScaledHeight();
        int textWidth = cachedFpsTextWidth;
        int elementHeight = client.textRenderer.fontHeight + 6;
        int[] position = HudLayout.position("fps", (width - textWidth) / 2, height - 57,
            textWidth + 10, elementHeight, width, height);
        int x = position[0] + 5;
        int y = position[1] + 3;

        context.drawTextWithShadow(client.textRenderer, cachedFpsText, x, y, cachedFpsColor);
    }

    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("vyrofps")
                .then(ClientCommandManager.literal("triggerdelay")
                    .then(ClientCommandManager.argument("milliseconds", IntegerArgumentType.integer(0, 500))
                        .executes(context -> {
                            int delay = IntegerArgumentType.getInteger(context, "milliseconds");
                            TriggerBot.setDelayMs(delay);
                            context.getSource().sendFeedback(Text.literal("Trigger Bot delay: " + delay + " ms"));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("ai")
                    .then(ClientCommandManager.literal("on")
                        .executes(context -> {
                            VnaeController.setEnabled(true);
                            context.getSource().sendFeedback(Text.literal("VNAE controller: ON | neural model: NOT CONNECTED (adaptive rules only)"));
                            return 1;
                        }))
                    .then(ClientCommandManager.literal("off")
                        .executes(context -> {
                            boolean restored = VnaeSettingsRuntime.restore(MinecraftClient.getInstance());
                            VnaeController.setEnabled(false);
                            context.getSource().sendFeedback(Text.literal("VNAE: OFF | settings restored: " + restored));
                            return 1;
                        }))
                    .then(ClientCommandManager.literal("apply")
                        .executes(context -> {
                            if (!VnaeController.isEnabled()) {
                                context.getSource().sendFeedback(Text.literal("VNAE controller is OFF. Run /vyrofps ai on first. Note: a neural model is not connected in this build."));
                                return 0;
                            }
                            double p95 = VnaeController.frameP95Ms();
                            if (!Double.isFinite(p95)) {
                                context.getSource().sendFeedback(Text.literal("VNAE is still collecting frame samples. Wait a little, then retry."));
                                return 0;
                            }
                            var result = VnaeSettingsRuntime.applySuggested(
                                MinecraftClient.getInstance(), p95, VnaeController.heapPercent());
                            context.getSource().sendFeedback(Text.literal("VNAE graphics adjustment: " + result
                                + " | one reversible step at most; automatic check after 60 frames; use /vyrofps ai restore to undo."));
                            return result == VnaeSettingsTransaction.Result.APPLIED ? 1 : 0;
                        }))
                    .then(ClientCommandManager.literal("restore")
                        .executes(context -> {
                            boolean restored = VnaeSettingsRuntime.restore(MinecraftClient.getInstance());
                            context.getSource().sendFeedback(Text.literal("VNAE settings restored: " + restored));
                            return restored ? 1 : 0;
                        }))
                    .then(ClientCommandManager.literal("model")
                        .executes(context -> {
                            VnaeNativeProbe.Result probe = VnaeNativeProbe.probe();
                            context.getSource().sendFeedback(Text.literal("VNAE native bridge: "
                                + (probe.loaded() ? "LOADED" : "NOT AVAILABLE")
                                + " | protocol: " + probe.protocolVersion()
                                + " | capabilities: " + probe.capabilities()));
                            context.getSource().sendFeedback(Text.literal("Native probe: " + probe.detail()));
                            context.getSource().sendFeedback(Text.literal("ONNX model loaded: "
                                + VNAE_AI_RUNTIME.isModelLoaded()));
                            context.getSource().sendFeedback(Text.literal(
                                "Use /vyrofps ai model load after placing a compatible model at config/vyro-fps-engine/vnae-model.onnx."));
                            return probe.loaded() ? 1 : 0;
                        })
                        .then(ClientCommandManager.literal("load")
                            .executes(context -> {
                                Path modelPath = FabricLoader.getInstance().getConfigDir()
                                    .resolve("vyro-fps-engine").resolve("vnae-model.onnx");
                                if (!Files.isRegularFile(modelPath)) {
                                    context.getSource().sendFeedback(Text.literal(
                                        "VNAE model file not found: " + modelPath
                                            + " | place a compatible ONNX model there first."));
                                    return 0;
                                }
                                VnaeOnnxFileModelProvider provider = new VnaeOnnxFileModelProvider(modelPath);
                                MinecraftClient client = MinecraftClient.getInstance();
                                context.getSource().sendFeedback(Text.literal(
                                    "VNAE: loading ONNX model on the background worker. Required input: features float32 [1,4]; output: decision float32 [1,2]."));
                                VNAE_AI_RUNTIME.loadModelAsync(provider).whenComplete((loaded, failure) ->
                                    client.execute(() -> {
                                        if (failure != null) {
                                            LOGGER.warn("VNAE ONNX model load failed", failure);
                                            if (client.player != null) client.player.sendMessage(Text.literal(
                                                "VNAE ONNX load failed; see latest.log for details."), false);
                                        } else if (client.player != null) {
                                            client.player.sendMessage(Text.literal(Boolean.TRUE.equals(loaded)
                                                ? "VNAE ONNX model loaded. Inference is advisory only."
                                                : "VNAE ONNX model was not loaded. Check ARM64 native plugin, model contract, and memory budget."), false);
                                        }
                                    }));
                                return 1;
                            }))
                        .then(ClientCommandManager.literal("unload")
                            .executes(context -> {
                                VnaeAiRuntime previous = VNAE_AI_RUNTIME;
                                VNAE_AI_RUNTIME = new VnaeAiRuntime();
                                previous.close();
                                context.getSource().sendFeedback(Text.literal(
                                    "VNAE ONNX model unload requested; native cleanup runs on its worker."));
                                return 1;
                            })))
                    .then(ClientCommandManager.literal("status")
                        .executes(context -> {
                            for (String line : VnaeController.statusLines()) {
                                context.getSource().sendFeedback(Text.literal(line));
                            }
                            return 1;
                        }))
                    .executes(context -> {
                        for (String line : VnaeController.statusLines()) {
                            context.getSource().sendFeedback(Text.literal(line));
                        }
                        return 1;
                    }))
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
                .then(ClientCommandManager.literal("hud")
                    .executes(context -> {
                        fpsHudEnabled = !fpsHudEnabled;
                        context.getSource().sendFeedback(Text.literal("VYRO FPS HUD: " + (fpsHudEnabled ? "ON" : "OFF")));
                        return 1;
                    })
                    .then(ClientCommandManager.literal("on")
                        .executes(context -> {
                            fpsHudEnabled = true;
                            context.getSource().sendFeedback(Text.literal("VYRO FPS HUD: ON"));
                            return 1;
                        }))
                    .then(ClientCommandManager.literal("off")
                        .executes(context -> {
                            fpsHudEnabled = false;
                            context.getSource().sendFeedback(Text.literal("VYRO FPS HUD: OFF"));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("fieldhud")
                    .then(ClientCommandManager.literal("on")
                        .executes(context -> {
                            FieldReadinessOverlay.setEnabled(true);
                            context.getSource().sendFeedback(Text.literal("VYRO module: ON"));
                            return 1;
                        }))
                    .then(ClientCommandManager.literal("off")
                        .executes(context -> {
                            FieldReadinessOverlay.setEnabled(false);
                            context.getSource().sendFeedback(Text.literal("VYRO module: OFF"));
                            return 1;
                        }))
                    .executes(context -> {
                        FieldReadinessOverlay.toggle();
                        context.getSource().sendFeedback(Text.literal("VYRO module: " + (FieldReadinessOverlay.isEnabled() ? "ON" : "OFF")));
                        return 1;
                    }))
                .then(ClientCommandManager.literal("chunks")
                    .executes(context -> {
                        context.getSource().sendFeedback(Text.literal("§6[VYRO] Client chunk preparation index"));
                        for (String line : ChunkPreparationCoordinator.statusLines()) {
                            context.getSource().sendFeedback(Text.literal(line));
                        }
                        return 1;
                    }))
                .then(ClientCommandManager.literal("scheduler")
                    .executes(context -> {
                        for (String line : BackgroundTaskScheduler.statusLines()) {
                            context.getSource().sendFeedback(Text.literal(line));
                        }
                        return 1;
                    })
                    .then(ClientCommandManager.literal("on")
                        .executes(context -> {
                            BackgroundTaskScheduler.setEnabled(true);
                            context.getSource().sendFeedback(Text.literal("VYRO background scheduler: ON"));
                            return 1;
                        }))
                    .then(ClientCommandManager.literal("off")
                        .executes(context -> {
                            BackgroundTaskScheduler.setEnabled(false);
                            context.getSource().sendFeedback(Text.literal("VYRO background scheduler: OFF"));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("entities")
                    .executes(context -> {
                        context.getSource().sendFeedback(Text.literal("§6[VYRO] Entity load snapshot"));
                        for (String line : EntityTelemetry.statusLines()) {
                            context.getSource().sendFeedback(Text.literal(line));
                        }
                        return 1;
                    }))
                .then(ClientCommandManager.literal("health")
                    .executes(context -> {
                        context.getSource().sendFeedback(Text.literal("§6[VYRO] Performance health snapshot"));
                        for (String line : FrameTelemetry.healthLines()) {
                            context.getSource().sendFeedback(Text.literal(line));
                        }
                        return 1;
                    }))
                .then(ClientCommandManager.literal("stutter")
                    .executes(context -> {
                        context.getSource().sendFeedback(Text.literal("§6[VYRO] Frame telemetry"));
                        for (String line : FrameTelemetry.snapshotLines()) {
                            context.getSource().sendFeedback(Text.literal(line));
                        }
                        return 1;
                    }))
                .then(ClientCommandManager.literal("diagnostics")
                    .executes(context -> {
                        MinecraftClient.getInstance().setScreen(new DiagnosticsScreen());
                        return 1;
                    }))
                .then(ClientCommandManager.literal("report")
                    .executes(context -> {
                        sendStatus(context.getSource()::sendFeedback);
                        sendCompatibility(context.getSource()::sendFeedback);
                        sendModInventory(context.getSource()::sendFeedback);
                        return 1;
                    }))
                .then(ClientCommandManager.literal("export")
                    .executes(context -> {
                        List<String> report = new ArrayList<>();
                        report.add("VYRO FPS Engine diagnostic export");
                        report.add("Minecraft client runtime snapshot; no player names, chat, coordinates, or network payloads are included.");
                        sendStatus(line -> report.add(line.getString()));
                        report.add("--- Frame and heap ---");
                        report.addAll(FrameTelemetry.snapshotLines());
                        report.add("--- Entity load ---");
                        report.addAll(EntityTelemetry.statusLines());
                        report.add("--- Scheduler ---");
                        report.addAll(BackgroundTaskScheduler.statusLines());
                        report.add("--- Loaded chunk metadata ---");
                        report.addAll(ChunkPreparationCoordinator.statusLines());
                        report.add("--- VNAE ---");
                        report.addAll(VnaeController.statusLines());
                        report.add("--- Compatibility ---");
                        sendCompatibility(line -> report.add(line.getString()));
                        report.add("--- Loaded mods ---");
                        sendModInventory(line -> report.add(line.getString()));
                        try {
                            Path file = DiagnosticsExporter.export(
                                FabricLoader.getInstance().getConfigDir().resolve("vyro-diagnostics"),
                                report, Instant.now());
                            context.getSource().sendFeedback(Text.literal(
                                "VYRO diagnostics exported: " + file.getFileName()
                                    + " (config/vyro-diagnostics)"));
                            return 1;
                        } catch (IOException exception) {
                            LOGGER.warn("Could not export VYRO diagnostics", exception);
                            context.getSource().sendFeedback(Text.literal(
                                "VYRO diagnostics export failed. Check the game log."));
                            return 0;
                        }
                    }))
            )
        );
    }

    public static Path exportDiagnostics() throws IOException {
        return DiagnosticsExporter.export(
            FabricLoader.getInstance().getConfigDir().resolve("vyro-diagnostics"),
            diagnosticScreenLines(), Instant.now());
    }

    static List<String> diagnosticScreenLines() {
        List<String> lines = new ArrayList<>();
        sendStatus(line -> lines.add(line.getString()));
        lines.add("--- Frame and heap ---");
        lines.addAll(FrameTelemetry.snapshotLines());
        lines.add("--- Entity load ---");
        lines.addAll(EntityTelemetry.statusLines());
        lines.add("--- Adaptive scheduler ---");
        lines.addAll(BackgroundTaskScheduler.statusLines());
        lines.add("--- Loaded chunk metadata ---");
        lines.addAll(ChunkPreparationCoordinator.statusLines());
        lines.add("--- VNAE ---");
        lines.addAll(VnaeController.statusLines());
        lines.add("--- Compatibility ---");
        sendCompatibility(line -> lines.add(line.getString()));
        lines.add("--- Stall attribution (correlated signals) ---");
        lines.addAll(stallAttributionLines());
        lines.add("--- Loaded mods ---");
        sendModInventory(line -> lines.add(line.getString()));
        return lines;
    }

    /**
     * Presents correlated observations without claiming a root cause. Client-loop intervals
     * include frame pacing/idle time; world-pass timing is CPU-side only, never GPU timing.
     */
    private static List<String> stallAttributionLines() {
        TickStats tick = tickStats(TICK_INTERVALS, sampleCount);
        TickStats world = tickStats(WORLD_PASS_TIMES, worldPassCount);
        List<String> result = new ArrayList<>();
        if (sampleCount == 0) {
            result.add("Waiting for client-loop samples; join a world and keep playing.");
        } else {
            result.add(String.format(Locale.ROOT,
                "Client-loop interval p95: %.1f ms | max observed: %.1f ms",
                tick.p95Ms, longestTickIntervalNanos / 1_000_000.0));
            result.add(tick.p95Ms >= 50.0
                ? "Signal: long client-loop intervals observed; this is NOT tick execution time."
                : "Signal: no elevated client-loop interval p95 in the current window.");
        }
        if (worldPassCount == 0) {
            result.add("World-pass sample unavailable; enter a loaded world to collect it.");
        } else {
            result.add(String.format(Locale.ROOT,
                "World main-pass CPU p95: %.1f ms | max observed: %.1f ms",
                world.p95Ms, longestWorldPassNanos / 1_000_000.0));
            result.add(world.p95Ms >= 33.4
                ? "Signal: world-render CPU phase is taking notable time; GPU cost is unknown."
                : "Signal: world-render CPU phase p95 is below 33.4 ms.");
        }
        result.add("--- Live pressure assessment (heuristic) ---");
        double frameP95 = FrameTelemetry.p95Millis();
        int entities = EntityTelemetry.currentEntityCount();
        int queuedTasks = BackgroundTaskScheduler.queuedTaskCount();
        int pendingChunks = ChunkPreparationCoordinator.pendingChunkCount();
        boolean framePressure = Double.isFinite(frameP95) && frameP95 >= 33.4;
        Runtime runtime = Runtime.getRuntime();
        boolean heapPressure = runtime.maxMemory() > 0L
            && (runtime.totalMemory() - runtime.freeMemory()) * 100L / runtime.maxMemory() >= 85L;
        boolean optionalWorkPressure = queuedTasks > 0 && BackgroundTaskScheduler.budgetOverrunCount() > 0L;
        boolean chunkBacklog = ChunkPreparationCoordinator.isEnabled() && pendingChunks > 32;
        boolean entityLoadElevated = entities >= 150;
        int signals = (framePressure ? 1 : 0) + (heapPressure ? 1 : 0)
            + (optionalWorkPressure ? 1 : 0) + (chunkBacklog ? 1 : 0) + (entityLoadElevated ? 1 : 0);
        result.add("Frame p95: " + (Double.isFinite(frameP95)
            ? String.format(Locale.ROOT, "%.1f ms", frameP95) : "not sampled")
            + " | entities: " + (entities >= 0 ? entities : "not sampled")
            + " | queued VYRO tasks: " + queuedTasks + " | pending chunks: " + pendingChunks);
        result.add("Pressure flags: frame " + flag(framePressure) + " | heap " + flag(heapPressure)
            + " | optional-work overruns " + flag(optionalWorkPressure)
            + " | chunk backlog " + flag(chunkBacklog) + " | entity load " + flag(entityLoadElevated));
        result.add(signals >= 2
            ? "Assessment: multiple pressure signals coincide; inspect the flagged subsystems first."
            : signals == 1
                ? "Assessment: one pressure signal is elevated; treat it as a lead, not a confirmed cause."
                : "Assessment: no configured pressure threshold is crossed, or samples are incomplete.");
        result.add("Thresholds are coarse and device-independent; entity count alone does not imply lag.");
        result.add("Correlated signals narrow investigation; they do not prove causation.");
        result.add("Client-loop interval is not tick execution time; world-pass duration is CPU-side, not GPU timing.");
        return result;
    }

    private static String flag(boolean active) { return active ? "ELEVATED" : "normal/unknown"; }

    private static void sendStatus(Consumer<Text> output) {
        Runtime runtime = Runtime.getRuntime();
        long usedMiB = (runtime.totalMemory() - runtime.freeMemory()) / 1_048_576L;
        long allocatedMiB = runtime.totalMemory() / 1_048_576L;
        long maxMiB = runtime.maxMemory() / 1_048_576L;
        TickStats stats = tickStats(TICK_INTERVALS, sampleCount);
        TickStats worldStats = tickStats(WORLD_PASS_TIMES, worldPassCount);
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
        output.accept(Text.literal("VYRO FPS HUD: " + (fpsHudEnabled ? "ON" : "OFF")));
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
            List<String> present = family.modIds.stream().filter(LOADED_MOD_IDS::contains).sorted().toList();
            if (!present.isEmpty()) {
                matchedFamilies++;
                output.accept(Text.literal("§a" + family.name + "§f: " + String.join(", ", present)));
            }
        }
        if (matchedFamilies == 0) output.accept(Text.literal("No known optimization families were detected."));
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
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) LOADED_MOD_IDS.add(mod.getMetadata().getId());
    }

    private static TickStats tickStats(long[] values, int count) {
        if (count == 0) return new TickStats(0.0, 0.0);
        long[] copy = Arrays.copyOf(values, count);
        long sum = 0L;
        for (long value : copy) sum += value;
        Arrays.sort(copy);
        int p95Index = Math.min(copy.length - 1, (int) Math.ceil(copy.length * 0.95) - 1);
        return new TickStats(roundMs(sum / (double) count), roundMs(copy[p95Index] / 1_000_000.0));
    }

    private static double roundMs(double nanos) {
        return Math.round(nanos / 1_000_000.0 * 10.0) / 10.0;
    }

    private static long millis(long nanos) {
        return nanos / 1_000_000L;
    }

    private static void logPlatformProfile() {
        Runtime runtime = Runtime.getRuntime();
        LOGGER.info("Runtime: Java {}, VM {}", System.getProperty("java.version"), System.getProperty("java.vm.name"));
        LOGGER.info("OS: {} / {}; architecture: {}; processors reported: {}",
            System.getProperty("os.name"), System.getProperty("os.version"), System.getProperty("os.arch"), runtime.availableProcessors());
        LOGGER.info("JVM heap: max={} MiB, total={} MiB", runtime.maxMemory() / 1_048_576L, runtime.totalMemory() / 1_048_576L);
        LOGGER.info("Android environment detected: {}", isAndroidRuntime());
        LOGGER.info("Loaded Fabric mods: {}", LOADED_MOD_IDS.size());
    }

    private static boolean isAndroidRuntime() {
        String vm = System.getProperty("java.vm.name", "").toLowerCase(Locale.ROOT);
        String runtime = System.getProperty("java.runtime.name", "").toLowerCase(Locale.ROOT);
        String vendor = System.getProperty("java.vm.vendor", "").toLowerCase(Locale.ROOT);
        return vm.contains("dalvik") || vm.contains("art") || runtime.contains("android") || vendor.contains("android");
    }

    private static String platformName() {
        return isAndroidRuntime() ? "Android runtime" : System.getProperty("os.name", "Unknown OS");
    }

    private static String getVersion() {
        String version = VyroFpsEngine.class.getPackage().getImplementationVersion();
        return version == null ? "0.2.0-dev" : version;
    }

    private record TickStats(double averageMs, double p95Ms) {}
    private record ModFamily(String name, List<String> modIds) {}
}
