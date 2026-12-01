package com.voltgrid.authorization.application.token;

import java.util.UUID;

public record IssuedAuthorizationToken(
        UUID tokenId,
        String organizationId,
        String tokenSuffix,
        String keyVersion
) {
}
