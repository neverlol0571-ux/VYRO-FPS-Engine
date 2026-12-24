package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class VnaeOnnxFileModelProviderTest {
    @TempDir Path tempDir;

    @Test void exposesStableProviderIdAndConfiguredEstimate() {
        VnaeOnnxFileModelProvider provider = new VnaeOnnxFileModelProvider(
            tempDir.resolve("model.onnx"), 1024L, 4096L);
        assertEquals("vnae-onnx-file-v1", provider.providerId());
        assertEquals(4096L, provider.estimatedResidentBytes());
    }

    @Test void requiresEstimateToCoverMaximumModelFile() {
        assertThrows(IllegalArgumentException.class, () ->
            new VnaeOnnxFileModelProvider(tempDir.resolve("model.onnx"), 4096L, 2048L));
        assertThrows(IllegalArgumentException.class, () ->
            new VnaeOnnxFileModelProvider(tempDir.resolve("model.onnx"), 0L, 4096L));
    }

    @Test void recognizesOnlyArm64RuntimeArchitectures() {
        assertTrue(VnaeOnnxFileModelProvider.isArm64Architecture("aarch64"));
        assertTrue(VnaeOnnxFileModelProvider.isArm64Architecture("ARM64"));
        assertFalse(VnaeOnnxFileModelProvider.isArm64Architecture("x86_64"));
        assertFalse(VnaeOnnxFileModelProvider.isArm64Architecture(null));
    }

    @Test void readsRegularModelFileWithinConfiguredBound() throws Exception {
        Path model = tempDir.resolve("fixture.onnx");
        byte[] contents = new byte[] {1, 2, 3, 4, 5};
        Files.write(model, contents);
        assertArrayEquals(contents, VnaeOnnxFileModelProvider.readModelBytes(model, 5L));
    }

    @Test void rejectsMissingEmptyAndOversizedModelFiles() throws Exception {
        assertThrows(IOException.class, () ->
            VnaeOnnxFileModelProvider.readModelBytes(tempDir.resolve("missing.onnx"), 16L));

        Path empty = tempDir.resolve("empty.onnx");
        Files.createFile(empty);
        assertThrows(IOException.class, () ->
            VnaeOnnxFileModelProvider.readModelBytes(empty, 16L));

        Path oversized = tempDir.resolve("large.onnx");
        Files.write(oversized, new byte[17]);
        assertThrows(IOException.class, () ->
            VnaeOnnxFileModelProvider.readModelBytes(oversized, 16L));
    }
}
