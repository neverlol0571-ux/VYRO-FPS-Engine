package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class VnaeSettingsAdvisorTest {
    @Test void recommendsOneConservativeChangeAtATime() {
        assertEquals(VnaeSettingsAdvisor.Action.NO_CHANGE, VnaeSettingsAdvisor.recommend(20.0, 60.0));
        assertEquals(VnaeSettingsAdvisor.Action.REDUCE_CLOUD_QUALITY, VnaeSettingsAdvisor.recommend(25.0, 60.0));
        assertEquals(VnaeSettingsAdvisor.Action.REDUCE_PARTICLE_DENSITY, VnaeSettingsAdvisor.recommend(34.0, 60.0));
        assertEquals(VnaeSettingsAdvisor.Action.REDUCE_RENDER_DISTANCE_ONE_STEP, VnaeSettingsAdvisor.recommend(51.0, 60.0));
    }

    @Test void memoryPressureCanTriggerChange() {
        assertEquals(VnaeSettingsAdvisor.Action.REDUCE_PARTICLE_DENSITY, VnaeSettingsAdvisor.recommend(20.0, 80.0));
        assertEquals(VnaeSettingsAdvisor.Action.REDUCE_RENDER_DISTANCE_ONE_STEP, VnaeSettingsAdvisor.recommend(20.0, 85.0));
    }

    @Test void invalidSamplesNeverTriggerChanges() {
        assertEquals(VnaeSettingsAdvisor.Action.NO_CHANGE, VnaeSettingsAdvisor.recommend(Double.NaN, 95.0));
        assertEquals(VnaeSettingsAdvisor.Action.NO_CHANGE, VnaeSettingsAdvisor.recommend(-1.0, 95.0));
    }
}
