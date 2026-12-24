package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ProfilePresetsTest {
    @Test void normalizesKnownProfilesAndFallsBackSafely() {
        assertEquals("PVP", ProfilePresets.normalize("pvp"));
        assertEquals("PVE", ProfilePresets.normalize(" Pve "));
        assertEquals("SURVIVAL", ProfilePresets.normalize("survival"));
        assertEquals("CUSTOM", ProfilePresets.normalize(null));
        assertEquals("CUSTOM", ProfilePresets.normalize("unknown"));
    }

    @Test void presetsContainExpectedDistinctFeatureSets() {
        var pvp = ProfilePresets.enabledModules("PVP");
        var pve = ProfilePresets.enabledModules("PVE");
        var survival = ProfilePresets.enabledModules("SURVIVAL");

        assertTrue(pvp.containsAll(Set.of("cps_counter", "reach_display", "target_info", "attack_cooldown")));
        assertFalse(pvp.contains("minimap"));
        assertTrue(pve.containsAll(Set.of("block_inspector", "smart_farm", "mining_helper", "chunk_optimizer")));
        assertFalse(pve.contains("cps_counter"));
        assertTrue(survival.containsAll(Set.of("waypoints", "food_status", "oxygen_status", "mount_status")));
        assertFalse(survival.contains("hit_indicator"));
        assertNotEquals(pvp, pve);
        assertNotEquals(pve, survival);
    }

    @Test void customAndUnknownProfilesDoNotEnablePresetModules() {
        assertTrue(ProfilePresets.enabledModules("CUSTOM").isEmpty());
        assertTrue(ProfilePresets.enabledModules("not-a-profile").isEmpty());
    }

    @Test void presetSetsAreImmutable() {
        assertThrows(UnsupportedOperationException.class,
            () -> ProfilePresets.enabledModules("PVP").add("unexpected_module"));
    }
}
