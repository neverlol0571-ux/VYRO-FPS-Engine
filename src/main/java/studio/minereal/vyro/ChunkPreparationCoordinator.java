package studio.minereal.vyro;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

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
    private static final long PROFILE_REFRESH_INTERVAL_NANOS = 15_000_000_000L;
    private static final long CACHE_WEIGHT_PER_ENTRY = 48L;

    private static final Set<Long> LOADED_KEYS = new LinkedHashSet<>();
    private static final BoundedChunkWorkQueue PENDING = new BoundedChunkWorkQueue(MAX_PENDING_CHUNKS);
    // Deadline-expired profiles wait until the current pending batch drains.
    private static final BoundedChunkWorkQueue DEFERRED = new BoundedChunkWorkQueue(MAX_PENDING_CHUNKS);
    // Rotating bounded sample of recently loaded chunks; one key is inspected per client tick.
    private static final BoundedChunkWorkQueue PROFILE_REFRESH_SCAN = new BoundedChunkWorkQueue(MAX_PENDING_CHUNKS);
    private static final BoundedMemoryCache<Long, ChunkPriority> PRIORITIES =
        new BoundedMemoryCache<>(1024, 1024L * CACHE_WEIGHT_PER_ENTRY,
            ignored -> CACHE_WEIGHT_PER_ENTRY);

    private static final BoundedMemoryCache<Long, ChunkSectionProfile> SECTION_PROFILES =
        new BoundedMemoryCache<>(512, 16L * 1024L, ignored -> 32L);
    // Resumable scalar-only cursors prevent a deadline miss from restarting at section zero.
    private static final BoundedMemoryCache<Long, ChunkSectionProfileCapture> PROFILE_CAPTURES =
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
    private static long deferredRetryDrops;
    private static long profileRefreshQueued;
    private static long profileRefreshScanEvictions;
    private static ChunkSectionProfile lastProfile;

    private ChunkPreparationCoordinator() {}

    public static void onChunkLoad(ClientWorld world, WorldChunk chunk) {
        if (world == null || chunk == null || MinecraftClient.getInstance().world != world) return;
        observeWorld(world);
        long key = pack(chunk.getPos().x, chunk.getPos().z);
        boolean newlyTracked = LOADED_KEYS.add(key);
        loadedEvents++;

        // A load event for an already indexed coordinate can represent a replaced
        // client chunk even when its vertical section count is unchanged. Never reuse
        // a profile or partial cursor from the previous chunk instance.
        if (!newlyTracked) {
            invalidateChunkWorkState(key, PRIORITIES, SECTION_PROFILES, PROFILE_CAPTURES,
                PENDING, DEFERRED, PROFILE_REFRESH_SCAN);
        }
        if (!PROFILE_REFRESH_SCAN.add(key)) {
            PROFILE_REFRESH_SCAN.removeOldest();
            if (PROFILE_REFRESH_SCAN.add(key)) profileRefreshScanEvictions++;
        }

        while (LOADED_KEYS.size() > MAX_TRACKED_CHUNKS) {
            Long oldest = LOADED_KEYS.iterator().next();
            LOADED_KEYS.remove(oldest);
            PRIORITIES.invalidate(oldest);
            SECTION_PROFILES.invalidate(oldest);
            PROFILE_CAPTURES.invalidate(oldest);
            PENDING.remove(oldest);
            DEFERRED.remove(oldest);
            PROFILE_REFRESH_SCAN.remove(oldest);
            droppedEvents++;
        }

        if (!enabled) return;
        if (!PENDING.contains(key)) {
            if (PENDING.size() >= MAX_PENDING_CHUNKS) {
                PENDING.removeOldest();
                droppedEvents++;
            }
            PENDING.add(key);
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
        PROFILE_CAPTURES.invalidate(key);
        PENDING.remove(key);
        DEFERRED.remove(key);
        PROFILE_REFRESH_SCAN.remove(key);
    }

    /** Called on the client thread after the scheduler tick. */
    public static void tick(MinecraftClient client) {
        observeWorld(client.world);

        if (!enabled || !BackgroundTaskScheduler.isEnabled()) {
            drainScheduled = false;
            return;
        }
        if (client.world == null || client.player == null) return;
        scanOneProfileForRefresh();
        if (drainScheduled) return;
        // Retry deferred candidates only after the current batch has had a chance
        // to progress, preventing one expensive profile from monopolizing slices.
        if (PENDING.isEmpty()) {
            while (!DEFERRED.isEmpty()) {
                Long deferred = DEFERRED.removeOldest();
                if (deferred != null && LOADED_KEYS.contains(deferred)) PENDING.add(deferred);
            }
        }
        if (PENDING.isEmpty()) return;

        long generation = DRAIN_GENERATION.current();
        drainScheduled = BackgroundTaskScheduler.submit(
            deadlineNanos -> runSliceSafely(deadlineNanos, generation));
    }

    /** Rotates through a bounded sample and re-queues profiles that have aged out. */
    private static void scanOneProfileForRefresh() {
        Long key = PROFILE_REFRESH_SCAN.removeOldest();
        if (key == null) return;
        if (LOADED_KEYS.contains(key)) {
            ChunkSectionProfile profile = SECTION_PROFILES.get(key);
            boolean stale = profile == null
                || System.nanoTime() - profile.capturedAtNanos() >= PROFILE_REFRESH_INTERVAL_NANOS;
            if (stale && !PENDING.contains(key) && !DEFERRED.contains(key)
                && !PROFILE_CAPTURES.containsKey(key) && PENDING.size() < MAX_PENDING_CHUNKS) {
                if (PENDING.add(key)) profileRefreshQueued++;
            }
            PROFILE_REFRESH_SCAN.add(key);
        }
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
                ChunkSection[] sections = chunk.getSectionArray();
                ChunkSectionProfileCapture capture = PROFILE_CAPTURES.get(key);
                // A refreshed/replaced chunk can expose a different vertical section count.
                // Discard the stale cursor and restart rather than failing the scheduler task.
                if (capture == null || !capture.matchesSectionCount(sections.length)) {
                    capture = new ChunkSectionProfileCapture(sections.length);
                }
                boolean captureComplete = capture.advance(sections, deadlineNanos);
                if (!captureComplete) {
                    PROFILE_CAPTURES.put(key, capture);
                    profileDeadlineSkips++;
                    // Keep the candidate, but defer it until the rest of the current
                    // batch has been processed. Complete this scheduler task now:
                    // returning false would let the scheduler retry it in the
                    // same tick and repeatedly select the same nearest chunk.
                    if (!deferCaptureForRetry(DEFERRED, PROFILE_CAPTURES, key)) {
                        // Do not strand a resumable cursor when the bounded retry queue is full.
                        // The rotating refresh scan can safely start a fresh capture later.
                        deferredRetryDrops++;
                        droppedEvents++;
                    }
                    drainScheduled = false;
                    return true;
                }
                PROFILE_CAPTURES.invalidate(key);
                ChunkSectionProfile profile = capture.toProfile(System.nanoTime());
                if (SECTION_PROFILES.put(key, profile)) {
                    profileCaptures++;
                    lastProfile = profile;
                }
            } else {
                // The client may have unloaded/replaced this chunk before its lifecycle
                // callback is observed. Never leave a partial cursor blocking refresh.
                PROFILE_CAPTURES.invalidate(key);
                profileMisses++;
            }
        }

        boolean complete = PENDING.isEmpty();
        if (complete && DRAIN_GENERATION.isCurrent(generation)) drainScheduled = false;
        return complete;
    }

    /** Clears all derived work for a coordinate when a new chunk instance replaces it. */
    static void invalidateChunkWorkState(
        long key,
        BoundedMemoryCache<Long, ?> priorities,
        BoundedMemoryCache<Long, ChunkSectionProfile> profiles,
        BoundedMemoryCache<Long, ChunkSectionProfileCapture> captures,
        BoundedChunkWorkQueue pending,
        BoundedChunkWorkQueue deferred,
        BoundedChunkWorkQueue refreshScan
    ) {
        priorities.invalidate(key);
        profiles.invalidate(key);
        captures.invalidate(key);
        pending.remove(key);
        deferred.remove(key);
        refreshScan.remove(key);
    }

    /**
     * Retains a partial cursor only when its key was successfully queued for a later retry.
     * On overflow, discard the cursor so the rotating refresh scan can retry from section zero.
     */
    static boolean deferCaptureForRetry(BoundedChunkWorkQueue deferred,
                                        BoundedMemoryCache<Long, ChunkSectionProfileCapture> captures,
                                        long key) {
        if (deferred.add(key)) return true;
        captures.invalidate(key);
        return false;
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
        DEFERRED.clear();
        PROFILE_REFRESH_SCAN.clear();
        PRIORITIES.clear();
        SECTION_PROFILES.clear();
        PROFILE_CAPTURES.clear();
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
        DEFERRED.clear();
        PROFILE_CAPTURES.clear();
        if (enabled) {
            int queued = 0;
            for (Long key : LOADED_KEYS) {
                if (queued >= MAX_PENDING_CHUNKS) break;
                if (!PENDING.contains(key) && PENDING.add(key)) queued++;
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
                + " | deferred retries " + DEFERRED.size() + "/" + MAX_PENDING_CHUNKS
                + " | retry queue overflow " + deferredRetryDrops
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
            "Resumable captures: " + PROFILE_CAPTURES.size() + "/512 in progress"
                + " | cursor cache evictions " + PROFILE_CAPTURES.evictionCount(),
            "Profile refresh: " + profileRefreshQueued + " queued | rotating scan "
                + PROFILE_REFRESH_SCAN.size() + "/" + MAX_PENDING_CHUNKS
                + " | scan replacements " + profileRefreshScanEvictions
                + " | refresh interval 15 s (one candidate checked per client tick)",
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
