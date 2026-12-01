package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.promotion.PromotionKind;
import com.voltgrid.station.domain.promotion.PromotionRule;
import com.voltgrid.station.domain.promotion.PromotionRuleStatus;

public record PromotionRuleView(
        String id,
        String organizationId,
        String siteId,
        PromotionKind kind,
        String disclosureText,
        String percentOff,
        String effectiveFrom,
        String effectiveTo,
        PromotionRuleStatus status,
        boolean liveApplicationAuthorized,
        String note,
        int version,
        String createdAt,
        String updatedAt
) {
    public static PromotionRuleView from(PromotionRule rule) {
        return new PromotionRuleView(
                rule.id(),
                rule.organizationId(),
                rule.siteId(),
                rule.kind(),
                rule.disclosureText(),
                rule.percentOff() == null ? null : rule.percentOff().toPlainString(),
                rule.effectiveFrom().toString(),
                rule.effectiveTo() == null ? null : rule.effectiveTo().toString(),
                rule.status(),
                rule.liveApplicationAuthorized(),
                rule.note(),
                rule.version(),
                rule.createdAt().toString(),
                rule.updatedAt().toString()
        );
    }
}
