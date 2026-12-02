package com.voltgrid.station.observability;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VG-207 smoke: Station correlation logging pattern exposes MDC {@code trace_id}/{@code span_id}
 * placeholders (no load / SLI claim).
 */
class ObservabilityCorrelationPatternSmokeTests {

    @Test
    void stationCorrelationPatternExposesTraceAndSpanMdcKeys() throws IOException {
        Path properties = Path.of("src/main/resources/application.properties");
        assertThat(properties).exists();

        String correlationLine = Files.readAllLines(properties).stream()
                .map(String::trim)
                .filter(line -> line.startsWith("logging.pattern.correlation="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing logging.pattern.correlation"));

        String lower = correlationLine.toLowerCase(Locale.ROOT);
        assertThat(lower).contains("trace_id=%x{trace_id");
        assertThat(lower).contains("span_id=%x{span_id");
        assertThat(lower)
                .doesNotContain("idtoken")
                .doesNotContain("password")
                .doesNotContain("bearer");
    }
}
