package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.IssuedAuthorizationTokenView;

public record IssuedAuthorizationToken(
        String tokenId,
        String organizationId,
        String tokenSuffix,
        String keyVersion
) {
    public static IssuedAuthorizationToken from(IssuedAuthorizationTokenView issued) {
        return new IssuedAuthorizationToken(
                issued.tokenId(),
                issued.organizationId(),
                issued.tokenSuffix() == null ? "" : issued.tokenSuffix(),
                issued.keyVersion() == null ? "" : issued.keyVersion()
        );
    }
}
