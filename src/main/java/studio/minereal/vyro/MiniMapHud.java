package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.block.MapColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;

/**
 * Small terrain overview based exclusively on full chunks already present in the
 * client world. Chunk lookups are explicitly non-loading and sampling is spread
 * over client ticks to avoid a large one-frame workload.
 */
public final class MiniMapHud {
    private static final int RADIUS = 12;
    private static final int SIDE = RADIUS * 2 + 1;
    private static final int CELL = 4;
    private static final int MAP_SIDE = SIDE * CELL;
    private static final int MAP_SIZE = MAP_SIDE;
    private static final int[][] COLORS = new int[MAP_SIDE][MAP_SIDE];
    private static final boolean[][] KNOWN = new boolean[MAP_SIDE][MAP_SIDE];

    private static boolean enabled;
    private static boolean previewEnabled;
    private static Object observedWorld;
    private static int centerChunkX = Integer.MIN_VALUE;
    private static int centerChunkZ = Integer.MIN_VALUE;
    private static int scanIndex = SIDE * SIDE;
    private static int refreshTicks;
    private static int cachedPlayerX;
    private static int cachedPlayerY;
    private static int cachedPlayerZ;

    private MiniMapHud() {}

    public static void initialize() {
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(VyroFpsEngine.MOD_ID, "minimap"),
            (context, tickCounter) -> HudScale.renderScaled(context, () -> MiniMapHud.render(context, tickCounter))
        );
        ClientTickEvents.END_CLIENT_TICK.register(MiniMapHud::tick);
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        if (value) {
            scanIndex = 0;
            refreshTicks = 0;
        } else {
            clearMap();
        }
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setPreviewEnabled(boolean value) {
        previewEnabled = value;
        if (value) {
            scanIndex = 0;
            refreshTicks = 0;
        }
    }

