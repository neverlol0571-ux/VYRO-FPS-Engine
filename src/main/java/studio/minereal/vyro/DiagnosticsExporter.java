package studio.minereal.vyro;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Writes a shareable, local-only diagnostic snapshot without collecting player content. */
public final class DiagnosticsExporter {
    private static final DateTimeFormatter FILE_STAMP =
        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS").withZone(ZoneOffset.UTC);

    private DiagnosticsExporter() {}

    /**
     * Writes UTF-8 text through a sibling temporary file and atomic replacement where supported.
     * The caller owns the report content; this class never reads game, account, or network data.
     */
    public static Path export(Path directory, List<String> lines, Instant timestamp) throws IOException {
        if (directory == null || lines == null || timestamp == null) {
            throw new IllegalArgumentException("directory, lines, and timestamp are required");
        }
        Files.createDirectories(directory);
        String filename = "vyro-diagnostics-" + FILE_STAMP.format(timestamp) + ".txt";
        Path destination = directory.resolve(filename);
        Path temporary = directory.resolve(filename + ".tmp");

        StringBuilder text = new StringBuilder(1024);
        text.append("VYRO FPS Engine diagnostics\n");
        text.append("Generated UTC: ").append(timestamp).append('\n');
        text.append("Privacy: local runtime metrics and loaded-mod inventory only; no player names, chat, coordinates, or network payloads.\n");
        text.append("------------------------------------------------------------\n");
        for (String line : lines) {
            if (line != null) text.append(line).append('\n');
        }

        try {
            Files.writeString(temporary, text, StandardCharsets.UTF_8);
            try {
                return Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                return Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException failure) {
            Files.deleteIfExists(temporary);
            throw failure;
        }
    }
}
