package studio.minereal.vyro;

/** Provider-neutral on-device model contract. No Minecraft API or network access is exposed. */
public interface VnaeAiModel extends AutoCloseable {
    String modelId();

    /** Includes weights, tokenizer/runtime state, KV cache and inference scratch buffers. */
    long residentBytes();

    /** Called only on VNAE's low-priority worker thread. */
    VnaeAiProposal infer(VnaeAiObservation observation) throws Exception;

    @Override
    void close() throws Exception;
}
