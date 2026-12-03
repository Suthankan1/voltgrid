package com.voltgrid.operations.infrastructure.persistence.fraud;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.application.fraud.FraudRiskStore;
import com.voltgrid.operations.domain.fraud.FraudReviewDecision;
import com.voltgrid.operations.domain.fraud.FraudReviewStatus;
import com.voltgrid.operations.domain.fraud.FraudRiskFlag;
import com.voltgrid.operations.domain.fraud.FraudRiskRule;
import com.voltgrid.operations.domain.fraud.FraudSignalType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable ADM-04 fraud/risk store on Flyway V10 tables.
 * Adverse actions remain DISABLED at {@code FraudRiskService}.
 */
@Component
public class JpaFraudRiskStore implements FraudRiskStore {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_DISABLED = "DISABLED";

    private final FraudRiskRuleJpaRepository rules;
    private final FraudRiskFlagJpaRepository flags;

    public JpaFraudRiskStore(FraudRiskRuleJpaRepository rules, FraudRiskFlagJpaRepository flags) {
        this.rules = rules;
        this.flags = flags;
    }

    @Override
    @Transactional
    public FraudRiskRule saveRule(FraudRiskRule rule) {
        Optional<FraudRiskRuleEntity> existing = rules.findById(rule.id());
        if (existing.isPresent()) {
            FraudRiskRuleEntity entity = existing.get();
            entity.replaceState(
                    rule.signalType().name(),
                    rule.explanationTemplate(),
                    rule.active() ? STATUS_ACTIVE : STATUS_DISABLED
            );
            return toDomain(rules.saveAndFlush(entity));
        }
        return toDomain(rules.saveAndFlush(fromDomain(rule)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FraudRiskRule> findActiveRule(String organizationId, String ruleKey) {
        return rules.findFirstByOrganizationIdAndRuleKeyAndStatusOrderByVersionDesc(
                        organizationId, ruleKey, STATUS_ACTIVE)
                .map(JpaFraudRiskStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FraudRiskRule> findRuleById(String ruleId) {
        return rules.findById(ruleId).map(JpaFraudRiskStore::toDomain);
    }

    @Override
    @Transactional
    public FraudRiskFlag saveFlag(FraudRiskFlag flag) {
        Optional<FraudRiskFlagEntity> existing = flags.findById(flag.id());
        if (existing.isPresent()) {
            FraudRiskFlagEntity entity = existing.get();
            entity.replaceReviewState(
                    flag.reviewStatus().name(),
                    flag.reviewerUserId(),
                    flag.reviewDecision() == null ? null : flag.reviewDecision().name(),
                    flag.reviewNote(),
                    flag.reviewedAt()
            );
            return toDomain(flags.saveAndFlush(entity));
        }
        return toDomain(flags.saveAndFlush(fromDomain(flag)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FraudRiskFlag> findFlagById(String flagId) {
        return flags.findById(flagId).map(JpaFraudRiskStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FraudRiskFlag> findByOperationRef(String organizationId, String operationRef) {
        return flags.findByOrganizationIdAndOperationRef(organizationId, operationRef)
                .map(JpaFraudRiskStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FraudRiskFlag> listQueued(String organizationId, CollectionPosition after, int limit) {
        int pageSize = Math.max(1, limit);
        var rows = after == null
                ? flags.findFirstQueued(organizationId, pageSize)
                : flags.findQueuedAfter(organizationId, after.timestamp(), after.id(), pageSize);
        return rows.stream()
                .map(JpaFraudRiskStore::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FraudRiskFlag> listBySubject(String organizationId, String subjectType, String subjectId) {
        return flags.findByOrganizationIdAndSubjectTypeAndSubjectIdOrderByCreatedAtDesc(
                        organizationId, subjectType, subjectId)
                .stream()
                .map(JpaFraudRiskStore::toDomain)
                .toList();
    }

    private static FraudRiskRule toDomain(FraudRiskRuleEntity entity) {
        return new FraudRiskRule(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getRuleKey(),
                entity.getVersion(),
                FraudSignalType.valueOf(entity.getSignalType()),
                entity.getExplanationTemplate(),
                STATUS_ACTIVE.equals(entity.getStatus()),
                entity.getCreatedAt()
        );
    }

    private static FraudRiskRuleEntity fromDomain(FraudRiskRule rule) {
        return new FraudRiskRuleEntity(
                rule.id(),
                rule.organizationId(),
                rule.ruleKey(),
                rule.version(),
                rule.signalType().name(),
                rule.explanationTemplate(),
                rule.active() ? STATUS_ACTIVE : STATUS_DISABLED,
                rule.createdAt()
        );
    }

    private static FraudRiskFlag toDomain(FraudRiskFlagEntity entity) {
        return new FraudRiskFlag(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getRuleId(),
                FraudSignalType.valueOf(entity.getSignalType()),
                entity.getSubjectType(),
                entity.getSubjectId(),
                entity.getOperationRef(),
                entity.getExplanation(),
                entity.getEvidenceRedacted(),
                FraudReviewStatus.valueOf(entity.getReviewStatus()),
                entity.getReviewerUserId(),
                entity.getReviewDecision() == null ? null : FraudReviewDecision.valueOf(entity.getReviewDecision()),
                entity.getReviewNote(),
                entity.getCreatedAt(),
                entity.getReviewedAt()
        );
    }

    private static FraudRiskFlagEntity fromDomain(FraudRiskFlag flag) {
        return new FraudRiskFlagEntity(
                flag.id(),
                flag.organizationId(),
                flag.ruleId(),
                flag.signalType().name(),
                flag.subjectType(),
                flag.subjectId(),
                flag.operationRef(),
                flag.explanation(),
                flag.evidenceRedacted(),
                flag.reviewStatus().name(),
                flag.reviewerUserId(),
                flag.reviewDecision() == null ? null : flag.reviewDecision().name(),
                flag.reviewNote(),
                flag.createdAt(),
                flag.reviewedAt()
        );
    }
}
