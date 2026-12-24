package studio.minereal.vyro;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Tracks lifecycle events for chunks already delivered to the client.
 *
 * This is deliberately metadata-only: it never retains WorldChunk references,
 * requests chunks, touches block states, builds meshes, or interacts with GPU data.
 * It provides a bounded priority index for a later renderer-safe preparation stage.
 */
public final class ChunkPreparationCoordinator {
    private static final int MAX_TRACKED_CHUNKS = 8192;
    private static final int MAX_PENDING_CHUNKS = 512;
    private static final int MAX_CHUNKS_PER_SLICE = 8;
    private static final int MAX_PRIORITY_CANDIDATES_PER_SELECTION = 64;
    private static final long CACHE_WEIGHT_PER_ENTRY = 48L;

    private static final Set<Long> LOADED_KEYS = new LinkedHashSet<>();
    private static final ArrayDeque<Long> PENDING = new ArrayDeque<>();
    private static final Set<Long> PENDING_KEYS = new HashSet<>();
    private static final BoundedMemoryCache<Long, ChunkPriority> PRIORITIES =
        new BoundedMemoryCache<>(1024, 1024L * CACHE_WEIGHT_PER_ENTRY,
            ignored -> CACHE_WEIGHT_PER_ENTRY);

    private static final BoundedMemoryCache<Long, ChunkSectionProfile> SECTION_PROFILES =
        new BoundedMemoryCache<>(512, 16L * 1024L, ignored -> 32L);

    private static Object observedWorld;
    private static boolean drainScheduled;
    private static final TaskGeneration DRAIN_GENERATION = new TaskGeneration();
    private static boolean enabled;
    private static long loadedEvents;
    private static long unloadedEvents;
    private static long indexedChunks;
    private static long droppedEvents;
    private static long invalidatedEntries;
    private static long priorityCandidatesScanned;
    private static long deadlineScanStops;
    private static long lastPriorityScanNanos;
    private static long maxPriorityScanNanos;
    private static long profileCaptures;
    private static long profileMisses;
    private static long profileDeadlineSkips;
    private static ChunkSectionProfile lastProfile;

    private ChunkPreparationCoordinator() {}

    public static void onChunkLoad(ClientWorld world, WorldChunk chunk) {
        if (world == null || chunk == null || MinecraftClient.getInstance().world != world) return;
        observeWorld(world);
        long key = pack(chunk.getPos().x, chunk.getPos().z);
        if (!LOADED_KEYS.add(key)) return;
        loadedEvents++;

        while (LOADED_KEYS.size() > MAX_TRACKED_CHUNKS) {
            Long oldest = LOADED_KEYS.iterator().next();
            LOADED_KEYS.remove(oldest);
            PRIORITIES.invalidate(oldest);
            SECTION_PROFILES.invalidate(oldest);
            PENDING_KEYS.remove(oldest);
            PENDING.remove(oldest);
            droppedEvents++;
        }

        if (!enabled) return;
        if (PENDING_KEYS.add(key)) {
            if (PENDING.size() >= MAX_PENDING_CHUNKS) {
                Long discarded = PENDING.removeFirst();
                PENDING_KEYS.remove(discarded);
                droppedEvents++;
            }
            PENDING.addLast(key);
        }
    }

    public static void onChunkUnload(ClientWorld world, WorldChunk chunk) {
        if (world == null || chunk == null || MinecraftClient.getInstance().world != world) return;
        observeWorld(world);
        long key = pack(chunk.getPos().x, chunk.getPos().z);
        if (LOADED_KEYS.remove(key)) unloadedEvents++;
        if (PRIORITIES.containsKey(key)) invalidatedEntries++;
        PRIORITIES.invalidate(key);
        SECTION_PROFILES.invalidate(key);
        PENDING_KEYS.remove(key);
        PENDING.remove(key);
    }

