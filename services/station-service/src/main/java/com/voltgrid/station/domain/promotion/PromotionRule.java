package com.voltgrid.station.domain.promotion;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** PAY-07 sandbox promotion rule with mandatory driver disclosure. */
public record PromotionRule(
        String id,
        String organizationId,
        String siteId,
        PromotionKind kind,
        String disclosureText,
        BigDecimal percentOff,
        Instant effectiveFrom,
        Instant effectiveTo,
        PromotionRuleStatus status,
        boolean liveApplicationAuthorized,
        String note,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public PromotionRule {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(disclosureText, "disclosureText");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (disclosureText.isBlank() || note.isBlank()) {
            throw new IllegalArgumentException("disclosureText and note must not be blank");
        }
        if (effectiveTo != null && !effectiveTo.isAfter(effectiveFrom)) {
            throw new IllegalArgumentException("effectiveTo must be after effectiveFrom");
        }
        if (kind == PromotionKind.PERCENT_DISCOUNT) {
            if (percentOff == null || percentOff.signum() <= 0 || percentOff.compareTo(new BigDecimal("100")) > 0) {
                throw new IllegalArgumentException("percentOff must be in (0,100]");
            }
        }
        if (liveApplicationAuthorized) {
            throw new IllegalArgumentException("live promotion application must stay unauthorized");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
    }
}
