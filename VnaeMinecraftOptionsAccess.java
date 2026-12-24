package studio.minereal.vyro;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.particle.ParticlesMode;

/** Client-thread-only adapter for the reversible VNAE settings transaction. */
public final class VnaeMinecraftOptionsAccess implements VnaeSettingsTransaction.Access {
    private final MinecraftClient client;

    public VnaeMinecraftOptionsAccess(MinecraftClient client) {
        if (client == null) throw new IllegalArgumentException("Minecraft client is required");
        this.client = client;
    }

    @Override
    public int read(VnaeSettingsTransaction.Setting setting) {
        requireClientThread();
        return switch (setting) {
            case CLOUD_QUALITY -> cloudToLevel(client.options.getCloudRenderMode().getValue());
            case PARTICLE_DENSITY -> particlesToLevel(client.options.getParticles().getValue());
            case RENDER_DISTANCE -> client.options.getViewDistance().getValue();
        };
    }

    @Override
    public void write(VnaeSettingsTransaction.Setting setting, int value) {
        requireClientThread();
        switch (setting) {
            case CLOUD_QUALITY -> client.options.getCloudRenderMode().setValue(levelToCloud(value));
            case PARTICLE_DENSITY -> client.options.getParticles().setValue(levelToParticles(value));
            case RENDER_DISTANCE -> client.options.getViewDistance().setValue(value);
        }
    }

    private void requireClientThread() {
        if (!client.isOnThread()) {
            throw new IllegalStateException("VNAE graphics options must be accessed on the Minecraft client thread");
        }
    }

    private static int cloudToLevel(CloudRenderMode mode) {
        return switch (mode) {
            case OFF -> 0;
            case FAST -> 1;
            case FANCY -> 2;
        };
    }

    private static CloudRenderMode levelToCloud(int level) {
        return switch (level) {
            case 0 -> CloudRenderMode.OFF;
            case 1 -> CloudRenderMode.FAST;
            case 2 -> CloudRenderMode.FANCY;
            default -> throw new IllegalArgumentException("Unsupported cloud quality level: " + level);
        };
    }

    private static int particlesToLevel(ParticlesMode mode) {
        return switch (mode) {
            case MINIMAL -> 0;
            case DECREASED -> 1;
            case ALL -> 2;
        };
    }

    private static ParticlesMode levelToParticles(int level) {
        return switch (level) {
            case 0 -> ParticlesMode.MINIMAL;
            case 1 -> ParticlesMode.DECREASED;
            case 2 -> ParticlesMode.ALL;
            default -> throw new IllegalArgumentException("Unsupported particle density level: " + level);
        };
    }
}
