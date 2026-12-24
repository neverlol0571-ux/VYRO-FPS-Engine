package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class VnaeAiRuntimeAsyncLoadTest {
    @Test
    void loadsProviderOffCallerThreadAndKeepsPreviousModelUntilSwap() throws Exception {
        VnaeAiMemoryBudget budget = new VnaeAiMemoryBudget(100);
        VnaeAiRuntime runtime = new VnaeAiRuntime(budget);
        AtomicBoolean previousClosed = new AtomicBoolean();
        AtomicBoolean replacementClosed = new AtomicBoolean();
        AtomicReference<String> loadThread = new AtomicReference<>();
        try {
            assertTrue(runtime.installModel(new TestModel(20, previousClosed)));
            String callerThread = Thread.currentThread().getName();
            VnaeAiModelProvider provider = new VnaeAiModelProvider() {
                @Override public String providerId() { return "async-test-provider"; }
                @Override public boolean isSupported() { return true; }
                @Override public long estimatedResidentBytes() { return 40; }
                @Override public VnaeAiModel load() {
                    loadThread.set(Thread.currentThread().getName());
                    return new TestModel(30, replacementClosed);
                }
            };
            var load = runtime.loadModelAsync(provider);
            assertTrue(runtime.isModelLoaded());
            assertFalse(previousClosed.get());
            assertFalse(runtime.requestInference(
                new VnaeAiObservation(20.0, 40.0, 60, VnaePolicy.Tier.CONSERVATIVE),
                1_000_000_000L));
            assertTrue(load.get(2, TimeUnit.SECONDS));
            assertNotNull(loadThread.get());
            assertNotEquals(callerThread, loadThread.get());
            assertTrue(loadThread.get().contains("VNAE-local-inference"));
            assertTrue(previousClosed.get());
            assertTrue(runtime.isModelLoaded());
            assertEquals(30, runtime.reservedModelBytes());
        } finally {
            runtime.close();
        }
        long cleanupDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while ((!replacementClosed.get() || budget.reservedBytes() != 0L)
            && System.nanoTime() < cleanupDeadline) Thread.sleep(5);
        assertTrue(replacementClosed.get());
        assertEquals(0, budget.reservedBytes());
    }

    private record TestModel(long residentBytes, AtomicBoolean closed) implements VnaeAiModel {
        @Override public String modelId() { return "async-load-test"; }
        @Override public VnaeAiProposal infer(VnaeAiObservation observation) { return null; }
        @Override public void close() { closed.set(true); }
    }
}
