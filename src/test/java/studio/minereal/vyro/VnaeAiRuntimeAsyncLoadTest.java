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

    @Test
    void nativeLinkageFailureReleasesCandidateReservationAndPreservesPreviousModel() throws Exception {
        VnaeAiMemoryBudget budget = new VnaeAiMemoryBudget(100);
        VnaeAiRuntime runtime = new VnaeAiRuntime(budget);
        AtomicBoolean previousClosed = new AtomicBoolean();
        try {
            assertTrue(runtime.installModel(new TestModel(20, previousClosed)));
            VnaeAiModelProvider brokenNativeProvider = new VnaeAiModelProvider() {
                @Override public String providerId() { return "missing-native-runtime"; }
                @Override public boolean isSupported() { return true; }
                @Override public long estimatedResidentBytes() { return 40; }
                @Override public VnaeAiModel load() {
                    throw new UnsatisfiedLinkError("synthetic missing native library");
                }
            };
            assertFalse(runtime.loadModelAsync(brokenNativeProvider).get(2, TimeUnit.SECONDS));
            assertTrue(runtime.isModelLoaded(), "native load failure must preserve the previous model");
            assertFalse(previousClosed.get());
            assertEquals(20, budget.reservedBytes(), "failed candidate reservation must be released");
        } finally {
            runtime.close();
        }
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (budget.reservedBytes() != 0L && System.nanoTime() < deadline) Thread.sleep(5);
        assertEquals(0, budget.reservedBytes());
    }

    @Test
    void closingImmediatelyAfterSchedulingLoadAlwaysReleasesReservation() throws Exception {
        for (int i = 0; i < 100; i++) {
            VnaeAiMemoryBudget budget = new VnaeAiMemoryBudget(100);
            VnaeAiRuntime runtime = new VnaeAiRuntime(budget);
            AtomicBoolean previousClosed = new AtomicBoolean();
            AtomicBoolean candidateClosed = new AtomicBoolean();
            assertTrue(runtime.installModel(new TestModel(20, previousClosed)));
            var load = runtime.loadModelAsync(new VnaeAiModelProvider() {
                @Override public String providerId() { return "close-race-provider"; }
                @Override public boolean isSupported() { return true; }
                @Override public long estimatedResidentBytes() { return 40; }
                @Override public VnaeAiModel load() {
                    return new TestModel(30, candidateClosed);
                }
            });
            runtime.close();
            try { load.get(2, TimeUnit.SECONDS); } catch (java.util.concurrent.CancellationException ignored) {}
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
            while ((budget.reservedBytes() != 0L || !previousClosed.get())
                && System.nanoTime() < deadline) Thread.sleep(1);
            assertEquals(0, budget.reservedBytes(), "reservation leaked on close race " + i);
            assertTrue(previousClosed.get(), "previous model leaked on close race " + i);
            assertFalse(runtime.isModelLoaded());
            if (candidateClosed.get()) assertFalse(runtime.isModelLoaded());
        }
    }

    private record TestModel(long residentBytes, AtomicBoolean closed) implements VnaeAiModel {
        @Override public String modelId() { return "async-load-test"; }
        @Override public VnaeAiProposal infer(VnaeAiObservation observation) { return null; }
        @Override public void close() { closed.set(true); }
    }
}
