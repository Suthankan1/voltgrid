package com.voltgrid.authorization.infrastructure.persistence;

import com.voltgrid.authorization.application.pnc.PlugAndChargeStore;
import com.voltgrid.authorization.domain.pnc.PlugAndChargeCertificateKind;
import com.voltgrid.authorization.domain.pnc.PlugAndChargeCertificateRecord;
import com.voltgrid.authorization.domain.pnc.PlugAndChargeCertificateStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable INT-04 Plug & Charge store on Flyway V4 {@code plug_and_charge_certificates}.
 * Production activation remains {@code PlugAndChargeActivationMode.DISABLED}.
 */
@Component
public class JpaPlugAndChargeStore implements PlugAndChargeStore {

    private final PlugAndChargeCertificateJpaRepository repository;

    public JpaPlugAndChargeStore(PlugAndChargeCertificateJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public PlugAndChargeCertificateRecord save(PlugAndChargeCertificateRecord record) {
        Optional<PlugAndChargeCertificateEntity> existing = repository.findById(record.id());
        try {
            if (existing.isPresent()) {
                PlugAndChargeCertificateEntity entity = existing.get();
                entity.replaceMutableState(
                        record.status().name(),
                        record.chainValid(),
                        record.revoked(),
                        record.productionActivated(),
                        record.verificationNote(),
                        record.version(),
                        record.updatedAt()
                );
                return toDomain(repository.saveAndFlush(entity));
            }
            return toDomain(repository.saveAndFlush(fromDomain(record)));
        } catch (DataIntegrityViolationException conflict) {
            throw new IllegalArgumentException("certificate fingerprint already registered", conflict);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlugAndChargeCertificateRecord> findById(String id) {
        return repository.findById(id).map(JpaPlugAndChargeStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlugAndChargeCertificateRecord> findByFingerprint(String fingerprintSha256) {
        return repository.findByFingerprintSha256(fingerprintSha256).map(JpaPlugAndChargeStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlugAndChargeCertificateRecord> listByOrganization(String organizationId) {
        return repository.findByOrganizationIdOrderByCreatedAtAsc(organizationId).stream()
                .map(JpaPlugAndChargeStore::toDomain)
                .toList();
    }

    private static PlugAndChargeCertificateRecord toDomain(PlugAndChargeCertificateEntity entity) {
        return new PlugAndChargeCertificateRecord(
                entity.getId(),
                entity.getOrganizationId(),
                PlugAndChargeCertificateKind.valueOf(entity.getKind()),
                entity.getSubjectIdentity(),
                entity.getFingerprintSha256(),
                entity.getIssuerFingerprintSha256(),
                entity.getNotBefore(),
                entity.getNotAfter(),
                PlugAndChargeCertificateStatus.valueOf(entity.getStatus()),
                entity.isChainValid(),
                entity.isRevoked(),
                entity.isProductionActivated(),
                entity.getVerificationNote(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static PlugAndChargeCertificateEntity fromDomain(PlugAndChargeCertificateRecord record) {
        return new PlugAndChargeCertificateEntity(
                record.id(),
                record.organizationId(),
                record.kind().name(),
                record.subjectIdentity(),
                record.fingerprintSha256(),
                record.issuerFingerprintSha256(),
                record.notBefore(),
                record.notAfter(),
                record.status().name(),
                record.chainValid(),
                record.revoked(),
                record.productionActivated(),
                record.verificationNote(),
                record.version(),
                record.createdAt(),
                record.updatedAt()
        );
    }
}
