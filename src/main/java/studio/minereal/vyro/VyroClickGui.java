package studio.minereal.vyro;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Lightweight, client-only VYRO click GUI.
 *
 * The menu intentionally exposes only modules that are actually wired up.
 * Planned modules remain visible as development entries instead of pretending
 * that a saved toggle already changes gameplay or rendering.
 */
public final class VyroClickGui implements ClientModInitializer {
    private static final String MOD_ID = "vyro_fps_engine";
    private static final int ORANGE = 0xFFF97316;
    private static final int RED = 0xFFEF4444;
    private static final int GREEN = 0xFFA3E635;
    private static final int WHITE = 0xFFF5F5F5;
    private static final int MUTED = 0xFF9CA3AF;
    private static final int PANEL = 0x80111111; // 50% opacity
    private static final int PANEL_ALT = 0x00202020; // transparent

    private static final Map<String, Feature> FEATURES = new LinkedHashMap<>();
    private static final KeyBinding.Category KEY_CATEGORY = KeyBinding.Category.create(Identifier.of(MOD_ID, "controls"));
    private static final List<String> CATEGORIES = List.of("PvP", "PvE", "Навигация", "Интерфейс", "Производительность");
    private static KeyBinding openMenuKey;
    private static KeyBinding openWaypointKey;
    private static KeyBinding quickWaypointInputKey;
    private static KeyBinding previousWaypointKey;
    private static KeyBinding nextWaypointKey;
    private static KeyBinding saveDeathWaypointKey;
    private static KeyBinding triggerBotKey;
    private static Path configPath;
    private static String activeProfile = "CUSTOM";
    private static boolean initialized;
    private static long lastFpsFrameNanos;
    private static long lastFpsTextUpdateNanos;
    private static double smoothedFps;
    private static int cachedFpsValue;

    static {
        add("armor_hud", "PvP", "Armor HUD", "Показывает прочность каждой части брони отдельно.", true);
        add("weapon_hud", "PvP", "Weapon HUD", "Показывает прочность предмета в правой руке.", true);
        add("offhand_hud", "PvP", "Offhand HUD", "Показывает предмет во второй руке, его количество и оставшуюся прочность.", true);
        add("potion_tracker", "PvP", "Potion Tracker", "Показывает активные эффекты и оставшееся время.", true);
        add("cps_counter", "PvP", "CPS Counter", "Отображает количество кликов в секунду.", true);
        add("reach_display", "PvP", "Reach Display", "Показывает расстояние до цели под прицелом; не меняет дальность атаки.", true);
        add("target_info", "PvP", "Target Info", "Показывает имя, здоровье, броню и расстояние до существа под прицелом.", true);
        add("hit_indicator", "PvP", "Hit Indicator", "Даёт визуальное подтверждение обычного попадания.", true);
        add("totem_counter", "PvP", "Totem Counter", "Показывает количество тотемов в инвентаре.", true);
        add("combat_timer", "PvP", "Combat Timer", "Показывает таймер после последнего нанесённого или полученного удара.", true);
        add("attack_cooldown", "PvP", "Attack Cooldown", "Показывает готовность обычной атаки Minecraft.", true);
        add("auto_sprint", "PvP", "Auto Sprint", "Автоматический бег; двойное нажатие W включает, тройное выключает.", true);
        add("trigger_bot", "PvP", "Trigger Bot", "Модуль включается в меню. B переключает только автоматические удары по игроку под прицелом; задержка: /vyrofps triggerdelay 0..200.", true);
        add("auto_fish", "PvE", "AutoFish", "Автоматически реагирует на поклёвку и повторно забрасывает удочку.", true);

        add("block_inspector", "PvE", "Block Inspector", "Показывает название блока под прицелом и его координаты.", true);
        add("food_status", "PvE", "Food Status", "Показывает уровень голода и насыщение игрока.", true);
        add("oxygen_status", "PvE", "Oxygen Status", "Показывает запас воздуха под водой и предупреждает о критически низком уровне.", true);
        add("mount_status", "PvE", "Mount Status", "Показывает здоровье и состояние текущего ездового существа.", true);
        add("smart_farm", "PvE", "Smart Farm", "Показывает зрелость возрастных растений, когда на них наведен прицел.", true);
        add("mining_helper", "PvE", "Mining Helper", "Ведёт локальную статистику успешно добытых блоков локально.", true);
        add("durability_warning", "PvE", "Durability Warning", "Предупреждает, когда прочность предмета в руке опускается до 20% или ниже.", true);
        add("death_coordinates", "PvE", "Death Coordinates", "Сохраняет координаты последней смерти в текущем мире.", true);
        add("waypoints", "Навигация", "Waypoints & Navigation", "Сохраняет несколько локальных точек и показывает направление, расстояние и XYZ.", true);
        add("dynamic_hand_light", "PvE", "Dynamic Hand Light", "Управляет динамическим светом предмета в руке через совместимый мод LambDynamicLights.", true);

        add("fps_counter", "Интерфейс", "FPS Counter", "Показывает текущий FPS.", true);
        add("readiness_panel", "Интерфейс", "Readiness Panel", "Показывает локальные HP, броню, пинг и прочность каждой части брони.", true);
        add("hud_editor", "Интерфейс", "HUD Editor", "Открывает редактор: перетаскивание панелей HUD и сохранение расположения.", true);
        add("hud_scale", "Интерфейс", "HUD Scale", "Настраивает масштаб всех панелей VYRO отдельно от стандартного HUD Minecraft.", true);
        add("keybind_manager", "Интерфейс", "Keybind Manager", "Переназначает клавиши меню, меток и навигации.", true);
        add("quick_profiles", "Интерфейс", "Quick Profiles", "Переключает профили PvP, PvE и Survival.", true);
        add("module_search", "Интерфейс", "Module Search", "Ищет функции по названию, описанию и категории прямо в меню.", true);
        add("minimal_hud", "Интерфейс", "Minimal HUD", "Скрывает второстепенные панели VYRO, сохраняя FPS и стандартный HUD Minecraft.", true);
        add("statistics", "Интерфейс", "Статистика", "Открывает отдельную статистику текущего сервера или мира.", true);

        add("smart_fps", "Производительность", "Smart FPS Control", "Собирает время кадров, адаптирует бюджет фоновых задач и предлагает обратимые настройки.", true);
        add("freeze_monitor", "Производительность", "Freeze Monitor", "Показывает статистику длинных кадров и микрофризов в HUD.", true);
        add("chunk_optimizer", "Производительность", "Chunk Optimizer", "Планирует лёгкий анализ уже загруженных клиентом чанков; не запрашивает новые чанки.", true);
        add("memory_monitor", "Производительность", "Memory Monitor", "Показывает использование памяти JVM в компактной панели HUD.", true);
        add("entity_load_monitor", "Производительность", "Entity Load Monitor", "Сэмплирует агрегированное количество сущностей и игроков раз в секунду, показывая нагрузку без обхода сущностей.", true);
        add("minimap", "Навигация", "MiniMap", "Локальная карта только уже загруженных клиентом чанков.", true);
        add("diagnostics", "Производительность", "Diagnostics", "Открывает локальную диагностику, копирование и экспорт отчёта.", true);
    }

    private static void add(String id, String category, String title, String description, boolean implemented) {
        FEATURES.put(id, new Feature(id, category, title, description, implemented));
    }

