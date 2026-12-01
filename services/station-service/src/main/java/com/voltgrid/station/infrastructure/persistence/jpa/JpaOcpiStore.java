package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.ocpi.OcpiStore;
import com.voltgrid.station.domain.ocpi.OcpiCredentialHandshake;
import com.voltgrid.station.domain.ocpi.OcpiCredentialStatus;
import com.voltgrid.station.domain.ocpi.OcpiRole;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Durable INT-01 OCPI store on Flyway V51 {@code ocpi_credential_handshakes}.
 * Live partner sync remains {@code OcpiActivationMode.DISABLED}.
 */
@Component
public class JpaOcpiStore implements OcpiStore {

    private final OcpiCredentialHandshakeJpaRepository repository;

    public JpaOcpiStore(OcpiCredentialHandshakeJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public OcpiCredentialHandshake save(OcpiCredentialHandshake handshake) {
        Optional<OcpiCredentialHandshakeEntity> existing = repository.findById(handshake.id());
        if (existing.isPresent()) {
            OcpiCredentialHandshakeEntity entity = existing.get();
            entity.replaceMutableState(
                    handshake.role().name(),
                    handshake.partnerPartyId(),
                    handshake.targetVersion(),
                    handshake.compat221Requested(),
                    handshake.tokenAFingerprintSha256(),
                    handshake.tokenCFingerprintSha256(),
                    encodeCsv(handshake.modulesAdvertised()),
                    encodeCsv(handshake.modulesLiveEnabled()),
                    handshake.status().name(),
                    handshake.liveSyncAuthorized(),
                    handshake.note(),
                    handshake.version(),
                    handshake.updatedAt()
            );
            return toDomain(repository.saveAndFlush(entity));
        }
        return toDomain(repository.saveAndFlush(fromDomain(handshake)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OcpiCredentialHandshake> findById(String id) {
        return repository.findById(id).map(JpaOcpiStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OcpiCredentialHandshake> listByOrganization(String organizationId) {
        return repository.findByOrganizationIdOrderByCreatedAtAsc(organizationId).stream()
                .map(JpaOcpiStore::toDomain)
                .toList();
    }

    private static OcpiCredentialHandshake toDomain(OcpiCredentialHandshakeEntity entity) {
        return new OcpiCredentialHandshake(
                entity.getId(),
                entity.getOrganizationId(),
                OcpiRole.valueOf(entity.getRole()),
                entity.getPartnerPartyId(),
                entity.getTargetVersion(),
                entity.isCompat221Requested(),
                entity.getTokenAFingerprintSha256(),
                entity.getTokenCFingerprintSha256(),
                decodeCsv(entity.getModulesAdvertised()),
                decodeCsv(entity.getModulesLiveEnabled()),
                OcpiCredentialStatus.valueOf(entity.getStatus()),
                entity.isLiveSyncAuthorized(),
                entity.getNote(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static OcpiCredentialHandshakeEntity fromDomain(OcpiCredentialHandshake handshake) {
        return new OcpiCredentialHandshakeEntity(
                handshake.id(),
                handshake.organizationId(),
                handshake.role().name(),
                handshake.partnerPartyId(),
                handshake.targetVersion(),
                handshake.compat221Requested(),
                handshake.tokenAFingerprintSha256(),
                handshake.tokenCFingerprintSha256(),
                encodeCsv(handshake.modulesAdvertised()),
                encodeCsv(handshake.modulesLiveEnabled()),
                handshake.status().name(),
                handshake.liveSyncAuthorized(),
                handshake.note(),
                handshake.version(),
                handshake.createdAt(),
                handshake.updatedAt()
        );
    }

    private static String encodeCsv(Set<String> values) {
        return values.stream().sorted().collect(Collectors.joining(","));
    }

    private static Set<String> decodeCsv(String csv) {
        if (csv == null || csv.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