    private static void tick(MinecraftClient client) {
        if ((!enabled && !previewEnabled) || client.world == null || client.player == null) {
            if (client.world == null) {
                observedWorld = null;
                centerChunkX = Integer.MIN_VALUE;
                centerChunkZ = Integer.MIN_VALUE;
                scanIndex = SIDE * SIDE;
            }
            return;
        }

        if (observedWorld != client.world) {
            observedWorld = client.world;
            centerChunkX = Integer.MIN_VALUE;
            centerChunkZ = Integer.MIN_VALUE;
            clearMap();
        }

        int playerChunkX = client.player.getChunkPos().x;
        int playerChunkZ = client.player.getChunkPos().z;
        if (playerChunkX != centerChunkX || playerChunkZ != centerChunkZ) {
            centerChunkX = playerChunkX;
            centerChunkZ = playerChunkZ;
            clearMap();
            scanIndex = 0;
            refreshTicks = 0;
        }

        if (++refreshTicks >= 20 && scanIndex >= SIDE * SIDE) {
            refreshTicks = 0;
            scanIndex = 0;
        }

        // Refresh player coordinates before sampling so height shading never uses
        // the previous tick's Y position (especially after teleporting or jumping).
        cachedPlayerX = client.player.getBlockX();
        cachedPlayerY = client.player.getBlockY();
        cachedPlayerZ = client.player.getBlockZ();

        // Minimap sampling is optional client work: share the adaptive frame/heap
        // budget so terrain refresh slows down before it can worsen frame spikes.
        long workStart = System.nanoTime();
        long workBudget = VnaeController.isEnabled()
            ? VnaeController.optionalWorkBudgetNanos(1_000_000L)
            : FrameTelemetry.optionalWorkBudgetNanos(workStart, 1_000_000L);
        if (workBudget <= 0L) return;
        long workDeadline = workStart + workBudget;

        // Sample a 4x4 grid in at most 16 already-loaded chunks per tick, stopping
        // earlier when the shared adaptive budget is exhausted.
        int processed = 0;
        while (scanIndex < SIDE * SIDE && processed < 16
            && System.nanoTime() < workDeadline) {
            int index = scanIndex++;
            int mapX = index % SIDE;
            int mapZ = index / SIDE;
            int chunkX = centerChunkX + mapX - RADIUS;
            int chunkZ = centerChunkZ + mapZ - RADIUS;
            Chunk chunk = client.world.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
            for (int sampleX = 0; sampleX < CELL; sampleX++) {
                for (int sampleZ = 0; sampleZ < CELL; sampleZ++) {
                    int pixelX = mapX * CELL + sampleX;
                    int pixelZ = mapZ * CELL + sampleZ;
                    KNOWN[pixelX][pixelZ] = false;
                    COLORS[pixelX][pixelZ] = 0;
                    if (chunk == null || !chunk.hasHeightmap(Heightmap.Type.WORLD_SURFACE)) continue;
                    int localX = sampleX * 4 + 2;
                    int localZ = sampleZ * 4 + 2;
                    int surfaceY = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, localX, localZ) - 1;
                    if (surfaceY < chunk.getBottomY() || surfaceY > chunk.getTopYInclusive()) continue;
                    BlockPos samplePos = new BlockPos((chunkX << 4) + localX, surfaceY, (chunkZ << 4) + localZ);
                    MapColor mapColor = chunk.getBlockState(samplePos).getMapColor(chunk, samplePos);
                    if (mapColor == null || mapColor.color == 0) continue;
                    int shade = surfaceY > cachedPlayerY + 8 ? 0x00181818
                        : surfaceY < cachedPlayerY - 8 ? 0x00202020 : 0;
                    COLORS[pixelX][pixelZ] = 0xFF000000 | ((mapColor.color + shade) & 0x00FFFFFF);
                    KNOWN[pixelX][pixelZ] = true;
                }
            }
            processed++;
        }

    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (VyroClickGui.isMinimalHudEnabled()) return;
        if (!enabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;

        int frameWidth = MAP_SIZE + 12;
        int frameHeight = MAP_SIZE + 29;
        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        // Keep the map in the lower-right by default so it does not cover
        // the food/saturation panel, which occupies the upper-right corner.
        int[] position = HudLayout.position("minimap",
            Math.max(7, screenWidth - frameWidth - 7),
            Math.max(7, screenHeight - frameHeight - 7),
            frameWidth, frameHeight, screenWidth, screenHeight);
        int left = position[0];
        int top = position[1];

        VyroUiTheme.panel(context, left, top, frameWidth, frameHeight);
        context.drawTextWithShadow(client.textRenderer,
            net.minecraft.text.Text.literal("VYRO  /  MAP"),
            left + 6, top + 5, VyroUiTheme.PURPLE);
        context.drawTextWithShadow(client.textRenderer,
            net.minecraft.text.Text.literal("25 × 25"),
            left + frameWidth - 39, top + 5, VyroUiTheme.MUTED);

        int mapLeft = left + 6;
        int mapTop = top + 17;
        VyroUiTheme.card(context, mapLeft - 1, mapTop - 1, MAP_SIZE + 2, MAP_SIZE + 2, false);
        for (int x = 0; x < MAP_SIDE; x++) {
            for (int z = 0; z < MAP_SIDE; z++) {
                int px = mapLeft + x;
                int py = mapTop + z;
                context.fill(px, py, px + 1, py + 1,
                    KNOWN[x][z] ? COLORS[x][z] : 0x00202228);
            }
        }

        int playerSubX = Math.floorMod(cachedPlayerX, 16) / 4;
        int playerSubZ = Math.floorMod(cachedPlayerZ, 16) / 4;
        int centerX = mapLeft + RADIUS * CELL + playerSubX;
        int centerZ = mapTop + RADIUS * CELL + playerSubZ;
        for (int[] offset : Waypoints.getMapOffsets()) {
            int dx = offset[0];
            int dz = offset[1];
            int subX = offset.length > 3 ? offset[2] : 1;
            int subZ = offset.length > 3 ? offset[3] : 1;
            boolean active = offset.length > 4 && offset[4] == 1;
            if (Math.abs(dx) > RADIUS || Math.abs(dz) > RADIUS) continue;
            int markerX = mapLeft + (RADIUS + dx) * CELL + subX;
            int markerZ = mapTop + (RADIUS + dz) * CELL + subZ;
            int markerSize = active ? 7 : 5;
            context.fill(markerX - markerSize / 2 - 1, markerZ - markerSize / 2 - 1,
                markerX + markerSize / 2 + 1, markerZ + markerSize / 2 + 1, 0xFF171020);
            context.fill(markerX - markerSize / 2, markerZ - markerSize / 2,
                markerX + markerSize / 2 + 1, markerZ + markerSize / 2 + 1,
                active ? VyroUiTheme.GREEN : VyroUiTheme.ORANGE);
        }

        float yawRadians = client.player.getYaw() * (float) (Math.PI / 180.0);
        int headingX = Math.round((float) -Math.sin(yawRadians) * 7.0f);
        int headingZ = Math.round((float) Math.cos(yawRadians) * 7.0f);
        for (int step = 3; step <= 7; step++) {
            int px = centerX + Math.round(headingX * step / 7.0f);
            int pz = centerZ + Math.round(headingZ * step / 7.0f);
            context.fill(px - 1, pz - 1, px + 2, pz + 2, 0xFFFFFFFF);
        }
        context.fill(centerX - 3, centerZ - 3, centerX + 4, centerZ + 4, 0xFF171020);
        context.fill(centerX - 2, centerZ - 2, centerX + 3, centerZ + 3, 0xFFFFFFFF);
        context.fill(centerX - 1, centerZ - 1, centerX + 2, centerZ + 2, VyroUiTheme.ORANGE);

        String coords = cachedPlayerX + "  " + cachedPlayerY + "  " + cachedPlayerZ;
        context.drawTextWithShadow(client.textRenderer, net.minecraft.text.Text.literal(coords),
            left + 6, mapTop + MAP_SIZE + 4, VyroUiTheme.TEXT);
    }

