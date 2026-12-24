package studio.minereal.vyro;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Opt-in provider for a user-supplied VNAE ONNX model.
 * The model is not bundled; loadModelAsync keeps file I/O and JNI setup off Minecraft threads.
 */
public final class VnaeOnnxFileModelProvider implements VnaeAiModelProvider {
    public static final long DEFAULT_MAX_MODEL_BYTES = 64L * 1024L * 1024L;
    public static final long DEFAULT_RESIDENT_ESTIMATE_BYTES = 256L * 1024L * 1024L;

    private final Path modelPath;
    private final long maxModelBytes;
    private final long residentEstimateBytes;

    public VnaeOnnxFileModelProvider(Path modelPath) {
        this(modelPath, DEFAULT_MAX_MODEL_BYTES, DEFAULT_RESIDENT_ESTIMATE_BYTES);
    }

    public VnaeOnnxFileModelProvider(Path modelPath, long maxModelBytes, long residentEstimateBytes) {
        if (modelPath == null) throw new IllegalArgumentException("modelPath is required");
        if (maxModelBytes <= 0L || maxModelBytes > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("maxModelBytes must be within 1..Integer.MAX_VALUE");
        }
        if (residentEstimateBytes < maxModelBytes) {
            throw new IllegalArgumentException("resident estimate must cover the maximum model file size");
        }
        this.modelPath = modelPath.toAbsolutePath().normalize();
        this.maxModelBytes = maxModelBytes;
        this.residentEstimateBytes = residentEstimateBytes;
    }

    @Override public String providerId() { return "vnae-onnx-file-v1"; }

    /** Architecture-only check: deliberately does not load JNI or ONNX Runtime. */
    @Override public boolean isSupported() {
        return isArm64Architecture(System.getProperty("os.arch", ""));
    }

    static boolean isArm64Architecture(String architecture) {
        return architecture != null && (architecture.equalsIgnoreCase("aarch64")
            || architecture.equalsIgnoreCase("arm64"));
    }

    @Override public long estimatedResidentBytes() { return residentEstimateBytes; }

    @Override
    public VnaeAiModel load() throws IOException {
        if (!isSupported()) throw new UnsupportedOperationException("VNAE ONNX provider requires Android ARM64");
        byte[] modelBytes = readModelBytes(modelPath, maxModelBytes);
        try {
            return VnaeOnnxAiModel.open(modelBytes, residentEstimateBytes);
        } finally {
            // JNI copies the bytes into the native session; do not retain a Java copy.
            Arrays.fill(modelBytes, (byte) 0);
        }
    }

    static byte[] readModelBytes(Path path, long maximumBytes) throws IOException {
        if (path == null || maximumBytes <= 0L || maximumBytes > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid model path or size limit");
        }
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("ONNX model file is missing or is not a regular file: " + path);
        }
        long initialSize = Files.size(path);
        if (initialSize <= 0L || initialSize > maximumBytes) {
            throw new IOException("ONNX model file size is outside the configured limit");
        }

        int initialCapacity = (int) Math.min(initialSize, 1024L * 1024L);
        try (InputStream input = Files.newInputStream(path);
             ByteArrayOutputStream output = new ByteArrayOutputStream(initialCapacity)) {
            byte[] buffer = new byte[16 * 1024];
            long total = 0L;
            int read;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > maximumBytes) throw new IOException("ONNX model grew beyond the configured size limit");
                output.write(buffer, 0, read);
            }
            if (total == 0L) throw new IOException("ONNX model file is empty");
            return output.toByteArray();
        }
    }
}
