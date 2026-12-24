package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VnaeAiOnnxContractTest {
    @Test void encodesVersionOneFeatureOrderAndNormalization() {
        float[] features = VnaeAiOnnxContract.encode(new VnaeAiObservation(
            125.0, 50.0, 60, VnaePolicy.Tier.CONSERVATIVE));
        assertNotNull(features);
        assertEquals(4, features.length);
        assertArrayEquals(new float[] {0.5f, 0.5f, 0.5f, 2.0f / 3.0f}, features, 0.00001f);
    }

    @Test void refusesIncompleteTelemetryInsteadOfTreatingUnknownHeapAsHealthy() {
        assertNull(VnaeAiOnnxContract.encode(new VnaeAiObservation(
            20.0, -1.0, 60, VnaePolicy.Tier.PERFORMANCE)));
        assertNull(VnaeAiOnnxContract.encode(new VnaeAiObservation(
            20.0, 40.0, 0, VnaePolicy.Tier.PERFORMANCE)));
        assertNull(VnaeAiOnnxContract.encode(null));
    }

    @Test void decodesOnlyKnownActionsAndDerivesReasonFromObservedPressure() {
        VnaeAiObservation mixed = new VnaeAiObservation(
            40.0, 85.0, 90, VnaePolicy.Tier.CRITICAL);
        VnaeAiProposal proposal = VnaeAiOnnxContract.decode(new float[] {2.0f, 0.9f}, mixed);
        assertEquals(VnaeAiProposal.Action.LOWER_PARTICLE_DENSITY_ONE_STEP, proposal.action());
        assertEquals(VnaeAiProposal.Reason.MIXED_PRESSURE, proposal.reason());
        assertTrue(proposal.isActionable());

        VnaeAiProposal noChange = VnaeAiOnnxContract.decode(
            new float[] {0.0f, 1.0f}, mixed);
        assertEquals(VnaeAiProposal.Reason.INSUFFICIENT_EVIDENCE, noChange.reason());
        assertFalse(noChange.isActionable());
    }

    @Test void rejectsMalformedOrOutOfRangeModelOutput() {
        VnaeAiObservation observation = new VnaeAiObservation(
            20.0, 40.0, 60, VnaePolicy.Tier.PERFORMANCE);
        assertThrows(IllegalArgumentException.class,
            () -> VnaeAiOnnxContract.decode(null, observation));
        assertThrows(IllegalArgumentException.class,
            () -> VnaeAiOnnxContract.decode(new float[] {1.0f}, observation));
        assertThrows(IllegalArgumentException.class,
            () -> VnaeAiOnnxContract.decode(new float[] {1.5f, 0.9f}, observation));
        assertThrows(IllegalArgumentException.class,
            () -> VnaeAiOnnxContract.decode(new float[] {4.0f, 0.9f}, observation));
        assertThrows(IllegalArgumentException.class,
            () -> VnaeAiOnnxContract.decode(new float[] {1.0f, Float.NaN}, observation));
        assertThrows(IllegalArgumentException.class,
            () -> VnaeAiOnnxContract.decode(new float[] {1.0f, 1.1f}, observation));
    }
}
