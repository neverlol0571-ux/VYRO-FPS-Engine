package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.jupiter.api.Assertions.*;

class VnaeAiRuntimeTest {
    @Test void enforcesModelMemoryCeilingAndClosesRejectedModel() {
        VnaeAiRuntime runtime = new VnaeAiRuntime(new VnaeAiMemoryBudget(100));
        AtomicBoolean closed = new AtomicBoolean();
        try {
            assertFalse(runtime.installModel(new FakeModel(101, closed)));
            assertTrue(closed.get());
            assertFalse(runtime.isModelLoaded());
            assertEquals(0, runtime.reservedModelBytes());
        } finally { runtime.close(); }
    }

    @Test void runsInferenceOffCallerThreadAndReturnsOnlyProposal() throws Exception {
        VnaeAiRuntime runtime = new VnaeAiRuntime(new VnaeAiMemoryBudget(100));
        String callerThread = Thread.currentThread().getName();
        AtomicBoolean ranOffCaller = new AtomicBoolean();
        VnaeAiModel model = new VnaeAiModel() {
            @Override public String modelId() { return "test-model"; }
            @Override public long residentBytes() { return 50; }
            @Override public VnaeAiProposal infer(VnaeAiObservation observation) {
                ranOffCaller.set(!Thread.currentThread().getName().equals(callerThread));
                return new VnaeAiProposal(VnaeAiProposal.Action.LOWER_CLOUD_QUALITY_ONE_STEP,
                    0.9, VnaeAiProposal.Reason.FRAME_TIME_PRESSURE);
            }
            @Override public void close() {}
        };
        try {
            assertTrue(runtime.installModel(model));
            var observation = new VnaeAiObservation(36.0, 60.0, 90, VnaePolicy.Tier.CONSERVATIVE);
            assertTrue(runtime.requestInference(observation, 1_000_000_000L));
            VnaeAiProposal proposal = null;
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
            while (proposal == null && System.nanoTime() < deadline) {
                proposal = runtime.pollProposal();
                Thread.sleep(5);
            }
            assertNotNull(proposal);
            assertTrue(ranOffCaller.get());
            assertTrue(proposal.isActionable());
            assertFalse(runtime.requestInference(observation, 2_000_000_000L));
        } finally { runtime.close(); }
    }

    private record FakeModel(long residentBytes, AtomicBoolean closed) implements VnaeAiModel {
        @Override public String modelId() { return "oversized-test-model"; }
        @Override public VnaeAiProposal infer(VnaeAiObservation observation) { return null; }
        @Override public void close() { closed.set(true); }
    }
}
