package com.voltgrid.station.application;

public record IssuedAuthorizationTokenView(
        String tokenId,
        String organizationId,
        String tokenSuffix,
        String keyVersion
) {
}