    /** Draws a compact, scaled terrain preview inside another VYRO screen. */
    public static void renderMapOnly(DrawContext context, int mapLeft, int mapTop) {
        renderMapOnly(context, mapLeft, mapTop, CELL);
    }

    public static void renderMapOnly(DrawContext context, int mapLeft, int mapTop, int cellSize) {
        int pixelSize = Math.max(2, Math.min(CELL, cellSize));
        int previewSize = SIDE * pixelSize;
        // Transparent minimap preview border.
        for (int chunkX = 0; chunkX < SIDE; chunkX++) {
            for (int chunkZ = 0; chunkZ < SIDE; chunkZ++) {
                int sourceX = chunkX * CELL + CELL / 2;
                int sourceZ = chunkZ * CELL + CELL / 2;
                int color = KNOWN[sourceX][sourceZ] ? COLORS[sourceX][sourceZ] : 0x00202228;
                int px = mapLeft + chunkX * pixelSize;
                int py = mapTop + chunkZ * pixelSize;
                context.fill(px, py, px + pixelSize, py + pixelSize, color);
            }
        }
        for (int[] offset : Waypoints.getMapOffsets()) {
            int dx = offset[0];
            int dz = offset[1];
            int subX = offset.length > 3 ? offset[2] : 1;
            int subZ = offset.length > 3 ? offset[3] : 1;
            boolean active = offset.length > 4 && offset[4] == 1;
            if (Math.abs(dx) > RADIUS || Math.abs(dz) > RADIUS) continue;
            int markerX = mapLeft + (RADIUS + dx) * pixelSize
                + Math.min(pixelSize - 1, subX * pixelSize / CELL);
            int markerZ = mapTop + (RADIUS + dz) * pixelSize
                + Math.min(pixelSize - 1, subZ * pixelSize / CELL);
            int markerSize = active ? 5 : 3;
            context.fill(markerX - markerSize / 2 - 1, markerZ - markerSize / 2 - 1,
                markerX + markerSize / 2 + 1, markerZ + markerSize / 2 + 1, 0xFF241308);
            context.fill(markerX - markerSize / 2, markerZ - markerSize / 2,
                markerX + markerSize / 2 + 1, markerZ + markerSize / 2 + 1,
                active ? 0xFFFFFFFF : 0xFFFF8A24);
            if (active) context.fill(markerX - 1, markerZ - 1, markerX + 2, markerZ + 2, 0xFFFF6B18);
        }
        MinecraftClient client = MinecraftClient.getInstance();
        int playerSubX = client.player == null ? 1 : Math.floorMod(client.player.getBlockX(), 16) / 4;
        int playerSubZ = client.player == null ? 1 : Math.floorMod(client.player.getBlockZ(), 16) / 4;
        int centerX = mapLeft + RADIUS * pixelSize + Math.min(pixelSize - 1, playerSubX * pixelSize / CELL);
        int centerZ = mapTop + RADIUS * pixelSize + Math.min(pixelSize - 1, playerSubZ * pixelSize / CELL);
        if (client.player != null) {
            float yawRadians = client.player.getYaw() * (float) (Math.PI / 180.0);
            int headingX = Math.round((float) -Math.sin(yawRadians) * 5.0f);
            int headingZ = Math.round((float) Math.cos(yawRadians) * 5.0f);
            for (int step = 2; step <= 5; step++) {
                int px = centerX + Math.round(headingX * step / 5.0f);
                int pz = centerZ + Math.round(headingZ * step / 5.0f);
                context.fill(px, pz, px + 1, pz + 1, 0xFFFFFFFF);
            }
        }
        context.fill(centerX - 2, centerZ - 2, centerX + 3, centerZ + 3, 0xFFFFFFFF);
        context.fill(centerX - 1, centerZ - 1, centerX + 2, centerZ + 2, 0xFFFF6B18);
    }

    private static void clearMap() {
        for (int x = 0; x < MAP_SIDE; x++) {
            for (int z = 0; z < MAP_SIDE; z++) {
                COLORS[x][z] = 0;
                KNOWN[x][z] = false;
            }
        }
    }
}
