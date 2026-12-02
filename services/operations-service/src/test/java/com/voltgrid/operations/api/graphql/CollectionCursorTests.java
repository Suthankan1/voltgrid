package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.CollectionPosition;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

class CollectionCursorTests {
    @Test
    void ticketV1HandlesSurviveTheAdditionOfAnOutboxDomain() {
        // Ticket-v1 wire fixture signed with a synthetic all-zero 32-byte key.
        String cursor = "MjAyNi0wMS0wMlQwMDowMDowMC4wMDAwMDFaCnRpY2tldC0wMQ"
                + ".uU1nMqwnZhH50GR11Owfpb2L7j6Efrtn7_6f6Qoh-U8";
        var codec = new CollectionCursor(CollectionCursor.Field.TICKET, Base64.getEncoder().encodeToString(new byte[32]));
        var expected = new CollectionPosition(Instant.parse("2026-01-02T00:00:00.000001Z"), "ticket-01");
        var page = codec.page("legacy-tenant", 1, cursor, (position, limit) -> {
            assertThat(position).isEqualTo(expected);
            return List.of(expected);
        }, Function.identity(), CollectionPosition::id);
        assertThat(page.pageInfo().endCursor()).isEqualTo(cursor);
    }
}
