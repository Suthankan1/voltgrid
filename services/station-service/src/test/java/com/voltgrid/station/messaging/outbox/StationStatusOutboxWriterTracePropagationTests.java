package com.voltgrid.station.messaging.outbox;

import com.voltgrid.station.messaging.event.StationStatusChangedEvent;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceState;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

/**
 * VG-207 smoke: active W3C trace context is captured into outbox {@code trace_context}
 * (no load / SLO claim).
 */
@ExtendWith(MockitoExtension.class)
class StationStatusOutboxWriterTracePropagationTests {

    private static final String TRACE_ID = "0123456789abcdef0123456789abcdef";
    private static final String SPAN_ID = "0123456789abcdef";

    @Mock
    private OutboxEventRepository outboxEventRepository;

    private StationStatusOutboxWriter writer;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @BeforeEach
    void setUp() {
        writer = new StationStatusOutboxWriter(outboxEventRepository, jsonMapper);
    }

    @Test
    void capturesW3cTraceparentFromCurrentContextIntoOutbox() {
        SpanContext spanContext = SpanContext.create(
                TRACE_ID,
                SPAN_ID,
                TraceFlags.getSampled(),
                TraceState.getDefault()
        );
        Context traced = Context.root().with(Span.wrap(spanContext));

        StationStatusChangedEvent event = new StationStatusChangedEvent(
                UUID.randomUUID(),
                "STATION-TRACE-1",
                "OFFLINE",
                "ONLINE",
                Instant.parse("2026-12-02T04:00:00Z"),
                "org-trace",
                1L
        );

        try (Scope ignored = traced.makeCurrent()) {
            writer.save(event, Instant.parse("2026-12-02T04:00:01Z"));
        }

        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxEventRepository).save(captor.capture());

        OutboxEventEntity saved = captor.getValue();
        assertThat(saved.getTraceContext())
                .as("outbox must persist W3C carrier JSON when a span is current")
                .isNotBlank()
                .contains("traceparent")
                .contains(TRACE_ID)
                .contains(SPAN_ID)
                .doesNotContain("Bearer ")
                .doesNotContain("password");
    }

    @Test
    void leavesTraceContextNullWhenNoActiveSpan() {
        StationStatusChangedEvent event = new StationStatusChangedEvent(
                UUID.randomUUID(),
                "STATION-TRACE-2",
                "ONLINE",
                "OFFLINE",
                Instant.parse("2026-12-02T04:00:00Z"),
                1L
        );

        writer.save(event, Instant.parse("2026-12-02T04:00:01Z"));

        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxEventRepository).save(captor.capture());
        assertThat(captor.getValue().getTraceContext()).isNull();
    }
}
