package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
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

    @Test void closingDuringInferenceReleasesModelAfterWorkerFinishes() throws Exception {
        VnaeAiRuntime runtime = new VnaeAiRuntime(new VnaeAiMemoryBudget(100));
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean modelClosed = new AtomicBoolean();
        VnaeAiModel model = new VnaeAiModel() {
            @Override public String modelId() { return "blocking-test-model"; }
            @Override public long residentBytes() { return 50; }
            @Override public VnaeAiProposal infer(VnaeAiObservation observation) throws Exception {
                entered.countDown();
                release.await(2, TimeUnit.SECONDS);
                return new VnaeAiProposal(VnaeAiProposal.Action.NO_CHANGE, 1.0,
                    VnaeAiProposal.Reason.INSUFFICIENT_EVIDENCE);
            }
            @Override public void close() { modelClosed.set(true); }
        };
        assertTrue(runtime.installModel(model));
        assertTrue(runtime.requestInference(
            new VnaeAiObservation(20.0, 40.0, 60, VnaePolicy.Tier.CONSERVATIVE),
            1_000_000_000L));
        assertTrue(entered.await(1, TimeUnit.SECONDS));
        assertFalse(runtime.installModel(new FakeModel(25, new AtomicBoolean())),
            "model replacement must not race with an active inference");
        assertTrue(runtime.isModelLoaded(), "active model must remain installed while inference uses it");
        runtime.close();
        assertFalse(modelClosed.get(), "model must not be destroyed while inference is using it");
        release.countDown();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (!modelClosed.get() && System.nanoTime() < deadline) Thread.sleep(5);
        assertTrue(modelClosed.get(), "model must be released after inference exits");
        assertEquals(0, runtime.reservedModelBytes());
    }

    @Test void closingImmediatelyAfterSchedulingInferenceReleasesModelAndReservation() throws Exception {
        for (int i = 0; i < 100; i++) {
            final int iteration = i;
            VnaeAiMemoryBudget budget = new VnaeAiMemoryBudget(100);
            VnaeAiRuntime runtime = new VnaeAiRuntime(budget);
            AtomicBoolean modelClosed = new AtomicBoolean();
            VnaeAiModel model = new VnaeAiModel() {
                @Override public String modelId() { return "inference-close-race-" + iteration; }
                @Override public long residentBytes() { return 25; }
                @Override public VnaeAiProposal infer(VnaeAiObservation observation) throws Exception {
                    try {
                        Thread.sleep(10);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                    }
                    return null;
                }
                @Override public void close() { modelClosed.set(true); }
            };
            assertTrue(runtime.installModel(model));
            assertTrue(runtime.requestInference(
                new VnaeAiObservation(20.0, 40.0, 60, VnaePolicy.Tier.CONSERVATIVE),
                1_000_000_000L));
            runtime.close();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
            while ((!modelClosed.get() || budget.reservedBytes() != 0L
                || runtime.isInferenceInFlight()) && System.nanoTime() < deadline) Thread.sleep(1);
            assertTrue(modelClosed.get(), "model leaked after inference close race " + i);
            assertEquals(0, budget.reservedBytes(), "reservation leaked after inference close race " + i);
            assertFalse(runtime.isInferenceInFlight(), "in-flight flag stuck after close race " + i);
        }
    }

    @Test void unloadsModelAfterThreeInferenceFailuresAndReleasesBudget() throws Exception {
        VnaeAiMemoryBudget budget = new VnaeAiMemoryBudget(100);
        VnaeAiRuntime runtime = new VnaeAiRuntime(budget);
        AtomicBoolean modelClosed = new AtomicBoolean();
        AtomicInteger failures = new AtomicInteger();
        VnaeAiModel failing = new VnaeAiModel() {
            @Override public String modelId() { return "failing-test-model"; }
            @Override public long residentBytes() { return 40; }
            @Override public VnaeAiProposal infer(VnaeAiObservation observation) {
                failures.incrementAndGet();
                throw new IllegalStateException("synthetic inference failure");
            }
            @Override public void close() { modelClosed.set(true); }
        };
        try {
            assertTrue(runtime.installModel(failing));
            var observation = new VnaeAiObservation(40.0, 70.0, 90, VnaePolicy.Tier.CONSERVATIVE);
            for (int i = 0; i < 3; i++) {
                long now = 1_000_000_000L + i * VnaeAiRuntime.MIN_INFERENCE_INTERVAL_NANOS;
                assertTrue(runtime.requestInference(observation, now));
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(1);
                while (failures.get() < i + 1 && System.nanoTime() < deadline) Thread.sleep(2);
                assertEquals(i + 1, failures.get(), "each scheduled inference must actually execute");
                while (runtime.isInferenceInFlight() && System.nanoTime() < deadline) Thread.sleep(2);
                assertFalse(runtime.isInferenceInFlight(), "worker must finish before the next request");
            }
            assertFalse(runtime.isModelLoaded(), "three consecutive failures must unload the model");
            assertTrue(modelClosed.get());
            assertEquals(0, runtime.reservedModelBytes());
        } finally { runtime.close(); }
    }

    @Test void idleCloseDisposesModelOffCallerThreadAndReleasesBudget() throws Exception {
        VnaeAiMemoryBudget budget = new VnaeAiMemoryBudget(100);
        VnaeAiRuntime runtime = new VnaeAiRuntime(budget);
        AtomicReference<String> closeThread = new AtomicReference<>();
        CountDownLatch closed = new CountDownLatch(1);
        String callerThread = Thread.currentThread().getName();
        VnaeAiModel model = new VnaeAiModel() {
            @Override public String modelId() { return "idle-close-model"; }
            @Override public long residentBytes() { return 25; }
            @Override public VnaeAiProposal infer(VnaeAiObservation observation) { return null; }
            @Override public void close() {
                closeThread.set(Thread.currentThread().getName());
                closed.countDown();
            }
        };
        assertTrue(runtime.installModel(model));
        runtime.close();
        assertTrue(closed.await(2, TimeUnit.SECONDS));
        assertNotNull(closeThread.get());
        assertNotEquals(callerThread, closeThread.get(),
            "native model disposal must not run on the caller/client thread");
        assertTrue(closeThread.get().contains("VNAE-local-inference"));
        // The model's close() latch is signalled just before close() returns;
        // the worker releases its memory reservation immediately afterwards.
        // Wait for that accounting step instead of racing it with the latch.
        long releaseDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (budget.reservedBytes() != 0 && System.nanoTime() < releaseDeadline) {
            Thread.sleep(2);
        }
        assertEquals(0, budget.reservedBytes());
    }

    @Test void rejectsRequestsAndModelInstallationAfterClose() {
        VnaeAiRuntime runtime = new VnaeAiRuntime(new VnaeAiMemoryBudget(100));
        runtime.close();
        AtomicBoolean candidateClosed = new AtomicBoolean();
        assertFalse(runtime.installModel(new FakeModel(20, candidateClosed)));
        assertTrue(candidateClosed.get());
        assertFalse(runtime.requestInference(
            new VnaeAiObservation(20.0, 40.0, 60, VnaePolicy.Tier.CONSERVATIVE), 1_000_000_000L));
        assertEquals(0, runtime.reservedModelBytes());
    }

    @Test void rejectedReplacementKeepsPreviouslyInstalledModel() {
        VnaeAiMemoryBudget budget = new VnaeAiMemoryBudget(100);
        VnaeAiRuntime runtime = new VnaeAiRuntime(budget);
        AtomicBoolean previousClosed = new AtomicBoolean();
        AtomicBoolean rejectedClosed = new AtomicBoolean();
        try {
            assertTrue(runtime.installModel(new FakeModel(70, previousClosed)));
            assertFalse(runtime.installModel(new FakeModel(40, rejectedClosed)));
            assertTrue(runtime.isModelLoaded(), "failed replacement must preserve the active model");
            assertFalse(previousClosed.get(), "active model must not be closed on reservation failure");
            assertTrue(rejectedClosed.get(), "rejected candidate must be closed");
            assertEquals(70, runtime.reservedModelBytes());
        } finally { runtime.close(); }
    }

    @Test void providerLoadFailureKeepsPreviouslyInstalledModel() throws Exception {
        VnaeAiMemoryBudget budget = new VnaeAiMemoryBudget(100);
        VnaeAiRuntime runtime = new VnaeAiRuntime(budget);
        AtomicBoolean previousClosed = new AtomicBoolean();
        try {
            assertTrue(runtime.installModel(new FakeModel(60, previousClosed)));
            VnaeAiModelProvider failingProvider = new VnaeAiModelProvider() {
                @Override public String providerId() { return "failing-provider"; }
                @Override public boolean isSupported() { return true; }
                @Override public long estimatedResidentBytes() { return 40; }
                @Override public VnaeAiModel load() { throw new IllegalStateException("synthetic load failure"); }
            };
            assertFalse(runtime.loadModelAsync(failingProvider).get(2, TimeUnit.SECONDS));
            assertTrue(runtime.isModelLoaded(), "provider failure must preserve the active model");
            assertFalse(previousClosed.get());
            assertEquals(60, runtime.reservedModelBytes());
        } finally { runtime.close(); }
    }


    @Test void closingDuringAsyncProviderLoadInterruptsWorkerAndReleasesReservation() throws Exception {
        VnaeAiMemoryBudget budget = new VnaeAiMemoryBudget(100);
        VnaeAiRuntime runtime = new VnaeAiRuntime(budget);
        CountDownLatch entered = new CountDownLatch(1);
        AtomicBoolean interrupted = new AtomicBoolean();
        AtomicBoolean previousClosed = new AtomicBoolean();
        assertTrue(runtime.installModel(new FakeModel(20, previousClosed)));
        VnaeAiModelProvider blockingProvider = new VnaeAiModelProvider() {
            @Override public String providerId() { return "interruptible-test-provider"; }
            @Override public boolean isSupported() { return true; }
            @Override public long estimatedResidentBytes() { return 40; }
            @Override public VnaeAiModel load() throws Exception {
                entered.countDown();
                try {
                    new CountDownLatch(1).await();
                    throw new AssertionError("unreachable");
                } catch (InterruptedException expected) {
                    interrupted.set(true);
                    throw expected;
                }
            }
        };
        var load = runtime.loadModelAsync(blockingProvider);
        assertTrue(entered.await(1, TimeUnit.SECONDS));
        assertEquals(60, budget.reservedBytes(), "old model and replacement reservation must both be accounted");
        runtime.close();
        assertFalse(load.get(2, TimeUnit.SECONDS));
        assertTrue(interrupted.get(), "close must interrupt cooperative provider loading");
        assertTrue(previousClosed.get(), "closed runtime must release its previous model");
        assertEquals(0, budget.reservedBytes(), "all model reservations must be released");
    }

    private record FakeModel(long residentBytes, AtomicBoolean closed) implements VnaeAiModel {
        @Override public String modelId() { return "oversized-test-model"; }
        @Override public VnaeAiProposal infer(VnaeAiObservation observation) { return null; }
        @Override public void close() { closed.set(true); }
    }
}
