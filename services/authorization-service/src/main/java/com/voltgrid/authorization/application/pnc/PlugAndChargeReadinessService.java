package com.voltgrid.authorization.application.pnc;

import com.voltgrid.authorization.domain.pnc.PlugAndChargeActivationMode;
import com.voltgrid.authorization.domain.pnc.PlugAndChargeCertificateKind;
import com.voltgrid.authorization.domain.pnc.PlugAndChargeCertificateRecord;
import com.voltgrid.authorization.domain.pnc.PlugAndChargeCertificateStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * INT-04 Plug & Charge readiness foundation.
 * {@link PlugAndChargeActivationMode#DISABLED} — sandbox certificate model only; no production activation or cert issuance claim.
 */
@Service
public class PlugAndChargeReadinessService {

    public static final PlugAndChargeActivationMode ACTIVATION_MODE = PlugAndChargeActivationMode.DISABLED;

    private final PlugAndChargeStore store;
    private final Clock clock;
    private final Set<String> trustedIssuerFingerprints;

    public PlugAndChargeReadinessService(PlugAndChargeStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
        this.trustedIssuerFingerprints = Set.of(
                sha256Hex("voltgrid-sandbox-v2g-root"),
                sha256Hex("voltgrid-sandbox-oem-ca")
        );
    }

    public PlugAndChargeActivationMode activationMode() {
        return ACTIVATION_MODE;
    }

    public PlugAndChargeCertificateRecord registerSandboxCertificate(
            String organizationId,
            PlugAndChargeCertificateKind kind,
            String subjectIdentity,
            String certificateMaterialForFingerprint,
            String issuerFingerprintSha256,
            Instant notBefore,
            Instant notAfter,
            boolean chainLinksToIssuer,
            boolean markedRevoked,
            String expectedSubjectIdentity
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(subjectIdentity, "subjectIdentity");
        requireNonBlank(certificateMaterialForFingerprint, "certificateMaterialForFingerprint");
        requireNonBlank(issuerFingerprintSha256, "issuerFingerprintSha256");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(notBefore, "notBefore");
        Objects.requireNonNull(notAfter, "notAfter");
        Objects.requireNonNull(expectedSubjectIdentity, "expectedSubjectIdentity");

        Instant now = clock.instant();
        String fingerprint = sha256Hex(certificateMaterialForFingerprint);
        if (store.findByFingerprint(fingerprint).isPresent()) {
            throw new IllegalArgumentException("certificate fingerprint already registered");
        }

        boolean wrongIdentity = !subjectIdentity.trim().equals(expectedSubjectIdentity.trim());
        boolean issuerTrusted = trustedIssuerFingerprints.contains(issuerFingerprintSha256.toLowerCase());
        boolean expired = !now.isBefore(notAfter);
        boolean notYetValid = now.isBefore(notBefore);

        PlugAndChargeCertificateStatus status;
        String note;
        boolean chainValid = chainLinksToIssuer && issuerTrusted && !wrongIdentity;

        if (markedRevoked) {
            status = PlugAndChargeCertificateStatus.REVOKED;
            note = "Certificate marked revoked — sandbox reject; production activation blocked";
            chainValid = false;
        } else if (wrongIdentity) {
            status = PlugAndChargeCertificateStatus.REJECTED;
            note = "Subject identity does not match expected contract/device identity";
            chainValid = false;
        } else if (!issuerTrusted || !chainLinksToIssuer) {
            status = PlugAndChargeCertificateStatus.REJECTED;
            note = "Certificate chain or issuer not in sandbox trust store";
        } else if (expired) {
            status = PlugAndChargeCertificateStatus.EXPIRED;
            note = "Certificate notAfter is in the past";
            chainValid = false;
        } else if (notYetValid) {
            status = PlugAndChargeCertificateStatus.PENDING_VERIFICATION;
            note = "Certificate notYetValid; pending notBefore";
            chainValid = false;
        } else {
            status = PlugAndChargeCertificateStatus.VERIFIED_SANDBOX;
            note = "Sandbox chain/expiry/identity verified; production activation remains DISABLED";
        }

        return store.save(new PlugAndChargeCertificateRecord(
                newId(),
                organizationId.trim(),
                kind,
                subjectIdentity.trim(),
                fingerprint,
                issuerFingerprintSha256.toLowerCase(),
                notBefore,
                notAfter,
                status,
                chainValid,
                markedRevoked,
                false,
                note,
                1,
                now,
                now
        ));
    }

    public PlugAndChargeCertificateRecord rotateSandboxCertificate(
            String existingId,
            String newCertificateMaterialForFingerprint,
            Instant notBefore,
            Instant notAfter
    ) {
        PlugAndChargeCertificateRecord current = store.findById(existingId)
                .orElseThrow(() -> new IllegalArgumentException("Certificate not found"));
        Instant now = clock.instant();
        store.save(new PlugAndChargeCertificateRecord(
                current.id(), current.organizationId(), current.kind(), current.subjectIdentity(),
                current.fingerprintSha256(), current.issuerFingerprintSha256(),
                current.notBefore(), current.notAfter(),
                PlugAndChargeCertificateStatus.ROTATED,
                current.chainValid(), current.revoked(), false,
                current.verificationNote() + " [rotated]",
                current.version(), current.createdAt(), now
        ));

        return registerSandboxCertificate(
                current.organizationId(),
                current.kind(),
                current.subjectIdentity(),
                newCertificateMaterialForFingerprint,
                current.issuerFingerprintSha256(),
                notBefore,
                notAfter,
                true,
                false,
                current.subjectIdentity()
        );
    }

    public void activateProduction(String certificateId) {
        if (ACTIVATION_MODE == PlugAndChargeActivationMode.DISABLED) {
            throw new IllegalStateException(
                    "Plug & Charge activation is DISABLED until verified PKI/hardware partners approve"
            );
        }
        throw new UnsupportedOperationException("activation not implemented");
    }

    public boolean mayIssueProductionCertificates() {
        return false;
    }

    public boolean mayAuthorizeLivePlugAndChargeSession(PlugAndChargeCertificateRecord record) {
        return false;
    }

    public String sandboxIssuerFingerprint(String label) {
        return sha256Hex(label);
    }

    static String sha256Hex(String material) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(material.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 unavailable", error);
        }
    }

    private static String newId() {
        return "pnc_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
