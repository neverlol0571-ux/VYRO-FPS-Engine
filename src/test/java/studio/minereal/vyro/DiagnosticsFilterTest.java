package studio.minereal.vyro;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;

class DiagnosticsFilterTest {
    @Test
    void emptyQueryReturnsAllNonNullLines() {
        assertEquals(List.of("Frame p95: 16.7 ms", "Heap: 512 MiB"),
            DiagnosticsFilter.filter(Arrays.asList("Frame p95: 16.7 ms", null, "Heap: 512 MiB"), "  "));
    }

    @Test
    void filtersCaseInsensitivelyAndPreservesOriginalText() {
        List<String> source = List.of("Frame p95: 16.7 ms", "Heap: 512 MiB", "VNAE: OFF");
        assertEquals(List.of("Frame p95: 16.7 ms"),
            DiagnosticsFilter.filter(source, "fRaMe"));
        assertEquals(List.of("Heap: 512 MiB"), DiagnosticsFilter.filter(source, "HEAP"));
    }

    @Test
    void handlesNullQueryAndNullLines() {
        assertEquals(List.of("one", "two"),
            DiagnosticsFilter.filter(Arrays.asList("one", null, "two"), null));
        assertEquals(List.of(), DiagnosticsFilter.filter(null, "heap"));
    }
}
