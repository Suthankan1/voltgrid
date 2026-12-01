package com.voltgrid.station.application.ocpi;

import com.voltgrid.station.domain.ocpi.OcpiCredentialHandshake;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Unit-test double; production uses {@code JpaOcpiStore}. */
public class InMemoryOcpiStore implements OcpiStore {

    private final Map<String, OcpiCredentialHandshake> byId = new ConcurrentHashMap<>();

    @Override
    public OcpiCredentialHandshake save(OcpiCredentialHandshake handshake) {
        byId.put(handshake.id(), handshake);
        return handshake;
    }

    @Override
    public Optional<OcpiCredentialHandshake> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public List<OcpiCredentialHandshake> listByOrganization(String organizationId) {
        List<OcpiCredentialHandshake> result = new ArrayList<>();
        for (OcpiCredentialHandshake handshake : byId.values()) {
            if (handshake.organizationId().equals(organizationId)) {
                result.add(handshake);
            }
        }
        result.sort(Comparator.comparing(OcpiCredentialHandshake::createdAt));
        return result;
    }
}
