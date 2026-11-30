package com.voltgrid.station.application;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommandDispatchSealerTests {

    private final CommandDispatchSealer sealer = new CommandDispatchSealer("production-command-dispatch-key-material");

    @Test
    void sealsWirePayloadWithoutEmbeddingTheToken() {
        String token = "RFID-SECRET-VALUE";
        String wire = "{\"idToken\":{\"idToken\":\"" + token + "\",\"type\":\"ISO14443\"}}";

        String sealed = sealer.seal(wire);

        assertThat(sealed).startsWith("v1:");
        assertThat(sealed).doesNotContain(token);
        assertThat(sealer.open(sealed)).isEqualTo(wire);
        assertThat(sealer.fingerprint(token)).doesNotContain(token);
        assertThat(sealer.sameFingerprint(sealer.fingerprint(token), sealer.fingerprint(token))).isTrue();
        assertThat(sealer.sameFingerprint(sealer.fingerprint(token), sealer.fingerprint("OTHER"))).isFalse();
    }

    @Test
    void rejectsTamperedCiphertext() {
        String sealed = sealer.seal("{\"transactionId\":\"tx-1\"}");
        String tampered = sealed.substring(0, sealed.length() - 2) + "AA";

        assertThatThrownBy(() -> sealer.open(tampered))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("invalid");
    }
}
