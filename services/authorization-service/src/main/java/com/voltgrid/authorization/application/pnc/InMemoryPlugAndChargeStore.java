package com.voltgrid.authorization.application.pnc;

import com.voltgrid.authorization.domain.pnc.PlugAndChargeCertificateRecord;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Unit-test double; production uses {@code JpaPlugAndChargeStore}. */
public class InMemoryPlugAndChargeStore implements PlugAndChargeStore {

    private final Map<String, PlugAndChargeCertificateRecord> byId = new ConcurrentHashMap<>();

    @Override
    public PlugAndChargeCertificateRecord save(PlugAndChargeCertificateRecord record) {
        byId.put(record.id(), record);
        return record;
    }

    @Override
    public Optional<PlugAndChargeCertificateRecord> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<PlugAndChargeCertificateRecord> findByFingerprint(String fingerprintSha256) {
        return byId.values().stream()
                .filter(r -> r.fingerprintSha256().equals(fingerprintSha256))
                .findFirst();
    }

    @Override
    public List<PlugAndChargeCertificateRecord> listByOrganization(String organizationId) {
        List<PlugAndChargeCertificateRecord> result = new ArrayList<>();
        for (PlugAndChargeCertificateRecord record : byId.values()) {
            if (record.organizationId().equals(organizationId)) {
                result.add(record);
            }
        }
        result.sort(Comparator.comparing(PlugAndChargeCertificateRecord::createdAt));
        return result;
    }
}
