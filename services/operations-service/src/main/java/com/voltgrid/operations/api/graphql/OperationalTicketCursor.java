package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.ticket.OperationalTicketStore.Position;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

final class OperationalTicketCursor {
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final String ALGORITHM = "HmacSHA256";
    private final SecretKeySpec key;

    OperationalTicketCursor(String encodedKey) {
        if (encodedKey.isBlank()) {
            key = null;
            return;
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(encodedKey);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Operational ticket cursor key must be 32 bytes encoded as Base64");
        }
        if (bytes.length != 32) {
            throw new IllegalStateException("Operational ticket cursor key must be 32 bytes encoded as Base64");
        }
        key = new SecretKeySpec(bytes, ALGORITHM);
    }

    Position decode(String organization, String cursor) {
        if (key == null) throw new Unconfigured();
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
        // the timestamp from the complete ticket ID, including any punctuation in the ID.
        String decoded = new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8);
        int newline = decoded.indexOf('\n');
        return new Position(Instant.parse(decoded.substring(0, newline)), decoded.substring(newline + 1));
    }

    String encode(String organization, Position position) {
        String value = position.updatedAt() + "\n" + position.id();
        String payload = ENCODER.encodeToString(value.getBytes(StandardCharsets.UTF_8));
        return payload + "." + tag(organization, payload);
    }

    private String tag(String organization, String payload) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            mac.update("operational-ticket:v1\0".getBytes(StandardCharsets.UTF_8));
            mac.update(organization.getBytes(StandardCharsets.UTF_8));
            mac.update((byte) 0);
            return ENCODER.encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Operational ticket cursor signing unavailable", ex);
        }
    }

    private static IllegalArgumentException invalidCursor() {
        return new IllegalArgumentException("Invalid operational ticket cursor");
    }

    static final class Unconfigured extends IllegalStateException {}
}
