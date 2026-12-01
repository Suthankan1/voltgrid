package com.voltgrid.authorization.application.pnc;

import com.voltgrid.authorization.domain.pnc.PlugAndChargeCertificateRecord;

import java.util.List;
import java.util.Optional;

public interface PlugAndChargeStore {

    PlugAndChargeCertificateRecord save(PlugAndChargeCertificateRecord record);

    Optional<PlugAndChargeCertificateRecord> findById(String id);

    Optional<PlugAndChargeCertificateRecord> findByFingerprint(String fingerprintSha256);

    List<PlugAndChargeCertificateRecord> listByOrganization(String organizationId);
}
