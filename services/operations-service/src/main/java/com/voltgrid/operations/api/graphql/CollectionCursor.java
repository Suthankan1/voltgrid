package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.application.OperationsCollectionBounds;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

final class CollectionCursor {
    enum Field {
        TICKET("operational-ticket", "Ticket"),
        NOTIFICATION_OUTBOX("notification-outbox", "Notification outbox"),
        MAINTENANCE_ALERT("maintenance-alert", "Maintenance alert"),
        SLA_METRIC("sla-metric", "SLA metric"),
        FRAUD_RISK_QUEUE("fraud-risk-queue", "Fraud risk queue");

        final String domain;
        final String label;

        Field(String domain, String label) {
            this.domain = domain;
            this.label = label;
        }
    }

    record PageInfo(boolean hasNextPage, String endCursor) {}
    record Page<T>(List<T> nodes, PageInfo pageInfo) {}

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final String ALGORITHM = "HmacSHA256";
    private final SecretKeySpec key;
    private final Field field;

    CollectionCursor(Field field, String encodedKey) {
        this.field = field;
        if (encodedKey.isBlank()) {
            key = null;
            return;
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(encodedKey);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Operations cursor key must be 32 bytes encoded as Base64");
        }
        if (bytes.length != 32) {
            throw new IllegalStateException("Operations cursor key must be 32 bytes encoded as Base64");
        }
        key = new SecretKeySpec(bytes, ALGORITHM);
    }

    <T, V> Page<V> page(String organization, int first, String after,
                        BiFunction<CollectionPosition, Integer, List<T>> load,
                        Function<T, CollectionPosition> positionOf, Function<T, V> view) {
        if (first < 1 || first > OperationsCollectionBounds.MAX_LIST_ROWS) {
            throw new IllegalArgumentException(field.label + " page size must be between 1 and "
                    + OperationsCollectionBounds.MAX_LIST_ROWS);
        }
        if (key == null) throw new Unconfigured(field);
        List<T> rows = load.apply(decode(organization, after), first + 1);
        boolean hasNext = rows.size() > first;
        List<T> page = hasNext ? rows.subList(0, first) : rows;
        String end = page.isEmpty() ? null : encode(organization, positionOf.apply(page.getLast()));
        return new Page<>(page.stream().map(view).toList(), new PageInfo(hasNext, end));
    }

    private CollectionPosition decode(String organization, String cursor) {
        if (cursor == null) return null;
        if (cursor.length() > 512) throw invalidCursor();
        int separator = cursor.indexOf('.');
        if (separator < 1) throw invalidCursor();
        String payload = cursor.substring(0, separator);
        String signature = cursor.substring(separator + 1);
        if (!MessageDigest.isEqual(tag(organization, payload).getBytes(StandardCharsets.US_ASCII),
                signature.getBytes(StandardCharsets.UTF_8))) {
            throw invalidCursor();
        }
        // Only this encoder creates authenticated payloads. The first newline separates
        // the timestamp from the complete row ID, including any punctuation in the ID.
        String decoded = new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8);
        int newline = decoded.indexOf('\n');
        return new CollectionPosition(Instant.parse(decoded.substring(0, newline)), decoded.substring(newline + 1));
    }

    private String encode(String organization, CollectionPosition position) {
        String value = position.timestamp() + "\n" + position.id();
        String payload = ENCODER.encodeToString(value.getBytes(StandardCharsets.UTF_8));
        return payload + "." + tag(organization, payload);
    }

    private String tag(String organization, String payload) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            mac.update((field.domain + ":v1\0").getBytes(StandardCharsets.UTF_8));
            mac.update(organization.getBytes(StandardCharsets.UTF_8));
            mac.update((byte) 0);
            return ENCODER.encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Operations cursor signing unavailable", ex);
        }
    }

    private IllegalArgumentException invalidCursor() {
        return new IllegalArgumentException("Invalid " + field.domain.replace('-', ' ') + " cursor");
    }

    static final class Unconfigured extends IllegalStateException {
        final Field field;

        Unconfigured(Field field) {
            super(field.label + " pagination requires a configured Operations cursor signing key");
            this.field = field;
        }
    }
}