    @Override
    public void onInitializeClient() {
        if (initialized) {
            VyroFpsEngine.LOGGER.warn("VYRO Click GUI initialization was requested more than once; skipping duplicate registrations.");
            return;
        }
        initialized = true;
        configPath = net.fabricmc.loader.api.FabricLoader.getInstance()
            .getConfigDir().resolve("vyro-fps-engine-ui.properties");
        loadConfig();
        HudScale.initialize();
        if (isEnabled("dynamic_hand_light") && !DynamicHandLight.setEnabled(true)) {
            FEATURES.get("dynamic_hand_light").enabled = false;
            saveConfig();
        }

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.vyro_fps_engine.open_menu",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            KEY_CATEGORY
        ));
        openWaypointKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.vyro_fps_engine.waypoints",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_M,
            KEY_CATEGORY
        ));
        quickWaypointInputKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.vyro_fps_engine.quick_waypoint",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_N,
            KEY_CATEGORY
        ));
        previousWaypointKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.vyro_fps_engine.previous_waypoint",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_BRACKET,
            KEY_CATEGORY
        ));
        nextWaypointKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.vyro_fps_engine.next_waypoint",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_BRACKET,
            KEY_CATEGORY
        ));
        saveDeathWaypointKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.vyro_fps_engine.save_death_waypoint",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            KEY_CATEGORY
        ));
        triggerBotKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.vyro_fps_engine.trigger_bot",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            KEY_CATEGORY
        ));

        HudLayout.initialize();
        FieldReadinessOverlay.initialize();
        FoodStatusHud.initialize();
        FoodStatusHud.setEnabled(isEnabled("food_status"));
        SurvivalStatusHud.initialize();
        SurvivalStatusHud.setOxygenEnabled(isEnabled("oxygen_status"));
        SurvivalStatusHud.setMountEnabled(isEnabled("mount_status"));
        EquipmentHud.initialize();
        EquipmentHud.setArmorEnabled(isEnabled("armor_hud"));
        EquipmentHud.setWeaponEnabled(isEnabled("weapon_hud"));
        EquipmentHud.setOffhandEnabled(isEnabled("offhand_hud"));
        EquipmentHud.setPotionsEnabled(isEnabled("potion_tracker"));
        EquipmentHud.setTotemsEnabled(isEnabled("totem_counter"));
        EquipmentHud.setDurabilityWarningEnabled(isEnabled("durability_warning"));
        DeathCoordinates.initialize();
        DeathCoordinates.setEnabled(isEnabled("death_coordinates"));
        MiningHelper.initialize();
        MiningHelper.setEnabled(isEnabled("mining_helper"));
        CropReadinessHud.initialize();
        BlockInspector.initialize();
        BlockInspector.setEnabled(isEnabled("block_inspector"));
        CropReadinessHud.setEnabled(isEnabled("smart_farm"));
        Waypoints.initialize();
        Waypoints.setEnabled(isEnabled("waypoints"));
        MiniMapHud.initialize();
        MiniMapHud.setEnabled(isEnabled("minimap"));
        ChunkPreparationCoordinator.setEnabled(isEnabled("chunk_optimizer"));
        setSmartFpsEnabled(isEnabled("smart_fps"));
        CombatHud.initialize();
        CombatHud.setCpsEnabled(isEnabled("cps_counter"));
        CombatHud.setHitIndicatorEnabled(isEnabled("hit_indicator"));
        CombatHud.setCombatTimerEnabled(isEnabled("combat_timer"));
        CombatHud.setAttackCooldownEnabled(isEnabled("attack_cooldown"));
        CombatHud.setReachEnabled(isEnabled("reach_display"));
        CombatHud.setTargetInfoEnabled(isEnabled("target_info"));
        AutoSprint.initialize();
        AutoSprint.setEnabled(isEnabled("auto_sprint"));
        TriggerBot.initialize();
        TriggerBot.setEnabled(isEnabled("trigger_bot"));
        AutoFish.initialize();
        AutoFish.setEnabled(isEnabled("auto_fish"));
        FieldReadinessOverlay.setEnabled(isEnabled("readiness_panel"));
        PerformanceHud.initialize();
        PerformanceHud.setFrameMonitorEnabled(isEnabled("freeze_monitor"));
        PerformanceHud.setMemoryMonitorEnabled(isEnabled("memory_monitor"));
        PerformanceHud.setEntityMonitorEnabled(isEnabled("entity_load_monitor"));
        if (!"CUSTOM".equals(activeProfile)) applyProfile(activeProfile, false);

        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "click_gui_fps"),
            (context, tickCounter) -> HudScale.renderScaled(context, () -> VyroClickGui.renderFpsCounter(context, tickCounter))
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.wasPressed()) {
                if (client.currentScreen != null
                    && client.currentScreen.getClass().getName().startsWith("studio.minereal.vyro.VyroClickGui$")) {
                    client.setScreen(null);
                } else if (client.currentScreen == null) {
                    client.setScreen(new ClickScreen());
                }
            }
            if (client.currentScreen == null) {
                while (triggerBotKey.wasPressed()) {
                    // B controls only the auto-hit permission. The module itself is
                    // enabled/disabled exclusively from the VYRO module menu.
                    boolean autoHit = !TriggerBot.isAutoAttackEnabled();
                    TriggerBot.setAutoAttackEnabled(autoHit);
                    if (client.player != null) {
                        client.player.sendMessage(Text.literal(autoHit
                            ? "§a[VYRO] Trigger Bot: AUTO-HIT ON"
                            : "§e[VYRO] Trigger Bot: AUTO-HIT OFF"), true);
                    }
                }
            }
            while (openWaypointKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new WaypointScreen());
                else if (client.currentScreen instanceof QuickWaypointInputScreen) client.setScreen(null);
            }
            while (quickWaypointInputKey.wasPressed()) {
                if (client.currentScreen instanceof QuickWaypointInputScreen) client.setScreen(null);
                else if (client.currentScreen == null) client.setScreen(new QuickWaypointInputScreen());
            }
            if (client.currentScreen == null) {
                while (previousWaypointKey.wasPressed()) Waypoints.selectPrevious();
                while (nextWaypointKey.wasPressed()) Waypoints.selectNext();
                while (saveDeathWaypointKey.wasPressed()) {
                    if (client.player != null) {
                        boolean saved = DeathCoordinates.addAsWaypoint();
                        client.player.sendMessage(Text.literal(saved
                            ? "§a[VYRO] Последняя смерть добавлена в метки."
                            : "§e[VYRO] Нет доступной смерти в этом измерении или список меток заполнен."), true);
                    }
                }
            }
        });
    }

    private static void renderFpsCounter(DrawContext context, RenderTickCounter tickCounter) {
        if (!isEnabled("fps_counter")) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        // Sample actual HUD frame intervals instead of relying on Minecraft's
        // coarser built-in FPS display update cadence.
        long now = System.nanoTime();
        if (lastFpsFrameNanos != 0L) {
            long frameNanos = now - lastFpsFrameNanos;
            if (frameNanos > 0L && frameNanos < 5_000_000_000L) {
                double instantFps = 1_000_000_000.0 / frameNanos;
                if (Double.isFinite(instantFps) && instantFps > 0.0 && instantFps < 1000.0) {
                    smoothedFps = smoothedFps == 0.0
                        ? instantFps : smoothedFps * 0.82 + instantFps * 0.18;
                }
            }
        }
        lastFpsFrameNanos = now;
        if (smoothedFps <= 0.0) return;

        if (now - lastFpsTextUpdateNanos >= 250_000_000L) {
            cachedFpsValue = (int) Math.round(smoothedFps);
            lastFpsTextUpdateNanos = now;
        }
        String value = cachedFpsValue + " FPS";
        int width = client.textRenderer.getWidth(value);
        int x = (client.getWindow().getScaledWidth() - width) / 2;
        int y = client.getWindow().getScaledHeight() - 69;
        // Text and its value only; color is the sole status indicator.
        int color = cachedFpsValue >= 50 ? GREEN : cachedFpsValue >= 30 ? ORANGE : RED;
        context.drawTextWithShadow(client.textRenderer, Text.literal(value), x, y, color);
    }

    public static boolean isMinimalHudEnabled() { return isEnabled("minimal_hud"); }

    private static boolean isEnabled(String id) {
        Feature feature = FEATURES.get(id);
        return feature != null && feature.enabled;
    }

    private static void setEnabled(Feature feature, boolean enabled) {
        if (!feature.implemented) return;
        feature.enabled = enabled;
        if ("fps_counter".equals(feature.id)) {
            // Do not carry a stale smoothed value across HUD disable/enable cycles.
            lastFpsFrameNanos = 0L;
            lastFpsTextUpdateNanos = 0L;
            smoothedFps = 0.0;
            cachedFpsValue = 0;
        }
        activeProfile = "CUSTOM";
        if ("readiness_panel".equals(feature.id)) {
            FieldReadinessOverlay.setEnabled(enabled);
        } else if ("armor_hud".equals(feature.id)) {
            EquipmentHud.setArmorEnabled(enabled);
        } else if ("weapon_hud".equals(feature.id)) {
            EquipmentHud.setWeaponEnabled(enabled);
        } else if ("offhand_hud".equals(feature.id)) {
            EquipmentHud.setOffhandEnabled(enabled);
        } else if ("potion_tracker".equals(feature.id)) {
            EquipmentHud.setPotionsEnabled(enabled);
        } else if ("totem_counter".equals(feature.id)) {
            EquipmentHud.setTotemsEnabled(enabled);
        } else if ("durability_warning".equals(feature.id)) {
            EquipmentHud.setDurabilityWarningEnabled(enabled);
        } else if ("death_coordinates".equals(feature.id)) {
            DeathCoordinates.setEnabled(enabled);
        } else if ("mining_helper".equals(feature.id)) {
            MiningHelper.setEnabled(enabled);
        } else if ("smart_farm".equals(feature.id)) {
            CropReadinessHud.setEnabled(enabled);
        } else if ("block_inspector".equals(feature.id)) {
            BlockInspector.setEnabled(enabled);
        } else if ("food_status".equals(feature.id)) {
            FoodStatusHud.setEnabled(enabled);
        } else if ("oxygen_status".equals(feature.id)) {
            SurvivalStatusHud.setOxygenEnabled(enabled);
        } else if ("mount_status".equals(feature.id)) {
            SurvivalStatusHud.setMountEnabled(enabled);
        } else if ("waypoints".equals(feature.id)) {
            Waypoints.setEnabled(enabled);
        } else if ("minimap".equals(feature.id)) {
            MiniMapHud.setEnabled(enabled);
        } else if ("chunk_optimizer".equals(feature.id)) {
            ChunkPreparationCoordinator.setEnabled(enabled);
        } else if ("dynamic_hand_light".equals(feature.id)) {
            if (!DynamicHandLight.setEnabled(enabled)) {
                feature.enabled = false;
                MinecraftClient client = MinecraftClient.getInstance();                if (client.player != null) {                    client.player.sendMessage(Text.literal("§e[VYRO] Для Dynamic Hand Light нужен установленный Fabric-мод LambDynamicLights."), true);
                }
            }
        } else if ("smart_fps".equals(feature.id)) {
            setSmartFpsEnabled(enabled);
        } else if ("cps_counter".equals(feature.id)) {
            CombatHud.setCpsEnabled(enabled);
        } else if ("hit_indicator".equals(feature.id)) {
            CombatHud.setHitIndicatorEnabled(enabled);
        } else if ("combat_timer".equals(feature.id)) {
            CombatHud.setCombatTimerEnabled(enabled);
        } else if ("attack_cooldown".equals(feature.id)) {
            CombatHud.setAttackCooldownEnabled(enabled);
        } else if ("reach_display".equals(feature.id)) {
            CombatHud.setReachEnabled(enabled);
        } else if ("target_info".equals(feature.id)) {
            CombatHud.setTargetInfoEnabled(enabled);
        } else if ("auto_sprint".equals(feature.id)) {
            AutoSprint.setEnabled(enabled);
        } else if ("trigger_bot".equals(feature.id)) {
            TriggerBot.setEnabled(enabled);
        } else if ("auto_fish".equals(feature.id)) {
            AutoFish.setEnabled(enabled);
        } else if ("freeze_monitor".equals(feature.id)) {
            PerformanceHud.setFrameMonitorEnabled(enabled);
        } else if ("memory_monitor".equals(feature.id)) {
            PerformanceHud.setMemoryMonitorEnabled(enabled);
        } else if ("entity_load_monitor".equals(feature.id)) {
            PerformanceHud.setEntityMonitorEnabled(enabled);
        }
        saveConfig();
    }

    private static void loadConfig() {
        if (configPath == null || !Files.isRegularFile(configPath)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(configPath)) {
            properties.load(input);
            VyroUiTheme.setEffectsEnabled(Boolean.parseBoolean(properties.getProperty("ui_effects", "true")));
            activeProfile = properties.getProperty("active_profile", "CUSTOM");
            if (!List.of("CUSTOM", "PVP", "PVE", "SURVIVAL").contains(activeProfile)) activeProfile = "CUSTOM";
            for (Feature feature : FEATURES.values()) {
                // All modules default to OFF. Only implemented modules accept saved ON states.
                feature.enabled = feature.implemented
                    && Boolean.parseBoolean(properties.getProperty(feature.id, "false"));
            }
        } catch (IOException | IllegalArgumentException exception) {
            // A damaged properties file must not prevent the client from starting.
            activeProfile = "CUSTOM";
            for (Feature feature : FEATURES.values()) feature.enabled = false;
            VyroFpsEngine.LOGGER.warn("Could not load VYRO UI settings; using safe defaults", exception);
        }
    }

    private static void applyProfile(String profile, boolean persist) {
        String normalized = ProfilePresets.normalize(profile);
        java.util.Set<String> enabled = ProfilePresets.enabledModules(normalized);
        if (!"CUSTOM".equals(normalized)) {
            for (Feature feature : FEATURES.values()) {
                if (feature.implemented && !"quick_profiles".equals(feature.id)) {
                    feature.enabled = enabled.contains(feature.id);
                    applyFeatureState(feature);
                }
            }
        }
        activeProfile = normalized;
        if (persist) saveConfig();
    }

    private static void setSmartFpsEnabled(boolean enabled) {
        if (enabled) {
            VnaeController.setEnabled(true);
        } else {
            VnaeSettingsRuntime.restore(MinecraftClient.getInstance());
            VnaeController.setEnabled(false);
        }
    }

    private static void applyFeatureState(Feature feature) {
        // Reuse the same wiring as manual toggles without recursively saving per module.
        if ("readiness_panel".equals(feature.id)) FieldReadinessOverlay.setEnabled(feature.enabled);
        else if ("armor_hud".equals(feature.id)) EquipmentHud.setArmorEnabled(feature.enabled);
        else if ("weapon_hud".equals(feature.id)) EquipmentHud.setWeaponEnabled(feature.enabled);
        else if ("offhand_hud".equals(feature.id)) EquipmentHud.setOffhandEnabled(feature.enabled);
        else if ("potion_tracker".equals(feature.id)) EquipmentHud.setPotionsEnabled(feature.enabled);
        else if ("totem_counter".equals(feature.id)) EquipmentHud.setTotemsEnabled(feature.enabled);
        else if ("durability_warning".equals(feature.id)) EquipmentHud.setDurabilityWarningEnabled(feature.enabled);
        else if ("death_coordinates".equals(feature.id)) DeathCoordinates.setEnabled(feature.enabled);
        else if ("mining_helper".equals(feature.id)) MiningHelper.setEnabled(feature.enabled);
        else if ("smart_farm".equals(feature.id)) CropReadinessHud.setEnabled(feature.enabled);
        else if ("block_inspector".equals(feature.id)) BlockInspector.setEnabled(feature.enabled);
        else if ("food_status".equals(feature.id)) FoodStatusHud.setEnabled(feature.enabled);
        else if ("oxygen_status".equals(feature.id)) SurvivalStatusHud.setOxygenEnabled(feature.enabled);
        else if ("mount_status".equals(feature.id)) SurvivalStatusHud.setMountEnabled(feature.enabled);
        else if ("waypoints".equals(feature.id)) Waypoints.setEnabled(feature.enabled);
        else if ("minimap".equals(feature.id)) MiniMapHud.setEnabled(feature.enabled);
        else if ("chunk_optimizer".equals(feature.id)) ChunkPreparationCoordinator.setEnabled(feature.enabled);
        else if ("dynamic_hand_light".equals(feature.id)) {
            if (!DynamicHandLight.setEnabled(feature.enabled)) feature.enabled = false;
        }
        else if ("smart_fps".equals(feature.id)) setSmartFpsEnabled(feature.enabled);
        else if ("cps_counter".equals(feature.id)) CombatHud.setCpsEnabled(feature.enabled);
        else if ("hit_indicator".equals(feature.id)) CombatHud.setHitIndicatorEnabled(feature.enabled);
        else if ("combat_timer".equals(feature.id)) CombatHud.setCombatTimerEnabled(feature.enabled);
        else if ("attack_cooldown".equals(feature.id)) CombatHud.setAttackCooldownEnabled(feature.enabled);
        else if ("reach_display".equals(feature.id)) CombatHud.setReachEnabled(feature.enabled);
        else if ("target_info".equals(feature.id)) CombatHud.setTargetInfoEnabled(feature.enabled);
        else if ("auto_sprint".equals(feature.id)) AutoSprint.setEnabled(feature.enabled);
        else if ("trigger_bot".equals(feature.id)) TriggerBot.setEnabled(feature.enabled);
        else if ("auto_fish".equals(feature.id)) AutoFish.setEnabled(feature.enabled);
        else if ("freeze_monitor".equals(feature.id)) PerformanceHud.setFrameMonitorEnabled(feature.enabled);
        else if ("memory_monitor".equals(feature.id)) PerformanceHud.setMemoryMonitorEnabled(feature.enabled);
        else if ("entity_load_monitor".equals(feature.id)) PerformanceHud.setEntityMonitorEnabled(feature.enabled);
    }

    private static void saveConfig() {
        if (configPath == null) return;
        Properties properties = new Properties();
        for (Feature feature : FEATURES.values()) {
            properties.setProperty(feature.id, Boolean.toString(feature.enabled));
        }
        properties.setProperty("active_profile", activeProfile);
        properties.setProperty("ui_effects", Boolean.toString(VyroUiTheme.effectsEnabled()));
        Path temporaryPath = configPath.resolveSibling(configPath.getFileName() + ".tmp");
        try {
            Files.createDirectories(configPath.getParent());
            try (OutputStream output = Files.newOutputStream(temporaryPath)) {
                properties.store(output, "VYRO FPS Engine module states");
                output.flush();
            }
            try {
                Files.move(temporaryPath, configPath,
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporaryPath, configPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            VyroFpsEngine.LOGGER.warn("Could not save VYRO UI settings", exception);
            try {
                Files.deleteIfExists(temporaryPath);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
        }
    }


    /** Small non-pausing XYZ entry panel positioned immediately below the HUD minimap. */
    private static final class QuickWaypointInputScreen extends Screen {
        private TextFieldWidget coordinates;
        private String feedback = "Введи X Y Z и нажми Enter";
        private int panelWidth;
        private int panelY;
        private int panelX;
        private int panelHeight = PANEL_HEIGHT;
        private static final int PANEL_HEIGHT = 58;

        QuickWaypointInputScreen() {
            super(Text.literal("VYRO Quick Waypoint"));
        }

        @Override
        protected void init() {
            panelWidth = Math.max(1, Math.min(190, width - 14));
            panelHeight = Math.max(1, Math.min(PANEL_HEIGHT, height - 14));
            panelX = Math.max(0, (width - panelWidth) / 2);
            int preferredY = MiniMapHud.isEnabled() ? 140 : 7;
            panelY = Math.max(0, Math.min(preferredY, height - panelHeight));
            coordinates = new TextFieldWidget(textRenderer, panelX + 7, panelY + 18,
                Math.max(1, panelWidth - 14), 20, Text.literal("XYZ"));
            coordinates.setMaxLength(80);
            coordinates.setPlaceholder(Text.literal("Дом 120 64 -350"));
            addDrawableChild(coordinates);
            setInitialFocus(coordinates);
        }

        @Override
        @Override
        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            VyroUiTheme.backdrop(context, width, height, VyroUiTheme.effectsEnabled());
            panelWidth = Math.max(1, Math.min(430, width - 16));
            panelHeight = Math.max(1, Math.min(240, height - 16));
            panelX = (width - panelWidth) / 2;
            panelY = (height - panelHeight) / 2;
            VyroUiTheme.panel(context, panelX, panelY, panelWidth, panelHeight);
            context.drawTextWithShadow(textRenderer, Text.literal("VYRO  /  ПРОФИЛИ"),
                panelX + 14, panelY + 12, VyroUiTheme.ORANGE);
            String profileLabel = switch (activeProfile) {
                case "PVP" -> "PvP";
                case "PVE" -> "PvE";
                case "SURVIVAL" -> "Survival";
                default -> "Custom";
            };
            context.drawTextWithShadow(textRenderer,
                Text.literal("Активный профиль: " + profileLabel + "  ·  ESC — назад"),
                panelX + 14, panelY + 29, VyroUiTheme.MUTED);
            int top = panelY + 48;
            int rowHeight = Math.max(24, Math.min(43, (panelHeight - 78) / ids.length));
            int rowWidth = Math.max(1, panelWidth - 24);
            for (int i = 0; i < ids.length; i++) {
                int y = top + i * rowHeight;
                boolean selected = ids[i].equals(activeProfile);
                boolean hovered = mouseX >= panelX + 12 && mouseX <= panelX + 12 + rowWidth
                    && mouseY >= y && mouseY < y + rowHeight - 3;
                VyroUiTheme.card(context, panelX + 12, y, rowWidth, Math.max(1, rowHeight - 3),
                    selected || hovered);
                context.fill(panelX + 14, y + 3, panelX + 16, y + rowHeight - 6,
                    selected ? VyroUiTheme.GREEN : VyroUiTheme.PURPLE_DARK);
                context.drawTextWithShadow(textRenderer, Text.literal(names[i]),
                    panelX + 23, y + 4, selected ? VyroUiTheme.GREEN : VyroUiTheme.TEXT);
                context.drawTextWithShadow(textRenderer,
                    Text.literal(textRenderer.trimToWidth(descriptions[i], Math.max(1, rowWidth - 42))),
                    panelX + 23, y + 17, VyroUiTheme.MUTED);
            }
            super.render(context, mouseX, mouseY, delta);
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            int keyCode = input.key();
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_N) {
                MinecraftClient.getInstance().setScreen(null);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_M) {
                MinecraftClient.getInstance().setScreen(new WaypointScreen());
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER && coordinates != null) {
                if (Waypoints.getWaypointCount() >= Waypoints.MAX_WAYPOINTS) {
                    feedback = "Достигнут лимит " + Waypoints.MAX_WAYPOINTS + " меток";
                } else if (Waypoints.addCoordinates(coordinates.getText())) {
                    feedback = "Метка сохранена";
                    coordinates.setText("");
                } else {
                    feedback = "Ошибка: нужны 3 числа и загруженный мир";
                }
                return true;
            }
            return super.keyPressed(input);
        }

        @Override
        public boolean shouldPause() {
            return false;
        }
    }

    /** Compact graphical waypoint manager; no chat commands are registered. */
    private static final class WaypointScreen extends Screen {
        private TextFieldWidget coordinates;
        private String feedback = "XYZ: например 120 64 -350";
        private int panelX;
        private int panelY;
        private int panelWidth;
        private int panelHeight;
        private int listTop;
        private int mapCellSize;
        private int mapTopOffset;
        private int inputLabelY;
        private int inputY;
        private int feedbackY;
        private int listHeaderY;
        private int waypointScrollOffset;
        private boolean editingSelected;

        WaypointScreen() {
            super(Text.literal("VYRO Waypoints"));
        }

        @Override
        protected void init() {
            panelWidth = Math.max(1, Math.min(340, width - 12));
            panelHeight = Math.max(1, Math.min(360, height - 12));
            panelX = (width - panelWidth) / 2;
            panelY = (height - panelHeight) / 2;
            mapCellSize = Math.max(1, Math.min(height < 280 ? 2 : height < 360 ? 3 : 4,
                Math.max(1, (panelWidth - 28) / 25)));
            mapTopOffset = height < 300 ? 42 : 54;
            int mapSize = 25 * mapCellSize;
            inputLabelY = mapTopOffset + mapSize + 5;
            inputY = inputLabelY + 14;
            feedbackY = inputY + 24;
            listHeaderY = feedbackY + 20;
            listTop = panelY + listHeaderY + 18;
            revealSelectedWaypoint();
            coordinates = new TextFieldWidget(textRenderer, panelX + 14, panelY + inputY,
                Math.max(1, panelWidth - 28), 20, Text.literal("XYZ"));
            coordinates.setMaxLength(80);
            coordinates.setPlaceholder(Text.literal("120 64 -350"));
            addDrawableChild(coordinates);
            setInitialFocus(coordinates);
            MiniMapHud.setPreviewEnabled(true);
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            VyroUiTheme.backdrop(context, width, height, VyroUiTheme.effectsEnabled());
            VyroUiTheme.panel(context, panelX, panelY, panelWidth, panelHeight);
            context.drawTextWithShadow(textRenderer, Text.literal("VYRO  /  МЕТКИ"),
                panelX + 14, panelY + 12, VyroUiTheme.ORANGE);
            context.drawTextWithShadow(textRenderer, Text.literal("Локальная карта уже исследованных чанков"),
                panelX + 14, panelY + 27, VyroUiTheme.MUTED);
            int mapSize = 25 * mapCellSize;
            VyroUiTheme.card(context, panelX + 10, panelY + mapTopOffset - 3,
                mapSize + 8, mapSize + 8, false);
            MiniMapHud.renderMapOnly(context, panelX + 14, panelY + mapTopOffset, mapCellSize);
            context.drawTextWithShadow(textRenderer,
                Text.literal((editingSelected ? "РЕДАКТИРОВАНИЕ МЕТКИ" : "ИМЯ (НЕОБЯЗАТЕЛЬНО) + XYZ")
                    + "  ·  ENTER — " + (editingSelected ? "ОБНОВИТЬ" : "СОХРАНИТЬ")),
                panelX + 14, panelY + inputLabelY, VyroUiTheme.TEXT);
            super.render(context, mouseX, mouseY, delta);
            context.drawTextWithShadow(textRenderer, Text.literal(feedback),
                panelX + 14, panelY + feedbackY,
                feedback.startsWith("Сохранена") || feedback.startsWith("Метка обновлена")
                    ? VyroUiTheme.GREEN : VyroUiTheme.MUTED);
            int maxRows = getVisibleWaypointRows();
            int totalWaypoints = Waypoints.getWaypointCount();
            waypointScrollOffset = Math.max(0, Math.min(waypointScrollOffset,
                Math.max(0, totalWaypoints - maxRows)));
            if (maxRows > 0) {
                String listTitle = "СОХРАНЁННЫЕ МЕТКИ  ·  " + totalWaypoints;
                if (totalWaypoints > maxRows) listTitle += "  ·  " + (waypointScrollOffset + 1)
                    + "-" + Math.min(totalWaypoints, waypointScrollOffset + maxRows);
                context.drawTextWithShadow(textRenderer, Text.literal(listTitle),
                    panelX + 14, panelY + listHeaderY, VyroUiTheme.PURPLE);
                context.enableScissor(panelX + 12, listTop, panelX + panelWidth - 12,
                    Math.min(panelY + panelHeight - 42, listTop + maxRows * 20));
                if (totalWaypoints == 0) {
                    context.drawTextWithShadow(textRenderer, Text.literal("Пока нет меток — введи XYZ выше"),
                        panelX + 18, listTop + 5, VyroUiTheme.MUTED);
                }
                for (int row = 0; row < Math.min(maxRows, totalWaypoints - waypointScrollOffset); row++) {
                    int index = waypointScrollOffset + row;
                    int y = listTop + row * 20;
                    boolean active = index == Waypoints.getSelectedIndex();
                    VyroUiTheme.card(context, panelX + 12, y, panelWidth - 24, 18, active);
                    String summary = Waypoints.getWaypointSummary(index)
                        + Waypoints.getWaypointDistanceSummary(index);
                    context.drawTextWithShadow(textRenderer,
                        Text.literal((active ? "◆ " : "  ") + summary),
                        panelX + 18, y + 5, active ? VyroUiTheme.GREEN : VyroUiTheme.TEXT);
                }
                context.disableScissor();
            }
            if (panelHeight >= 260) {
                String dimensionState = Waypoints.getWaypointDimensionStatus(Waypoints.getSelectedIndex());
                context.drawTextWithShadow(textRenderer,
                    Text.literal(dimensionState + "  ·  F2 — ИЗМЕНИТЬ  ·  C — КОПИЯ  ·  B — ЭКСПОРТ  ·  R — БЛИЖНИЕ"),
                    panelX + 14, panelY + panelHeight - 20,
                    dimensionState.equals("ДРУГАЯ РАЗМЕРНОСТЬ")
                        ? VyroUiTheme.ORANGE : VyroUiTheme.MUTED);
            }
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            int keyCode = input.key();
            if (keyCode == GLFW.GLFW_KEY_M) {
                closeScreen();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_F2 && (coordinates == null || !coordinates.isFocused())) {
                if (Waypoints.getWaypointCount() > 0) {
                    coordinates.setText(Waypoints.getSelectedCoordinatesInput());
                    coordinates.setFocused(true);
                    editingSelected = true;
                    feedback = "Измени имя или XYZ и нажми Enter";
                } else {
                    feedback = "Сначала создай метку";
                }
                return true;
            }
            if ((keyCode == GLFW.GLFW_KEY_C || keyCode == GLFW.GLFW_KEY_B)
                && (coordinates == null || !coordinates.isFocused())) {
                if (Waypoints.getWaypointCount() == 0) {
                    feedback = "Нет меток для копирования";
                } else {
                    MinecraftClient client = MinecraftClient.getInstance();
                    if (keyCode == GLFW.GLFW_KEY_C) {
                        client.keyboard.setClipboard(Waypoints.getSelectedExportLine());
                        feedback = "Активная метка скопирована";
                    } else {
                        client.keyboard.setClipboard(Waypoints.exportAll());
                        feedback = "Экспортированы все метки: " + Waypoints.getWaypointCount();
                    }
                }
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_R && (coordinates == null || !coordinates.isFocused())) {
                Waypoints.sortByDistance();
                waypointScrollOffset = 0;
                revealSelectedWaypoint();
                feedback = "Метки отсортированы по расстоянию";
                return true;
            }
            // Backspace and Delete must remain available for editing the XYZ field.
            if (keyCode == GLFW.GLFW_KEY_DELETE && (coordinates == null || !coordinates.isFocused())) {
                if (Waypoints.getWaypointCount() > 0) {
                    Waypoints.removeSelected();
                    feedback = "Активная метка удалена";
                    revealSelectedWaypoint();
                }
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER && coordinates != null) {
                if (editingSelected) {
                    if (Waypoints.updateSelectedCoordinates(coordinates.getText())) {
                        feedback = "Метка обновлена";
                        editingSelected = false;
                        coordinates.setText("");
                        revealSelectedWaypoint();
                    } else {
                        feedback = "Ошибка: проверь имя и три координаты";
                    }
                } else if (Waypoints.getWaypointCount() >= Waypoints.MAX_WAYPOINTS) {
                    feedback = "Достигнут лимит " + Waypoints.MAX_WAYPOINTS + " меток";
                } else if (Waypoints.addCoordinates(coordinates.getText())) {
                    feedback = "Сохранена новая метка";
                    coordinates.setText("");
                    revealSelectedWaypoint();
                } else {
                    feedback = "Ошибка: введи три числа и зайди в мир";
                }
                return true;
            }
            return super.keyPressed(input);
        }

        private void closeScreen() {
            MiniMapHud.setPreviewEnabled(false);
            MinecraftClient.getInstance().setScreen(null);
        }

        @Override
        public void close() {
            MiniMapHud.setPreviewEnabled(false);
            super.close();
        }

        private int getVisibleWaypointRows() {
            return Math.max(0, (panelY + panelHeight - 42 - listTop) / 20);
        }

        /** Keep the active point visible after opening the manager, adding, or deleting. */
        private void revealSelectedWaypoint() {
            int rows = getVisibleWaypointRows();
            int count = Waypoints.getWaypointCount();
            if (rows <= 0 || count <= 0) {
                waypointScrollOffset = 0;
                return;
            }
            int selected = Waypoints.getSelectedIndex();
            int maxOffset = Math.max(0, count - rows);
            if (selected < waypointScrollOffset) {
                waypointScrollOffset = selected;
            } else if (selected >= waypointScrollOffset + rows) {
                waypointScrollOffset = selected - rows + 1;
            }
            waypointScrollOffset = Math.max(0, Math.min(maxOffset, waypointScrollOffset));
        }

        @Override
        @Override
        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            int top = panelY + 48;
            int rowHeight = Math.max(24, Math.min(43, (panelHeight - 78) / ids.length));
            int rowWidth = Math.max(1, panelWidth - 24);
            for (int i = 0; i < ids.length; i++) {
                int y = top + i * rowHeight;
                if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                    && click.x() >= panelX + 12 && click.x() <= panelX + 12 + rowWidth
                    && click.y() >= y && click.y() < y + rowHeight - 3) {
                    applyProfile(ids[i], true);
                    MinecraftClient.getInstance().setScreen(new ClickScreen());
                    return true;
                }
            }
            return super.mouseClicked(click, doubled);
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
            int maxRows = getVisibleWaypointRows();
            int listBottom = listTop + maxRows * 20;
            if (maxRows > 0 && mouseX >= panelX + 12 && mouseX <= panelX + panelWidth - 12
                && mouseY >= listTop && mouseY < listBottom) {
                int maxOffset = Math.max(0, Waypoints.getWaypointCount() - maxRows);
                int step = verticalAmount > 0 ? -1 : verticalAmount < 0 ? 1 : 0;
                waypointScrollOffset = Math.max(0, Math.min(maxOffset, waypointScrollOffset + step));
                return true;
            }
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }

        @Override
        public boolean shouldPause() {
            return false;
        }
    }

    private static final class KeybindScreen extends Screen {
        private int panelX, panelY, panelWidth, panelHeight;
        private String listeningId;
        private String feedback = "Нажми на строку, затем нажми новую клавишу.";
        private final List<KeyEntry> entries = List.of(
            new KeyEntry("menu", "Открыть главное меню", openMenuKey),
            new KeyEntry("waypoints", "Менеджер меток", openWaypointKey),
            new KeyEntry("quick_waypoint", "Быстрый ввод XYZ", quickWaypointInputKey),
            new KeyEntry("previous_waypoint", "Предыдущая метка", previousWaypointKey),
            new KeyEntry("next_waypoint", "Следующая метка", nextWaypointKey),
            new KeyEntry("save_death_waypoint", "Сохранить последнюю смерть как метку", saveDeathWaypointKey),
            new KeyEntry("trigger_bot", "Trigger Bot: автоудары ON/OFF (B)", triggerBotKey)
        );

        KeybindScreen() { super(Text.literal("VYRO Keybind Manager")); }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            // Transparent screen overlay: keep the world visible.
            panelWidth = Math.min(390, width - 20);
            panelHeight = Math.min(300, height - 20);
            panelX = (width - panelWidth) / 2;
            panelY = (height - panelHeight) / 2;
            context.fill(panelX - 3, panelY - 3, panelX + panelWidth + 3, panelY + panelHeight + 3, 0x52000000);
            context.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, PANEL);
            context.fill(panelX, panelY, panelX + panelWidth, panelY + 3, ORANGE);
            context.fill(panelX + 2, panelY + 3, panelX + 4, panelY + panelHeight - 2, 0xFF5B467D);
            context.fill(panelX + panelWidth - 4, panelY + 3, panelX + panelWidth - 2, panelY + panelHeight - 2, 0xFF5B467D);
            context.drawTextWithShadow(textRenderer, Text.literal("VYRO  KEYBIND MANAGER"),
                panelX + 13, panelY + 13, ORANGE);
            context.drawTextWithShadow(textRenderer, Text.literal("ЛКМ — назначить клавишу  •  R — сбросить все"),
                panelX + 13, panelY + 30, MUTED);
            int top = panelY + 52;
            for (int i = 0; i < entries.size(); i++) {
                KeyEntry entry = entries.get(i);
                int y = top + i * 31;
                boolean selected = entry.id.equals(listeningId);
                boolean hovered = mouseX >= panelX + 10 && mouseX <= panelX + panelWidth - 10
                    && mouseY >= y && mouseY < y + 27;
                context.fill(panelX + 10, y, panelX + panelWidth - 10, y + 27,
                    selected ? 0xFF3A2416 : hovered ? 0xFF292929 : PANEL_ALT);
                context.drawTextWithShadow(textRenderer, Text.literal(entry.title),
                    panelX + 18, y + 9, selected ? ORANGE : WHITE);
                String key = selected ? "НАЖМИ КЛАВИШУ" : entry.binding.getBoundKeyLocalizedText().getString();
                int keyWidth = textRenderer.getWidth(key);
                context.drawTextWithShadow(textRenderer, Text.literal(key),
                    panelX + panelWidth - 18 - keyWidth, y + 9, selected ? GREEN : MUTED);
            }
            int footer = top + entries.size() * 31 + 4;
            context.drawTextWithShadow(textRenderer, Text.literal(feedback),
                panelX + 13, footer, listeningId == null ? MUTED : GREEN);
            context.drawTextWithShadow(textRenderer, Text.literal("ESC — назад  ·  BACKSPACE — сброс клавиши"),
                panelX + 13, panelY + panelHeight - 18, MUTED);
            super.render(context, mouseX, mouseY, delta);
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            int top = panelY + 52;
            for (int i = 0; i < entries.size(); i++) {
                int y = top + i * 31;
                if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                    && click.x() >= panelX + 10 && click.x() <= panelX + panelWidth - 10
                    && click.y() >= y && click.y() < y + 27) {
                    listeningId = entries.get(i).id;
                    feedback = "Ожидаю новую клавишу…";
                    return true;
                }
            }
            return super.mouseClicked(click, doubled);
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            int key = input.key();
            if (listeningId == null && key == GLFW.GLFW_KEY_R) {
                openMenuKey.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_G));
                openWaypointKey.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_M));
                quickWaypointInputKey.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_N));
                previousWaypointKey.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_LEFT_BRACKET));
                nextWaypointKey.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_RIGHT_BRACKET));
                saveDeathWaypointKey.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_K));
                triggerBotKey.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_B));
                KeyBinding.updateKeysByCode();
                MinecraftClient.getInstance().options.write();
                feedback = "Все клавиши восстановлены по умолчанию.";
                return true;
            }
            if (listeningId != null) {
                if (key == GLFW.GLFW_KEY_ESCAPE) {
                    listeningId = null;
                    feedback = "Изменение отменено.";
                    return true;
                }
                KeyEntry selected = entries.stream().filter(e -> e.id.equals(listeningId)).findFirst().orElse(null);
                if (selected != null) {
                    if (key == GLFW.GLFW_KEY_BACKSPACE) {
                        selected.binding.setBoundKey(InputUtil.UNKNOWN_KEY);
                        KeyBinding.updateKeysByCode();
                        MinecraftClient.getInstance().options.write();
                        feedback = selected.title + " — клавиша сброшена.";
                    } else {
                        InputUtil.Key candidate = InputUtil.Type.KEYSYM.createFromCode(key);
                        KeyEntry conflict = entries.stream()
                            .filter(entry -> entry != selected
                                && !InputUtil.UNKNOWN_KEY.equals(candidate)
                                && entry.binding.matchesKey(input))
                            .findFirst().orElse(null);
                        if (conflict != null) {
                            feedback = "Конфликт: клавиша уже назначена — " + conflict.title;
                            listeningId = null;
                            return true;
                        }
                        selected.binding.setBoundKey(candidate);
                        KeyBinding.updateKeysByCode();
                        MinecraftClient.getInstance().options.write();
                        feedback = selected.title + " — " + selected.binding.getBoundKeyLocalizedText().getString();
                    }
                }
                listeningId = null;
                return true;
            }
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                MinecraftClient.getInstance().setScreen(new ClickScreen());
                return true;
            }
            return super.keyPressed(input);
        }

        @Override
        public boolean shouldPause() { return false; }
    }

    private record KeyEntry(String id, String title, KeyBinding binding) {}

    private static final class ProfileScreen extends Screen {
        private int panelX, panelY, panelWidth, panelHeight;
        private final String[] ids = {"PVP", "PVE", "SURVIVAL"};
        private final String[] names = {"PVP", "PVE", "SURVIVAL"};        private final String[] descriptions = {
            "Боевой HUD, счётчики и инструменты PvP.",
            "Ферма, добыча, метки и мониторинг.",            "Сбалансированный набор для обычного выживания."
        };

        ProfileScreen() { super(Text.literal("VYRO Quick Profiles")); }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            // Transparent screen overlay: keep the world visible.
            panelWidth = Math.min(390, width - 20);
            panelHeight = Math.min(220, height - 20);
            panelX = (width - panelWidth) / 2;
            panelY = (height - panelHeight) / 2;
            context.fill(panelX - 3, panelY - 3, panelX + panelWidth + 3, panelY + panelHeight + 3, 0x52000000);
            context.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, PANEL);
            context.fill(panelX, panelY, panelX + panelWidth, panelY + 3, ORANGE);
            context.fill(panelX + 2, panelY + 3, panelX + 4, panelY + panelHeight - 2, 0xFF5B467D);
            context.fill(panelX + panelWidth - 4, panelY + 3, panelX + panelWidth - 2, panelY + panelHeight - 2, 0xFF5B467D);
            context.drawTextWithShadow(textRenderer, Text.literal("VYRO  QUICK PROFILES"),
                panelX + 14, panelY + 14, ORANGE);
            String profileLabel = switch (activeProfile) {
                case "PVP" -> "PvP";
                case "PVE" -> "PvE";
                case "SURVIVAL" -> "Survival";
                default -> "Custom";
            };
            context.drawTextWithShadow(textRenderer, Text.literal("Активный профиль: " + profileLabel + " · Esc — назад"),
                panelX + 14, panelY + 31, MUTED);
            int top = panelY + 56;
            for (int i = 0; i < ids.length; i++) {
                int y = top + i * 43;
                boolean selected = ids[i].equals(activeProfile);
                boolean hovered = mouseX >= panelX + 12 && mouseX <= panelX + panelWidth - 12
                    && mouseY >= y && mouseY < y + 38;
                // Transparent profile rows; the left stripe marks the active profile.
                if (selected) context.fill(panelX + 12, y, panelX + 14, y + 38, GREEN);
                context.drawTextWithShadow(textRenderer, Text.literal(names[i]),
                    panelX + 23, y + 6, selected ? GREEN : WHITE);
                context.drawTextWithShadow(textRenderer, Text.literal(descriptions[i]),
                    panelX + 23, y + 21, MUTED);
            }
            super.render(context, mouseX, mouseY, delta);
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            int top = panelY + 56;
            for (int i = 0; i < ids.length; i++) {
                int y = top + i * 43;
                if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                    && click.x() >= panelX + 12 && click.x() <= panelX + panelWidth - 12
                    && click.y() >= y && click.y() < y + 38) {
                    applyProfile(ids[i], true);
                    MinecraftClient.getInstance().setScreen(new ClickScreen());
                    return true;
                }
            }
            return super.mouseClicked(click, doubled);
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
                MinecraftClient.getInstance().setScreen(new ClickScreen());
                return true;
            }
            return super.keyPressed(input);
        }

        @Override
        public boolean shouldPause() { return false; }
    }

    private static final class Feature {
        final String id;
        final String category;
        final String title;
        final String description;
        final boolean implemented;
        boolean enabled;

        Feature(String id, String category, String title, String description, boolean implemented) {
            this.id = id;
            this.category = category;
            this.title = title;
            this.description = description;
            this.implemented = implemented;
        }
    }

    private static final class ClickScreen extends Screen {
        private String selectedCategory = "PvP";
        private String selectedDescriptionId;
        private String statusFilter = "ALL";
        private TextFieldWidget searchField;
        private int panelX, panelY, panelWidth, panelHeight;
        private int sidebarWidth, rightWidth, contentLeft, contentRight;
        private int categoryTop, categoryHeight, searchY, listTop, listBottom;
        private int rowHeight, scrollOffset, visibleRows;
        private boolean compact;

        ClickScreen() { super(Text.literal("VYRO FPS Engine")); }

        @Override
        protected void init() {
            calculateLayout();
            searchField = new TextFieldWidget(textRenderer, contentLeft, searchY,
                Math.max(72, contentRight - contentLeft - 84), 20, Text.literal("Поиск модулей"));
            searchField.setMaxLength(48);
            searchField.setPlaceholder(Text.literal("Поиск функций…"));
            searchField.setChangedListener(query -> {
                scrollOffset = 0;
                selectedDescriptionId = null;
            });
            addDrawableChild(searchField);
        }

        private void calculateLayout() {
            panelWidth = Math.max(190, Math.min(Math.max(190, width - 12), 1040));
            panelHeight = Math.max(140, Math.min(Math.max(140, height - 12), 760));
            panelX = (width - panelWidth) / 2;
            panelY = (height - panelHeight) / 2;
            compact = width < 620 || height < 360;
            if (compact) {
                sidebarWidth = 0;
                rightWidth = 0;
                contentLeft = panelX + 10;
                contentRight = panelX + panelWidth - 10;
                categoryTop = panelY + 43;
                categoryHeight = 30;
                searchY = panelY + 80;
                listTop = panelY + 126;
                listBottom = panelY + panelHeight - 38;
                rowHeight = 34;
            } else {
                sidebarWidth = Math.min(132, Math.max(104, panelWidth / 7));
                rightWidth = Math.min(160, Math.max(126, panelWidth / 6));
                contentLeft = panelX + sidebarWidth + 14;
                contentRight = panelX + panelWidth - rightWidth - 14;
                categoryTop = panelY + 66;
                categoryHeight = 38;
                searchY = panelY + 35;
                listTop = panelY + 83;
                listBottom = panelY + panelHeight - 44;
                rowHeight = 39;
            }
            visibleRows = Math.max(1, (listBottom - listTop) / rowHeight);
        }

        private static boolean isActionFeature(String id) {
            return "module_search".equals(id) || "keybind_manager".equals(id)
                || "quick_profiles".equals(id) || "hud_scale".equals(id)
                || "hud_editor".equals(id) || "diagnostics".equals(id) || "statistics".equals(id);
        }

        private List<Feature> filteredFeatures() {
            String query = FeatureSearch.normalize(searchField == null ? "" : searchField.getText());
            return FEATURES.values().stream()
                .filter(feature -> query.isEmpty()
                    ? feature.category.equals(selectedCategory)
                    : FeatureSearch.matches(feature.title, feature.description, feature.id, feature.category, query))
                .filter(feature -> FeatureSearch.matchesStatus(feature.enabled, statusFilter))
                .toList();
        }

        private String categoryLabel(String category) {
            return switch (category) {
                case "Навигация" -> "КАРТА";
                case "Интерфейс" -> "HUD";
                case "Производительность" -> "FPS";
                default -> category.toUpperCase(java.util.Locale.ROOT);
            };
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            calculateLayout();
            VyroUiTheme.backdrop(context, width, height, VyroUiTheme.effectsEnabled());
            VyroUiTheme.panel(context, panelX, panelY, panelWidth, panelHeight);

            if (compact) {
                draw(context, "VYRO", panelX + 12, panelY + 10, VyroUiTheme.ORANGE);
                draw(context, "CONTROL CENTER", panelX + 58, panelY + 10, VyroUiTheme.TEXT);
                drawRight(context, "FX " + (VyroUiTheme.effectsEnabled() ? "ON" : "OFF"),
                    panelX + panelWidth - 12, panelY + 10, VyroUiTheme.ORANGE);
                draw(context, cachedFpsValue > 0 ? cachedFpsValue + " FPS" : "FPS —",
                    panelX + 12, panelY + 25, cachedFpsValue >= 50 ? VyroUiTheme.GREEN : VyroUiTheme.MUTED);
                int gap = 3;
                int available = contentRight - contentLeft;
                int buttonWidth = Math.max(1, (available - gap * (CATEGORIES.size() - 1)) / CATEGORIES.size());
                for (int i = 0; i < CATEGORIES.size(); i++) {
                    String category = CATEGORIES.get(i);
                    int x = contentLeft + i * (buttonWidth + gap);
                    boolean selected = category.equals(selectedCategory);
                    boolean hovered = mouseX >= x && mouseX <= x + buttonWidth
                        && mouseY >= categoryTop && mouseY <= categoryTop + categoryHeight;
                    VyroUiTheme.button(context, x, categoryTop, buttonWidth, categoryHeight, selected, hovered);
                    drawCentered(context, categoryLabel(category), x + buttonWidth / 2,
                        categoryTop + 11, selected ? VyroUiTheme.TEXT : VyroUiTheme.MUTED);
                }
            } else {
                int railRight = panelX + sidebarWidth;
                context.fill(panelX + 1, panelY + 2, railRight, panelY + panelHeight - 1, 0xA60B0B16);
                context.fill(railRight, panelY + 4, railRight + 1, panelY + panelHeight - 4, VyroUiTheme.BORDER);
                draw(context, "VYRO", panelX + 13, panelY + 13, VyroUiTheme.ORANGE);
                draw(context, "FPS ENGINE", panelX + 13, panelY + 28, VyroUiTheme.PURPLE);
                draw(context, "CONTROL", panelX + 13, panelY + 45, VyroUiTheme.MUTED);
                drawRight(context, "FX " + (VyroUiTheme.effectsEnabled() ? "ON" : "OFF"),
                    panelX + panelWidth - 12, panelY + 14, VyroUiTheme.ORANGE);
                for (int i = 0; i < CATEGORIES.size(); i++) {
                    String category = CATEGORIES.get(i);
                    int y = categoryTop + i * categoryHeight;
                    boolean selected = category.equals(selectedCategory);
                    boolean hovered = mouseX >= panelX + 7 && mouseX <= railRight - 7
                        && mouseY >= y && mouseY <= y + categoryHeight - 4;
                    VyroUiTheme.button(context, panelX + 7, y, sidebarWidth - 14,
                        categoryHeight - 4, selected, hovered);
                    draw(context, categoryLabel(category), panelX + 16, y + 12,
                        selected ? VyroUiTheme.TEXT : VyroUiTheme.MUTED);
                }
            }

            if (searchField != null) {
                int searchWidth = Math.max(64, contentRight - contentLeft - (compact ? 0 : 88));
                searchField.setPosition(contentLeft, searchY);
                searchField.setWidth(searchWidth);
                VyroUiTheme.card(context, contentLeft - 2, searchY - 3,
                    searchWidth + 4, 26, false);
            }
            int filterX = compact ? contentRight - 1 : contentRight - 78;
            if (!compact) {
                VyroUiTheme.button(context, filterX, searchY - 3, 78, 26,
                    !"ALL".equals(statusFilter), mouseX >= filterX && mouseX <= filterX + 78
                        && mouseY >= searchY - 3 && mouseY <= searchY + 23);
                drawCentered(context, switch (statusFilter) {
                    case "ON" -> "ВКЛ";
                    case "OFF" -> "ВЫКЛ";
                    default -> "ВСЕ";
                }, filterX + 39, searchY + 6, VyroUiTheme.TEXT);
            }

            if (compact) {
                draw(context, "ФУНКЦИИ", contentLeft, searchY + 27, VyroUiTheme.PURPLE);
            } else {
                draw(context, "БИБЛИОТЕКА ФУНКЦИЙ", contentLeft, panelY + 16, VyroUiTheme.TEXT);
                drawRight(context, FEATURES.size() + " МОДУЛЕЙ", contentRight, panelY + 16, VyroUiTheme.MUTED);
            }

            List<Feature> visible = filteredFeatures();
            scrollOffset = Math.min(scrollOffset, Math.max(0, visible.size() - visibleRows));
            context.enableScissor(contentLeft, listTop, contentRight, listBottom);
            for (int i = scrollOffset; i < Math.min(visible.size(), scrollOffset + visibleRows); i++) {
                Feature feature = visible.get(i);
                int row = i - scrollOffset;
                int y = listTop + row * rowHeight;
                boolean hovered = mouseX >= contentLeft && mouseX <= contentRight
                    && mouseY >= y && mouseY < y + rowHeight - 2;
                boolean selected = feature.id.equals(selectedDescriptionId);
                VyroUiTheme.card(context, contentLeft, y, contentRight - contentLeft,
                    rowHeight - 3, selected || hovered);
                int indicator = feature.enabled ? VyroUiTheme.GREEN
                    : feature.implemented ? 0xFF777184 : 0xFF55515F;
                context.fill(contentLeft + 6, y + 8, contentLeft + 9, y + rowHeight - 11, indicator);
                String state = !feature.implemented ? "ПЛАН"
                    : isActionFeature(feature.id) ? "ОТКРЫТЬ" : feature.enabled ? "ВКЛ" : "ВЫКЛ";
                int pillWidth = Math.max(32, textRenderer.getWidth(state) + 14);
                int pillRight = contentRight - 7;
                int pillLeft = pillRight - pillWidth;
                VyroUiTheme.button(context, pillLeft, y + 5, pillWidth, rowHeight - 13,
                    feature.enabled, hovered);
                drawCentered(context, state, pillLeft + pillWidth / 2, y + (rowHeight - 13) / 2 + 2,
                    feature.enabled ? VyroUiTheme.GREEN : VyroUiTheme.MUTED);
                String title = textRenderer.trimToWidth(feature.title,
                    Math.max(20, pillLeft - contentLeft - 22));
                draw(context, title, contentLeft + 16, y + (rowHeight - 8) / 2,
                    feature.implemented ? VyroUiTheme.TEXT : VyroUiTheme.MUTED);
            }
            context.disableScissor();

            if (visible.isEmpty()) {
                drawCentered(context, "Ничего не найдено", (contentLeft + contentRight) / 2,
                    listTop + 10, VyroUiTheme.MUTED);
            }

            if (!compact) {
                int rightLeft = contentRight + 14;
                int rightWidth = panelX + panelWidth - rightLeft - 12;
                draw(context, "СИСТЕМА", rightLeft, panelY + 16, VyroUiTheme.PURPLE);
                long usedMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024L * 1024L);
                int cardY = panelY + 36;
                VyroUiTheme.card(context, rightLeft, cardY, rightWidth, 54, false);
                draw(context, "FPS", rightLeft + 9, cardY + 8, VyroUiTheme.MUTED);
                draw(context, cachedFpsValue > 0 ? cachedFpsValue + "" : "—",
                    rightLeft + 9, cardY + 25, cachedFpsValue >= 50
                        ? VyroUiTheme.GREEN : VyroUiTheme.ORANGE);
                VyroUiTheme.card(context, rightLeft, cardY + 61, rightWidth, 54, false);
                draw(context, "ПАМЯТЬ JVM", rightLeft + 9, cardY + 69, VyroUiTheme.MUTED);
                draw(context, usedMb + " MB", rightLeft + 9, cardY + 86, VyroUiTheme.TEXT);
                VyroUiTheme.card(context, rightLeft, cardY + 122, rightWidth, 54, false);
                long activeModules = FEATURES.values().stream().filter(feature -> feature.enabled).count();
                draw(context, "АКТИВНО", rightLeft + 9, cardY + 130, VyroUiTheme.MUTED);
                draw(context, activeModules + " / " + FEATURES.size(), rightLeft + 9,
                    cardY + 147, VyroUiTheme.GREEN);
                VyroUiTheme.card(context, rightLeft, cardY + 183, rightWidth, 54, false);
                draw(context, "ПРОФИЛЬ", rightLeft + 9, cardY + 191, VyroUiTheme.MUTED);
                draw(context, activeProfile, rightLeft + 9, cardY + 208, VyroUiTheme.TEXT);
            } else {
                long activeModules = FEATURES.values().stream().filter(feature -> feature.enabled).count();
                drawRight(context, activeModules + " АКТИВНО", contentRight, panelY + panelHeight - 25,
                    VyroUiTheme.GREEN);
            }

            if (!compact) {
                context.fill(contentLeft, panelY + panelHeight - 35, contentRight, panelY + panelHeight - 34,
                    VyroUiTheme.BORDER);
            }
            Feature selected = selectedDescriptionId == null ? null : FEATURES.get(selectedDescriptionId);
            if (selected != null) {
                String detail = selected.title + " — " + selected.description;
                draw(context, textRenderer.trimToWidth(detail,
                    Math.max(24, contentRight - contentLeft)), contentLeft,
                    panelY + panelHeight - (compact ? 24 : 27), VyroUiTheme.TEXT);
            } else if (!compact) {
                draw(context, "ТАП — выбрать / переключить   ·   ПКМ — описание   ·   F — поиск   ·   ESC — назад",
                    contentLeft, panelY + panelHeight - 27, VyroUiTheme.MUTED);
            }
            super.render(context, mouseX, mouseY, delta);
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            double mouseX = click.x(), mouseY = click.y();
            int button = click.button();
            if (mouseX >= panelX + panelWidth - 55 && mouseX <= panelX + panelWidth - 8
                && mouseY >= panelY + 5 && mouseY <= panelY + 24) {
                VyroUiTheme.setEffectsEnabled(!VyroUiTheme.effectsEnabled());
                saveConfig();
                return true;
            }
            if (compact) {
                int gap = 3;
                int available = contentRight - contentLeft;
                int buttonWidth = Math.max(1, (available - gap * (CATEGORIES.size() - 1)) / CATEGORIES.size());
                if (mouseY >= categoryTop && mouseY <= categoryTop + categoryHeight) {
                    for (int i = 0; i < CATEGORIES.size(); i++) {
                        int x = contentLeft + i * (buttonWidth + gap);
                        if (mouseX >= x && mouseX <= x + buttonWidth) {
                            selectCategory(CATEGORIES.get(i));
                            return true;
                        }
                    }
                }
            } else if (mouseX >= panelX + 7 && mouseX <= panelX + sidebarWidth - 7) {
                for (int i = 0; i < CATEGORIES.size(); i++) {
                    int y = categoryTop + i * categoryHeight;
                    if (mouseY >= y && mouseY <= y + categoryHeight - 4) {
                        selectCategory(CATEGORIES.get(i));
                        return true;
                    }
                }
            }

            if (!compact && mouseX >= contentRight - 78 && mouseX <= contentRight
                && mouseY >= searchY - 3 && mouseY <= searchY + 23) {
                statusFilter = FeatureSearch.nextStatusFilter(statusFilter);
                scrollOffset = 0;
                return true;
            }

            List<Feature> visible = filteredFeatures();
            if (mouseX >= contentLeft && mouseX <= contentRight
                && mouseY >= listTop && mouseY < listBottom) {
                int index = scrollOffset + (int) ((mouseY - listTop) / rowHeight);
                if (index >= 0 && index < visible.size()) {
                    Feature feature = visible.get(index);
                    selectedDescriptionId = feature.id;
                    if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) return true;
                    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && "module_search".equals(feature.id)) {
                        if (searchField != null) searchField.setFocused(true);
                        return true;
                    }
                    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && "keybind_manager".equals(feature.id)) {
                        MinecraftClient.getInstance().setScreen(new KeybindScreen()); return true;
                    }
                    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && "quick_profiles".equals(feature.id)) {
                        MinecraftClient.getInstance().setScreen(new ProfileScreen()); return true;
                    }
                    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && "hud_scale".equals(feature.id)) {
                        MinecraftClient.getInstance().setScreen(new HudScaleScreen()); return true;
                    }
                    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && "hud_editor".equals(feature.id)) {
                        MinecraftClient.getInstance().setScreen(new HudEditorScreen()); return true;
                    }
                    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && "diagnostics".equals(feature.id)) {
                        MinecraftClient.getInstance().setScreen(new DiagnosticsScreen()); return true;
                    }
                    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && "statistics".equals(feature.id)) {
                        MinecraftClient.getInstance().setScreen(new StatisticsScreen(this)); return true;
                    }
                    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && feature.implemented)
                        setEnabled(feature, !feature.enabled);
                    return true;
                }
            }
            return super.mouseClicked(click, doubled);
        }

        private void selectCategory(String category) {
            selectedCategory = category;
            if (searchField != null) searchField.setText("");
            selectedDescriptionId = null;
            scrollOffset = 0;
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
            if (mouseX >= contentLeft && mouseX <= contentRight
                && mouseY >= listTop && mouseY < listBottom) {
                int maxOffset = Math.max(0, filteredFeatures().size() - visibleRows);
                int step = verticalAmount > 0 ? -1 : verticalAmount < 0 ? 1 : 0;
                scrollOffset = Math.max(0, Math.min(maxOffset, scrollOffset + step));
                selectedDescriptionId = null;
                return true;
            }
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            int key = input.key();
            if (searchField != null && searchField.isFocused()) {
                if (key == GLFW.GLFW_KEY_ESCAPE) {
                    if (FeatureSearch.shouldClearOnEscape(searchField.getText())) searchField.setText("");
                    else searchField.setFocused(false);
                    return true;
                }
                return super.keyPressed(input);
            }
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                MinecraftClient.getInstance().setScreen(null);
                return true;
            }
            if (key == GLFW.GLFW_KEY_F && searchField != null) {
                searchField.setFocused(true);
                return true;
            }
            if (key == GLFW.GLFW_KEY_T) {
                statusFilter = FeatureSearch.nextStatusFilter(statusFilter);
                selectedDescriptionId = null;
                scrollOffset = 0;
                return true;
            }
            if ("trigger_bot".equals(selectedDescriptionId)
                && (key == GLFW.GLFW_KEY_MINUS || key == GLFW.GLFW_KEY_KP_SUBTRACT
                    || key == GLFW.GLFW_KEY_EQUAL || key == GLFW.GLFW_KEY_KP_ADD)) {
                int delta = (key == GLFW.GLFW_KEY_MINUS || key == GLFW.GLFW_KEY_KP_SUBTRACT) ? -10 : 10;
                TriggerBot.setDelayMs(TriggerBot.getDelayMs() + delta);
                return true;
            }
            if ("auto_fish".equals(selectedDescriptionId)
                && (key == GLFW.GLFW_KEY_A || key == GLFW.GLFW_KEY_T)) {
                if (key == GLFW.GLFW_KEY_A) AutoFish.setAutoSwitch(!AutoFish.isAutoSwitch());
                else AutoFish.setAutoToggle(!AutoFish.isAutoToggle());
                return true;
            }
            if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
                int currentCategory = CATEGORIES.indexOf(selectedCategory);
                int direction = key == GLFW.GLFW_KEY_RIGHT ? 1 : -1;
                int nextCategory = FeatureSearch.nextIndex(currentCategory, direction, CATEGORIES.size());
                selectCategory(CATEGORIES.get(nextCategory));
                return true;
            }

            List<Feature> visible = filteredFeatures();
            if (visible.isEmpty()) return true;
            int current = -1;
            for (int i = 0; i < visible.size(); i++) {
                if (visible.get(i).id.equals(selectedDescriptionId)) { current = i; break; }
            }
            int next = current;
            if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
                next = FeatureSearch.nextIndex(current, key == GLFW.GLFW_KEY_DOWN ? 1 : -1, visible.size());
            } else if (key == GLFW.GLFW_KEY_HOME) next = 0;
            else if (key == GLFW.GLFW_KEY_END) next = visible.size() - 1;
            else if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN) {
                next = FeatureSearch.pageIndex(current, key == GLFW.GLFW_KEY_PAGE_DOWN ? 1 : -1,
                    visibleRows, visible.size());
            } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                if (selectedDescriptionId != null) {
                    Feature selected = FEATURES.get(selectedDescriptionId);
                    if (selected != null && selected.implemented && !isActionFeature(selected.id))
                        setEnabled(selected, !selected.enabled);
                }
                return true;
            } else return super.keyPressed(input);

            selectedDescriptionId = visible.get(next).id;
            if (next < scrollOffset) scrollOffset = next;
            else if (next >= scrollOffset + visibleRows) scrollOffset = next - visibleRows + 1;
            return true;
        }

        @Override
        public boolean shouldPause() { return false; }

        private void draw(DrawContext context, String value, int x, int y, int color) {
            context.drawTextWithShadow(textRenderer, Text.literal(value), x, y, color);
        }
        private void drawRight(DrawContext context, String value, int right, int y, int color) {
            draw(context, value, right - textRenderer.getWidth(value), y, color);
        }
        private void drawCentered(DrawContext context, String value, int center, int y, int color) {
            draw(context, value, center - textRenderer.getWidth(value) / 2, y, color);
        }
    }

}