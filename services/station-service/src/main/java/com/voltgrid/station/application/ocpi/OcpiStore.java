package com.voltgrid.station.application.ocpi;

import com.voltgrid.station.domain.ocpi.OcpiCredentialHandshake;

import java.util.List;
import java.util.Optional;

public interface OcpiStore {

    OcpiCredentialHandshake save(OcpiCredentialHandshake handshake);

    Optional<OcpiCredentialHandshake> findById(String id);

    List<OcpiCredentialHandshake> listByOrganization(String organizationId);
}