    /** Called on the client thread after the scheduler tick. */
    public static void tick(MinecraftClient client) {
        observeWorld(client.world);

        if (!enabled || !BackgroundTaskScheduler.isEnabled()) {
            drainScheduled = false;
            return;
        }
        if (client.world == null || client.player == null || PENDING.isEmpty() || drainScheduled) {
            return;
        }

        long generation = DRAIN_GENERATION.current();
        drainScheduled = BackgroundTaskScheduler.submit(
            deadlineNanos -> runSliceSafely(deadlineNanos, generation));
    }

    private static boolean runSliceSafely(long deadlineNanos, long generation) throws Exception {
        if (!DRAIN_GENERATION.isCurrent(generation)) return true;
        try {
            return runSlice(deadlineNanos, generation);
        } catch (Exception error) {
            if (DRAIN_GENERATION.isCurrent(generation)) drainScheduled = false;
            throw error;
        }
    }

    private static boolean runSlice(long deadlineNanos, long generation) {
        if (!DRAIN_GENERATION.isCurrent(generation)) return true;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) {
            drainScheduled = false;
            return true;
        }

        int processed = 0;
        int playerChunkX = client.player.getChunkPos().x;
        int playerChunkZ = client.player.getChunkPos().z;
        double velocityX = client.player.getVelocity().x;
        double velocityZ = client.player.getVelocity().z;
        double speed = Math.sqrt(velocityX * velocityX + velocityZ * velocityZ);
        double directionX = speed > 0.02 ? velocityX / speed : 0.0;
        double directionZ = speed > 0.02 ? velocityZ / speed : 0.0;

        while (!PENDING.isEmpty() && processed < MAX_CHUNKS_PER_SLICE
            && System.nanoTime() < deadlineNanos) {
            Long selected = takeNearest(playerChunkX, playerChunkZ, directionX, directionZ, deadlineNanos);
            if (selected == null) break;
            long key = selected;
            PENDING_KEYS.remove(key);
            processed++;

            if (!LOADED_KEYS.contains(key)) continue;

            int chunkX = unpackX(key);
            int chunkZ = unpackZ(key);
            long dx = (long) chunkX - playerChunkX;
            long dz = (long) chunkZ - playerChunkZ;
            long distanceSquared = dx * dx + dz * dz;

            if (PRIORITIES.put(key, new ChunkPriority(distanceSquared))) {
                indexedChunks++;
            }

            Chunk chunk = client.world.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
            if (chunk != null) {
                long captureStarted = System.nanoTime();
                ChunkSectionProfile profile = ChunkSectionProfile.captureWithinDeadline(
                    chunk, captureStarted, deadlineNanos);
                if (profile == null) {
                    profileDeadlineSkips++;
                } else if (SECTION_PROFILES.put(key, profile)) {
                    profileCaptures++;
                    lastProfile = profile;
                }
            } else {
                profileMisses++;
            }
        }

