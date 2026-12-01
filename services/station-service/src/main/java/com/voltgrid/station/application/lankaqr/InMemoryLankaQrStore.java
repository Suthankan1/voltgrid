package com.voltgrid.station.application.lankaqr;

import com.voltgrid.station.domain.lankaqr.LankaQrPaymentIntent;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryLankaQrStore implements LankaQrStore {

    private final Map<String, LankaQrPaymentIntent> byId = new ConcurrentHashMap<>();

    @Override
    public LankaQrPaymentIntent save(LankaQrPaymentIntent intent) {
        byId.put(intent.id(), intent);
        return intent;
    }

    @Override
    public Optional<LankaQrPaymentIntent> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<LankaQrPaymentIntent> findByOrderReference(String organizationId, String orderReference) {
        return byId.values().stream()
                .filter(i -> i.organizationId().equals(organizationId) && i.orderReference().equals(orderReference))
                .findFirst();
    }
}
