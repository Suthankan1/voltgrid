package com.voltgrid.authorization.application.pnc;

import com.voltgrid.authorization.domain.pnc.PlugAndChargeActivationMode;
import com.voltgrid.authorization.domain.pnc.PlugAndChargeCertificateKind;
import com.voltgrid.authorization.domain.pnc.PlugAndChargeCertificateStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlugAndChargeReadinessServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private PlugAndChargeReadinessService service;

    @BeforeEach
    void setUp() {
        service = new PlugAndChargeReadinessService(new InMemoryPlugAndChargeStore(), CLOCK);
    }

    @Test
    void activationDisabledAndSandboxVerificationCoversFailureModes() {
        assertThat(service.activationMode()).isEqualTo(PlugAndChargeActivationMode.DISABLED);
        assertThat(service.mayIssueProductionCertificates()).isFalse();

        String issuer = service.sandboxIssuerFingerprint("voltgrid-sandbox-oem-ca");

        var verified = service.registerSandboxCertificate(
                "org-a",
                PlugAndChargeCertificateKind.CONTRACT,
                "emaid:ORG*ABC",
                "leaf-material-ok",
                issuer,
                NOW.minusSeconds(60),
                NOW.plusSeconds(3600),
                true,
                false,
                "emaid:ORG*ABC"
        );
        assertThat(verified.status()).isEqualTo(PlugAndChargeCertificateStatus.VERIFIED_SANDBOX);
        assertThat(verified.productionActivated()).isFalse();
        assertThat(service.mayAuthorizeLivePlugAndChargeSession(verified)).isFalse();

        var wrongIdentity = service.registerSandboxCertificate(
                "org-a", PlugAndChargeCertificateKind.DEVICE, "evse-1", "leaf-wrong",
                issuer, NOW.minusSeconds(60), NOW.plusSeconds(3600), true, false, "evse-2"
        );
        assertThat(wrongIdentity.status()).isEqualTo(PlugAndChargeCertificateStatus.REJECTED);

        var expired = service.registerSandboxCertificate(
                "org-a", PlugAndChargeCertificateKind.CONTRACT, "emaid:ORG*EXP", "leaf-expired",
                issuer, NOW.minusSeconds(7200), NOW.minusSeconds(60), true, false, "emaid:ORG*EXP"
        );
        assertThat(expired.status()).isEqualTo(PlugAndChargeCertificateStatus.EXPIRED);

        var revoked = service.registerSandboxCertificate(
                "org-a", PlugAndChargeCertificateKind.CONTRACT, "emaid:ORG*REV", "leaf-revoked",
                issuer, NOW.minusSeconds(60), NOW.plusSeconds(3600), true, true, "emaid:ORG*REV"
        );
        assertThat(revoked.status()).isEqualTo(PlugAndChargeCertificateStatus.REVOKED);

        var untrusted = service.registerSandboxCertificate(
                "org-a", PlugAndChargeCertificateKind.DEVICE, "evse-9", "leaf-untrusted",
                PlugAndChargeReadinessService.sha256Hex("unknown-ca"),
                NOW.minusSeconds(60), NOW.plusSeconds(3600), true, false, "evse-9"
        );
        assertThat(untrusted.status()).isEqualTo(PlugAndChargeCertificateStatus.REJECTED);

        var rotated = service.rotateSandboxCertificate(
                verified.id(), "leaf-material-rotated",
                NOW.minusSeconds(10), NOW.plusSeconds(7200)
        );
        assertThat(rotated.status()).isEqualTo(PlugAndChargeCertificateStatus.VERIFIED_SANDBOX);
        assertThat(rotated.fingerprintSha256()).isNotEqualTo(verified.fingerprintSha256());

        assertThatThrownBy(() -> service.activateProduction(rotated.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
