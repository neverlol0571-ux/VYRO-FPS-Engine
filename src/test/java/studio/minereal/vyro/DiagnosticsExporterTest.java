package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagnosticsExporterTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void createsUtf8ReportAndCreatesMissingDirectory() throws Exception {
        Path outputDirectory = temporaryDirectory.resolve("reports");
        Instant timestamp = Instant.parse("2026-12-24T02:03:04.123Z");

        Path report = DiagnosticsExporter.export(outputDirectory,
            List.of("Frame p95: 16.7 ms", "Сборка: успешно"), timestamp);

        assertTrue(Files.isRegularFile(report));
        assertEquals("vyro-diagnostics-20261224-020304-123.txt",
            report.getFileName().toString());
        String content = Files.readString(report, StandardCharsets.UTF_8);
        assertTrue(content.contains("Generated UTC: 2026-12-24T02:03:04.123Z"));
        assertTrue(content.contains("Frame p95: 16.7 ms"));
        assertTrue(content.contains("Сборка: успешно"));
        assertTrue(content.contains("no player names"));
    }

    @Test
    void rejectsMissingArguments() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
            () -> DiagnosticsExporter.export(temporaryDirectory, null, Instant.EPOCH));
    }
}
