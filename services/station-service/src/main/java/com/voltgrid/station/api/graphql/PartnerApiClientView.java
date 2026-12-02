package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.partner.PartnerApiClient;
import com.voltgrid.station.domain.partner.PartnerClientStatus;

import java.util.List;

public record PartnerApiClientView(
        String id,
        String organizationId,
        String clientKeyId,
        String keyFingerprintSha256,
        List<String> scopes,
        int quotaPerMinute,
        PartnerClientStatus status,
        boolean liveTrafficAuthorized,
        String note,
        int version,
        String createdAt,
        String updatedAt
) {
    public static PartnerApiClientView from(PartnerApiClient client) {
        return new PartnerApiClientView(
                client.id(),
                client.organizationId(),
                client.clientKeyId(),
                client.keyFingerprintSha256(),
                List.copyOf(client.scopes()),
                client.quotaPerMinute(),
                client.status(),
                client.liveTrafficAuthorized(),
                client.note(),
                client.version(),
                client.createdAt().toString(),
                client.updatedAt().toString()
        );
    }
}
