package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.gateway.LicensedGatewayStore;
import com.voltgrid.station.domain.gateway.GatewayIntentStatus;
import com.voltgrid.station.domain.gateway.GatewayPaymentOption;
import com.voltgrid.station.domain.gateway.LicensedGatewayPaymentIntent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Durable PAY-02 sandbox intent store on Flyway V56.
 * {@code live_capture_authorized} remains false; no PAN/CVV columns.
 */
@Component
public class JpaLicensedGatewayStore implements LicensedGatewayStore {

    private final LicensedGatewayPaymentIntentJpaRepository repository;

    public JpaLicensedGatewayStore(LicensedGatewayPaymentIntentJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public LicensedGatewayPaymentIntent save(LicensedGatewayPaymentIntent intent) {
        Optional<LicensedGatewayPaymentIntentEntity> existing = repository.findById(intent.id());
        if (existing.isPresent()) {
            LicensedGatewayPaymentIntentEntity entity = existing.get();
            entity.replaceFrom(
                    intent.status().name(),
                    intent.providerReference(),
                    intent.callbackNonce(),
                    intent.version(),
                    intent.updatedAt()
            );
            repository.saveAndFlush(entity);
            return intent;
        }
        repository.saveAndFlush(fromDomain(intent));
        return intent;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LicensedGatewayPaymentIntent> findById(String id) {
        return repository.findById(id).map(JpaLicensedGatewayStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LicensedGatewayPaymentIntent> findByIdempotencyKey(String organizationId, String idempotencyKey) {
        return repository.findByOrganizationIdAndIdempotencyKey(organizationId, idempotencyKey)
                .map(JpaLicensedGatewayStore::toDomain);
    }

    private static LicensedGatewayPaymentIntent toDomain(LicensedGatewayPaymentIntentEntity entity) {
        return new LicensedGatewayPaymentIntent(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getIdempotencyKey(),
                entity.getSessionOrOrderId(),
                GatewayPaymentOption.valueOf(entity.getPaymentOption()),
                entity.getAmountLkr(),
                entity.getCurrencyCode(),
                entity.getExpiresAt(),
                GatewayIntentStatus.valueOf(entity.getStatus()),
                entity.getProviderReference(),
                entity.getCallbackNonce(),
                entity.isLiveCaptureAuthorized(),
                entity.getDisclosureNote(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static LicensedGatewayPaymentIntentEntity fromDomain(LicensedGatewayPaymentIntent intent) {
        return new LicensedGatewayPaymentIntentEntity(
                intent.id(),
                intent.organizationId(),
                intent.idempotencyKey(),
                intent.sessionOrOrderId(),
                intent.paymentOption().name(),
                intent.amountLkr(),
                intent.currencyCode(),
                intent.expiresAt(),
                intent.status().name(),
                intent.providerReference(),
                intent.callbackNonce(),
                intent.liveCaptureAuthorized(),
                intent.disclosureNote(),
                intent.version(),
                intent.createdAt(),
                intent.updatedAt()
        );
    }
}
