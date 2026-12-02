package com.voltgrid.station.api.graphql;

public record NegotiateSandboxOcpiCredentialsInput(
        String organizationId,
        String role,
        String partnerPartyId,
        String tokenAMaterial,
        Boolean request221Compatibility,
        Boolean acceptVersionsEndpoint
) {
}
