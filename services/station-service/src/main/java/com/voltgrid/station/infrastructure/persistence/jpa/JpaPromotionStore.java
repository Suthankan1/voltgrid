package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.promotion.PromotionStore;
import com.voltgrid.station.domain.promotion.PromotionKind;
import com.voltgrid.station.domain.promotion.PromotionRule;
import com.voltgrid.station.domain.promotion.PromotionRuleStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable PAY-07 promotion store on Flyway V52 {@code promotion_rules}.
 * Live application remains {@code PromotionApplicationMode.DISABLED}.
 */
@Component
public class JpaPromotionStore implements PromotionStore {

    private final PromotionRuleJpaRepository repository;

    public JpaPromotionStore(PromotionRuleJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public PromotionRule save(PromotionRule rule) {
        Optional<PromotionRuleEntity> existing = repository.findById(rule.id());
        if (existing.isPresent()) {
            PromotionRuleEntity entity = existing.get();
            entity.replaceMutableState(
                    rule.siteId(),
                    rule.kind().name(),
                    rule.disclosureText(),
                    rule.percentOff(),
                    rule.effectiveFrom(),
                    rule.effectiveTo(),
                    rule.status().name(),
                    rule.liveApplicationAuthorized(),
                    rule.note(),
                    rule.version(),
                    rule.updatedAt()
            );
            return toDomain(repository.saveAndFlush(entity));
        }
        return toDomain(repository.saveAndFlush(fromDomain(rule)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PromotionRule> findById(String id) {
        return repository.findById(id).map(JpaPromotionStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PromotionRule> listByOrganization(String organizationId) {
        return repository.findByOrganizationIdOrderByCreatedAtAsc(organizationId).stream()
                .map(JpaPromotionStore::toDomain)
                .toList();
    }

    private static PromotionRule toDomain(PromotionRuleEntity entity) {
        return new PromotionRule(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                PromotionKind.valueOf(entity.getKind()),
                entity.getDisclosureText(),
                entity.getPercentOff(),
                entity.getEffectiveFrom(),
                entity.getEffectiveTo(),
                PromotionRuleStatus.valueOf(entity.getStatus()),
                entity.isLiveApplicationAuthorized(),
                entity.getNote(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static PromotionRuleEntity fromDomain(PromotionRule rule) {
        return new PromotionRuleEntity(
                rule.id(),
                rule.organizationId(),
                rule.siteId(),
                rule.kind().name(),
                rule.disclosureText(),
                rule.percentOff(),
                rule.effectiveFrom(),
                rule.effectiveTo(),
                rule.status().name(),
                rule.liveApplicationAuthorized(),
                rule.note(),
                rule.version(),
                rule.createdAt(),
                rule.updatedAt()
        );
    }
}
