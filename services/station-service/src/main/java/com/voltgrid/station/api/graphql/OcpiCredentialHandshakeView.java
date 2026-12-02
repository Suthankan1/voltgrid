package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.ocpi.OcpiCredentialHandshake;
import com.voltgrid.station.domain.ocpi.OcpiCredentialStatus;
import com.voltgrid.station.domain.ocpi.OcpiRole;

import java.util.List;

public record OcpiCredentialHandshakeView(
        String id,
        String organizationId,
        OcpiRole role,
        String partnerPartyId,
        String targetVersion,
        boolean compat221Requested,
        String tokenAFingerprintSha256,
        String tokenCFingerprintSha256,
        List<String> modulesAdvertised,
        List<String> modulesLiveEnabled,
        OcpiCredentialStatus status,
        boolean liveSyncAuthorized,
        String note,
        int version,
        String createdAt,
        String updatedAt
) {
    public static OcpiCredentialHandshakeView from(OcpiCredentialHandshake handshake) {
        return new OcpiCredentialHandshakeView(
                handshake.id(),
                handshake.organizationId(),
                handshake.role(),
                handshake.partnerPartyId(),
                handshake.targetVersion(),
                handshake.compat221Requested(),
                handshake.tokenAFingerprintSha256(),
                handshake.tokenCFingerprintSha256(),
                List.copyOf(handshake.modulesAdvertised()),
                List.copyOf(handshake.modulesLiveEnabled()),
                handshake.status(),
                handshake.liveSyncAuthorized(),
                handshake.note(),
                handshake.version(),
                handshake.createdAt().toString(),
                handshake.updatedAt().toString()
        );
    }
}
