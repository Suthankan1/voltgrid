package com.voltgrid.station.application.gateway;

import com.voltgrid.station.domain.gateway.LicensedGatewayPaymentIntent;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test store only. Production wiring uses
 * {@link com.voltgrid.station.infrastructure.persistence.jpa.JpaLicensedGatewayStore}.
 */
public class InMemoryLicensedGatewayStore implements LicensedGatewayStore {

    private final Map<String, LicensedGatewayPaymentIntent> byId = new ConcurrentHashMap<>();

    @Override
    public LicensedGatewayPaymentIntent save(LicensedGatewayPaymentIntent intent) {
        byId.put(intent.id(), intent);
        return intent;
    }

    @Override
    public Optional<LicensedGatewayPaymentIntent> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<LicensedGatewayPaymentIntent> findByIdempotencyKey(String organizationId, String idempotencyKey) {
        return byId.values().stream()
                .filter(i -> i.organizationId().equals(organizationId) && i.idempotencyKey().equals(idempotencyKey))
                .findFirst();
    }
}