        boolean complete = PENDING.isEmpty();
        if (complete && DRAIN_GENERATION.isCurrent(generation)) drainScheduled = false;
        return complete;
    }

    /** Selects the best candidate scanned before the shared scheduler deadline. */
    private static Long takeNearest(int playerChunkX, int playerChunkZ,
                                    double directionX, double directionZ,
                                    long deadlineNanos) {
        long scanStart = System.nanoTime();
        ChunkPrioritySelector.Selection selection = ChunkPrioritySelector.select(
            PENDING, playerChunkX, playerChunkZ, directionX, directionZ,
            MAX_PRIORITY_CANDIDATES_PER_SELECTION, deadlineNanos);
        priorityCandidatesScanned += selection.scannedCandidates();
        if (selection.deadlineReached()) deadlineScanStops++;
        lastPriorityScanNanos = System.nanoTime() - scanStart;
        maxPriorityScanNanos = Math.max(maxPriorityScanNanos, lastPriorityScanNanos);
        Long bestKey = selection.key();
        if (bestKey != null) PENDING.remove(bestKey);
        return bestKey;
    }

    private static void observeWorld(Object currentWorld) {
        if (currentWorld != observedWorld) {
            clearWorldState();
            observedWorld = currentWorld;
        }
    }

    private static void clearWorldState() {
        DRAIN_GENERATION.advance();
        LOADED_KEYS.clear();
        PENDING.clear();
        PENDING_KEYS.clear();
        PRIORITIES.clear();
        SECTION_PROFILES.clear();
        lastProfile = null;
        drainScheduled = false;
    }

    /** Enables bounded metadata indexing for chunks already delivered by the client. */
    public static void setEnabled(boolean value) {
        if (enabled == value) return;
        enabled = value;
        DRAIN_GENERATION.advance();
        drainScheduled = false;
        PENDING.clear();
        PENDING_KEYS.clear();
        if (enabled) {
            int queued = 0;
            for (Long key : LOADED_KEYS) {
                if (queued >= MAX_PENDING_CHUNKS) break;
                if (PENDING_KEYS.add(key)) {
                    PENDING.addLast(key);
                    queued++;
                }
            }
        }
    }

    public static boolean isEnabled() { return enabled; }


    public static int pendingChunkCount() { return PENDING.size(); }

    public static List<String> statusLines() {
        long profileAgeNanos = lastProfile == null
            ? -1L : Math.max(0L, System.nanoTime() - lastProfile.capturedAtNanos());
        String profileAge = profileAgeNanos < 0L
            ? "no sample"
            : String.format(java.util.Locale.ROOT, "%.1f s", profileAgeNanos / 1_000_000_000.0);
        return List.of(
            "Chunk metadata optimizer: " + (enabled ? "enabled" : "disabled"),
            "Chunk lifecycle index: tracking " + LOADED_KEYS.size()
                + "/" + MAX_TRACKED_CHUNKS + " recently loaded client chunks",
            "Pending priority work: " + PENDING.size() + "/" + MAX_PENDING_CHUNKS
                + " | scheduler task " + (drainScheduled ? "queued/running" : "idle"),
            "Priority cache: " + PRIORITIES.size() + "/1024 entries"
                + " | estimated " + (PRIORITIES.estimatedWeight() / 1024L) + " KiB"
                + " | evictions " + PRIORITIES.evictionCount(),
            "Events: load " + loadedEvents + " | unload " + unloadedEvents
                + " | indexed " + indexedChunks + " | dropped/capped " + droppedEvents
                + " | invalidated " + invalidatedEntries,
            "Section profiles: " + SECTION_PROFILES.size() + "/512 | captures " + profileCaptures
                + " | deadline skips " + profileDeadlineSkips + " | unavailable chunks " + profileMisses
                + (lastProfile == null ? " | no profile sample yet" : " | last: " + lastProfile.nonEmptySections()
                    + "/" + lastProfile.sectionCount() + " non-empty sections, random block/fluid tick sections "
                    + lastProfile.randomBlockTickSections() + "/" + lastProfile.randomFluidTickSections()),
            "Priority scan: candidates " + priorityCandidatesScanned + " | cap "
                + MAX_PRIORITY_CANDIDATES_PER_SELECTION + "/selection | deadline stops " + deadlineScanStops
                + " | last " + (lastPriorityScanNanos / 1_000_000.0) + " ms | max " + (maxPriorityScanNanos / 1_000_000.0) + " ms",
            "Last profile sample age: " + profileAge
                + " | point-in-time only; no automatic refresh or block-update invalidation.",
            "Metadata and distance priority only; no chunk requests, mesh building, or renderer changes."
        );
    }

    private static long pack(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    private static int unpackX(long key) {
        return (int) (key >> 32);
    }

    private static int unpackZ(long key) {
        return (int) key;
    }

    private record ChunkPriority(long distanceSquared) {}
}
