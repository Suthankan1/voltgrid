package com.voltgrid.station.application.promotion;

import com.voltgrid.station.domain.promotion.PromotionApplicationMode;
import com.voltgrid.station.domain.promotion.PromotionKind;
import com.voltgrid.station.domain.promotion.PromotionRule;
import com.voltgrid.station.domain.promotion.PromotionRuleStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * PAY-07 promotions / idle / off-peak foundation.
 * {@link PromotionApplicationMode#DISABLED} — publish sandbox rules with disclosure only; no live bill mutation.
 */
@Service
public class PromotionService {

    public static final PromotionApplicationMode APPLICATION_MODE = PromotionApplicationMode.DISABLED;

    private final PromotionStore store;
    private final Clock clock;

    public PromotionService(PromotionStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public PromotionApplicationMode applicationMode() {
        return APPLICATION_MODE;
    }

    public PromotionRule publishSandboxRule(
            String organizationId,
            String siteId,
            PromotionKind kind,
            String disclosureText,
            BigDecimal percentOff,
            Instant effectiveFrom,
            Instant effectiveTo
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(disclosureText, "disclosureText");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");

        Instant now = clock.instant();
        return store.save(new PromotionRule(
                newId(),
                organizationId.trim(),
                siteId,
                kind,
                disclosureText.trim(),
                percentOff,
                effectiveFrom,
                effectiveTo,
                PromotionRuleStatus.PUBLISHED_SANDBOX,
                false,
                "Sandbox promotion published with driver disclosure; live application DISABLED",
                1,
                now,
                now
        ));
    }

    public void applyLiveToSession(String ruleId, String sessionId) {
        if (APPLICATION_MODE == PromotionApplicationMode.DISABLED) {
            throw new IllegalStateException(
                    "Promotion application is DISABLED; sandbox disclosure/publishing only"
            );
        }
        throw new UnsupportedOperationException("live application not implemented");
    }

    public boolean mayMutateHistoricBills() {
        return false;
    }

    private static String newId() {
        return "promo_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
