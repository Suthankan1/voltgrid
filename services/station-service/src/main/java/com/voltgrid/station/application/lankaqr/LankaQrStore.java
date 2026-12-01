package com.voltgrid.station.application.lankaqr;

import com.voltgrid.station.domain.lankaqr.LankaQrPaymentIntent;

import java.util.Optional;

public interface LankaQrStore {

    LankaQrPaymentIntent save(LankaQrPaymentIntent intent);

    Optional<LankaQrPaymentIntent> findById(String id);

    Optional<LankaQrPaymentIntent> findByOrderReference(String organizationId, String orderReference);
}
