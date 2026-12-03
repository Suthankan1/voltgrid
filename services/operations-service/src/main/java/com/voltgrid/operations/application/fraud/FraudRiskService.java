package com.voltgrid.operations.application.fraud;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.domain.fraud.AdverseActionMode;
import com.voltgrid.operations.domain.fraud.FraudReviewDecision;
import com.voltgrid.operations.domain.fraud.FraudReviewStatus;
import com.voltgrid.operations.domain.fraud.FraudRiskFlag;
import com.voltgrid.operations.domain.fraud.FraudRiskRule;
import com.voltgrid.operations.domain.fraud.FraudSignalType;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * ADM-04 fraud/risk foundation.
 * Flags are explainable and queued for manual review.
 * Automatic adverse actions stay DISABLED; idempotent retries are not flagged as duplicates.
 */
@Service
public class FraudRiskService {

    public static final AdverseActionMode ADVERSE_ACTION_MODE = AdverseActionMode.DISABLED;
    public static final int QUEUE_DEFAULT_PAGE_SIZE = 20;
    public static final int QUEUE_PAGE_MAX = 50;
    private static final Set<String> REDACT_KEYS = Set.of(
            "token", "password", "cardNumber", "cvv", "authorizationToken", "pan", "email", "phone"
    );

    private final FraudRiskStore store;
    private final Clock clock;

    public FraudRiskService(FraudRiskStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public AdverseActionMode adverseActionMode() {
        return ADVERSE_ACTION_MODE;
    }

    public FraudRiskRule upsertRule(
            String organizationId,
            String ruleKey,
            FraudSignalType signalType,
            String explanationTemplate
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(ruleKey, "ruleKey");
        requireNonBlank(explanationTemplate, "explanationTemplate");
        Objects.requireNonNull(signalType, "signalType");

        Optional<FraudRiskRule> prior = store.findActiveRule(organizationId, ruleKey.trim());
        int version = prior.map(r -> r.version() + 1).orElse(1);
        if (prior.isPresent()) {
            FraudRiskRule old = prior.get();
            store.saveRule(new FraudRiskRule(
                    old.id(), old.organizationId(), old.ruleKey(), old.version(),
                    old.signalType(), old.explanationTemplate(), false, old.createdAt()
            ));
        }
        Instant now = clock.instant();
        FraudRiskRule created = new FraudRiskRule(
                "frr_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                ruleKey.trim(),
                version,
                signalType,
                explanationTemplate.trim(),
                true,
                now
        );
        return store.saveRule(created);
    }

    /**
     * Evaluate a signal. Legitimate idempotent retries return empty (not flagged).
     * Never applies automatic adverse action.
     */
    public Optional<FraudRiskFlag> evaluate(FraudEvaluationRequest request) {
        Objects.requireNonNull(request, "request");
        requireNonBlank(request.organizationId(), "organizationId");
        requireNonBlank(request.operationRef(), "operationRef");
        requireNonBlank(request.subjectType(), "subjectType");
        requireNonBlank(request.subjectId(), "subjectId");
        Objects.requireNonNull(request.signalType(), "signalType");

        Optional<FraudRiskFlag> existing = store.findByOperationRef(
                request.organizationId(), request.operationRef().trim()
        );
        if (existing.isPresent()) {
            return existing;
        }

        // Legitimate idempotent retries are not suspicious duplicates.
        if (request.idempotentRetry()) {
            return Optional.empty();
        }

        String ruleKey = defaultRuleKey(request.signalType());
        FraudRiskRule rule = store.findActiveRule(request.organizationId(), ruleKey)
                .orElseGet(() -> upsertRule(
                        request.organizationId(),
                        ruleKey,
                        request.signalType(),
                        "Flagged " + request.signalType().name() + " for subject {subjectId}"
                ));

        String redacted = redactEvidence(request.evidence());
        String explanation = rule.explanationTemplate()
                .replace("{subjectId}", request.subjectId().trim())
                .replace("{signalType}", request.signalType().name());

        Instant now = clock.instant();
        FraudRiskFlag flag = new FraudRiskFlag(
                "frf_" + UUID.randomUUID().toString().replace("-", ""),
                request.organizationId().trim(),
                rule.id(),
                request.signalType(),
                request.subjectType().trim().toUpperCase(Locale.ROOT),
                request.subjectId().trim(),
                request.operationRef().trim(),
                explanation,
                redacted,
                FraudReviewStatus.QUEUED,
                null,
                null,
                null,
                now,
                null
        );
        store.saveFlag(flag);

        if (ADVERSE_ACTION_MODE != AdverseActionMode.DISABLED) {
            throw new IllegalStateException("automatic adverse actions must stay DISABLED");
        }
        return Optional.of(flag);
    }

    public FraudRiskFlag review(
            String organizationId,
            String flagId,
            String reviewerUserId,
            FraudReviewDecision decision,
            String note
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(flagId, "flagId");
        requireNonBlank(reviewerUserId, "reviewerUserId");
        Objects.requireNonNull(decision, "decision");

        FraudRiskFlag flag = store.findFlagById(flagId)
                .filter(f -> f.organizationId().equals(organizationId))
                .orElseThrow(() -> new IllegalArgumentException("Flag not found: " + flagId));

        FraudReviewStatus status = switch (decision) {
            case CLEARED -> FraudReviewStatus.CLEARED;
            case CONFIRMED -> FraudReviewStatus.CONFIRMED;
            case NEEDS_MORE_INFO -> FraudReviewStatus.IN_REVIEW;
        };
        Instant now = clock.instant();
        FraudRiskFlag reviewed = new FraudRiskFlag(
                flag.id(), flag.organizationId(), flag.ruleId(), flag.signalType(),
                flag.subjectType(), flag.subjectId(), flag.operationRef(), flag.explanation(),
                flag.evidenceRedacted(), status, reviewerUserId.trim(), decision,
                note == null ? null : note.trim(), flag.createdAt(), now
        );
        return store.saveFlag(reviewed);
    }

    public List<FraudRiskFlag> queue(String organizationId, int limit) {
        int bounded = Math.min(Math.max(limit, 1), QUEUE_PAGE_MAX);
        return store.listQueued(organizationId, bounded);
    }

    /** Includes one lookahead row for a bounded connection page. */
    public List<FraudRiskFlag> queuePage(String organizationId, CollectionPosition after, int fetchSize) {
        if (fetchSize < 1 || fetchSize > QUEUE_PAGE_MAX + 1) {
            throw new IllegalArgumentException("Invalid fraud risk queue fetch size");
        }
        return store.listQueued(organizationId, after, fetchSize);
    }

    static String redactEvidence(Map<String, String> evidence) {
        if (evidence == null || evidence.isEmpty()) {
            return "{}";
        }
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : evidence.entrySet()) {
            String key = entry.getKey() == null ? "" : entry.getKey();
            if (REDACT_KEYS.contains(key) || key.toLowerCase(Locale.ROOT).contains("token")) {
                out.put(key, "[REDACTED]");
            } else {
                out.put(key, entry.getValue());
            }
        }
        return out.toString();
    }

    private static String defaultRuleKey(FraudSignalType type) {
        return type.name().toLowerCase(Locale.ROOT);
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
