package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.lankaqr.LankaQrStore;
import com.voltgrid.station.domain.lankaqr.LankaQrIntentStatus;
import com.voltgrid.station.domain.lankaqr.LankaQrPaymentIntent;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Durable PAY-03 LANKAQR store on Flyway V54 {@code lankaqr_payment_intents}.
 * Live acquirer capture remains {@code LankaQrCaptureMode.DISABLED}.
 */
@Component
public class JpaLankaQrStore implements LankaQrStore {

    private final LankaQrPaymentIntentJpaRepository repository;

    public JpaLankaQrStore(LankaQrPaymentIntentJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public LankaQrPaymentIntent save(LankaQrPaymentIntent intent) {
        Optional<LankaQrPaymentIntentEntity> existing = repository.findById(intent.id());
        try {
            if (existing.isPresent()) {
                LankaQrPaymentIntentEntity entity = existing.get();
                entity.replaceMutableState(
                        intent.sessionOrOrderId(),
                        intent.amountLkr(),
                        intent.expiresAt(),
                        intent.status().name(),
                        intent.liveCaptureAuthorized(),
                        intent.disclosureNote(),
                        intent.version(),
                        intent.updatedAt()
                );
                return toDomain(repository.saveAndFlush(entity));
            }
            return toDomain(repository.saveAndFlush(fromDomain(intent)));
        } catch (DataIntegrityViolationException conflict) {
            throw new IllegalArgumentException(
                    "LANKAQR order_reference already exists for organization",
                    conflict
            );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LankaQrPaymentIntent> findById(String id) {
        return repository.findById(id).map(JpaLankaQrStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LankaQrPaymentIntent> findByOrderReference(String organizationId, String orderReference) {
        return repository.findByOrganizationIdAndOrderReference(organizationId, orderReference)
                .map(JpaLankaQrStore::toDomain);
    }

    private static LankaQrPaymentIntent toDomain(LankaQrPaymentIntentEntity entity) {
        return new LankaQrPaymentIntent(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getOrderReference(),
                entity.getSessionOrOrderId(),
                entity.getAmountLkr(),
                entity.getExpiresAt(),
                LankaQrIntentStatus.valueOf(entity.getStatus()),
                entity.isLiveCaptureAuthorized(),
                entity.getDisclosureNote(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static LankaQrPaymentIntentEntity fromDomain(LankaQrPaymentIntent intent) {
        return new LankaQrPaymentIntentEntity(
                intent.id(),
                intent.organizationId(),
                intent.orderReference(),
                intent.sessionOrOrderId(),
                intent.amountLkr(),
                intent.expiresAt(),
                intent.status().name(),
                intent.liveCaptureAuthorized(),
                intent.disclosureNote(),
                intent.version(),
                intent.createdAt(),
                intent.updatedAt()
        );
    }
}
