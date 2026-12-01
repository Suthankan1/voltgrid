package com.voltgrid.station.domain.tariff;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public record BillCalculation(
        BillOutcome outcome,
        String reviewReason,
        List<BillLineItem> lineItems,
        BigDecimal subtotalLkr,
        BigDecimal taxTotalLkr,
        BigDecimal totalLkr,
        RoundingPolicy roundingPolicy
) {
    public BillCalculation {
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(lineItems, "lineItems");
        Objects.requireNonNull(subtotalLkr, "subtotalLkr");
        Objects.requireNonNull(taxTotalLkr, "taxTotalLkr");
        Objects.requireNonNull(totalLkr, "totalLkr");
        Objects.requireNonNull(roundingPolicy, "roundingPolicy");
        lineItems = List.copyOf(lineItems);
    }

    public static BillCalculation needsReview(String reason, RoundingPolicy policy) {
        return new BillCalculation(
                BillOutcome.NEEDS_REVIEW,
                reason,
                List.of(),
                BigDecimal.ZERO.setScale(policy.scale()),
                BigDecimal.ZERO.setScale(policy.scale()),
                BigDecimal.ZERO.setScale(policy.scale()),
                policy
        );
    }
}
