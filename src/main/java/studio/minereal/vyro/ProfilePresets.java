package studio.minereal.vyro;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Immutable, deterministic module presets used by Quick Profiles. */
final class ProfilePresets {
    private static final Set<String> CUSTOM = Set.of();
    private static final Map<String, Set<String>> PRESETS = Map.of(
        "PVP", Set.of("armor_hud", "weapon_hud", "offhand_hud", "potion_tracker",
            "cps_counter", "reach_display", "target_info", "hit_indicator", "totem_counter",
            "combat_timer", "attack_cooldown", "auto_sprint", "fps_counter", "readiness_panel"),
        "PVE", Set.of("armor_hud", "potion_tracker", "block_inspector", "smart_farm",
            "mining_helper", "durability_warning", "death_coordinates", "waypoints",
            "fps_counter", "readiness_panel", "minimap", "memory_monitor", "freeze_monitor",
            "entity_load_monitor", "chunk_optimizer", "smart_fps", "food_status", "oxygen_status", "mount_status"),
        "SURVIVAL", Set.of("armor_hud", "weapon_hud", "offhand_hud", "potion_tracker",
            "totem_counter", "durability_warning", "death_coordinates", "waypoints",
            "block_inspector", "smart_farm", "mining_helper", "fps_counter", "readiness_panel",
            "minimap", "chunk_optimizer", "smart_fps", "entity_load_monitor", "food_status",
            "oxygen_status", "mount_status")
    );

    private ProfilePresets() {}

    static String normalize(String profile) {
        if (profile == null) return "CUSTOM";
        String normalized = profile.trim().toUpperCase(Locale.ROOT);
        return PRESETS.containsKey(normalized) || "CUSTOM".equals(normalized) ? normalized : "CUSTOM";
    }

    static Set<String> enabledModules(String profile) {
        return PRESETS.getOrDefault(normalize(profile), CUSTOM);
    }
}
