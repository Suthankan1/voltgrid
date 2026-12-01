package com.voltgrid.station.application.gateway;

import com.voltgrid.station.domain.gateway.LicensedGatewayPaymentIntent;

import java.util.Optional;

public interface LicensedGatewayStore {

    LicensedGatewayPaymentIntent save(LicensedGatewayPaymentIntent intent);

    Optional<LicensedGatewayPaymentIntent> findById(String id);

    Optional<LicensedGatewayPaymentIntent> findByIdempotencyKey(String organizationId, String idempotencyKey);
}
