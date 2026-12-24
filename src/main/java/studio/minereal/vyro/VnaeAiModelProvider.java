package studio.minereal.vyro;

/** Extension point for a separately validated Android/ARM64 inference backend. */
public interface VnaeAiModelProvider {
    String providerId();

    /** Cheap capability check; implementations must not load native libraries here. */
    boolean isSupported();

    /** Conservative upper bound, reserved before the provider allocates model/runtime memory. */
    long estimatedResidentBytes();

    /** Called off Minecraft threads after the estimated memory has been reserved. */
    VnaeAiModel load() throws Exception;
}
