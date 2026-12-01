package com.voltgrid.station.application.ocpi;

import com.voltgrid.station.domain.ocpi.OcpiActivationMode;
import com.voltgrid.station.domain.ocpi.OcpiCredentialHandshake;
import com.voltgrid.station.domain.ocpi.OcpiCredentialStatus;
import com.voltgrid.station.domain.ocpi.OcpiRole;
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
 * INT-01 OCPI readiness foundation.
 * {@link OcpiActivationMode#DISABLED} — version/credentials sandbox only; no live partner sync.
 * Target protocol 2.3 with optional 2.2.1 compatibility flag for partner negotiation records.
 */
@Service
public class OcpiReadinessService {

    public static final OcpiActivationMode ACTIVATION_MODE = OcpiActivationMode.DISABLED;
    public static final String TARGET_VERSION = "2.3";
    public static final String COMPAT_VERSION = "2.2.1";
    public static final Set<String> ADVERTISED_MODULES = Set.of(
            "credentials",
            "versions",
            "locations",
            "tariffs",
            "tokens",
            "sessions",
            "cdrs",
            "commands"
    );

    private final OcpiStore store;
    private final Clock clock;

    public OcpiReadinessService(OcpiStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public OcpiActivationMode activationMode() {
        return ACTIVATION_MODE;
    }

    public OcpiCredentialHandshake negotiateSandboxCredentials(
            String organizationId,
            OcpiRole role,
            String partnerPartyId,
            String tokenAMaterial,
            boolean request221Compatibility,
            boolean acceptVersionsEndpoint
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(partnerPartyId, "partnerPartyId");
        requireNonBlank(tokenAMaterial, "tokenAMaterial");
        Objects.requireNonNull(role, "role");

        Instant now = clock.instant();
        if (!acceptVersionsEndpoint) {
            return store.save(new OcpiCredentialHandshake(
                    newId(),
                    organizationId.trim(),
                    role,
                    partnerPartyId.trim(),
                    TARGET_VERSION,
                    request221Compatibility,
                    sha256Hex(tokenAMaterial),
                    null,
                    ADVERTISED_MODULES,
                    Set.of(),
                    OcpiCredentialStatus.REJECTED,
                    false,
                    "Versions endpoint not accepted; sandbox negotiation rejected; live sync DISABLED",
                    1,
                    now,
                    now
            ));
        }

        String note = request221Compatibility
                ? "Sandbox negotiated toward " + TARGET_VERSION + " with " + COMPAT_VERSION
                + " compatibility requested; modules advertised only; live sync DISABLED"
                : "Sandbox negotiated toward " + TARGET_VERSION
                + "; modules advertised only; live sync DISABLED";

        return store.save(new OcpiCredentialHandshake(
                newId(),
                organizationId.trim(),
                role,
                partnerPartyId.trim(),
                TARGET_VERSION,
                request221Compatibility,
                sha256Hex(tokenAMaterial),
                null,
                ADVERTISED_MODULES,
                Set.of(),
                OcpiCredentialStatus.SANDBOX_NEGOTIATED,
                false,
                note,
                1,
                now,
                now
        ));
    }

    public void enableLiveModuleSync(String handshakeId, String module) {
        if (ACTIVATION_MODE == OcpiActivationMode.DISABLED) {
            throw new IllegalStateException(
                    "OCPI activation is DISABLED; sandbox credentials/version negotiation only"
            );
        }
        throw new UnsupportedOperationException("live module sync not implemented");
    }

    public boolean maySyncLivePartnerData() {
        return false;
    }

    static String sha256Hex(String material) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(material.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().withLowerCase().formatHex(hash);
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 unavailable", error);
        }
    }

    private static String newId() {
        return "ocpi_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
