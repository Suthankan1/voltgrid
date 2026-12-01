package com.voltgrid.station.application.tariff;

import com.voltgrid.station.domain.tariff.BillCalculation;
import com.voltgrid.station.domain.tariff.BillLineItem;
import com.voltgrid.station.domain.tariff.BillOutcome;
import com.voltgrid.station.domain.tariff.MeterQuality;
import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.domain.tariff.SessionUsage;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffComponentType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure deterministic LKR bill calculator. Round each component line with explicit policy, then sum.
 * Missing/invalid meters never invent energy cost — route to NEEDS_REVIEW.
 */
@Component
public class TariffBillCalculator {

    private static final Set<TariffComponentType> ENERGY_DEPENDENT = EnumSet.of(TariffComponentType.ENERGY_KWH);
    private static final BigDecimal TEN_THOUSAND = BigDecimal.valueOf(10_000);
    private static final MathContext TAX_CTX = new MathContext(16, RoundingMode.HALF_UP);

    public BillCalculation calculate(
            List<TariffComponent> components,
            SessionUsage usage,
            RoundingPolicy policy
    ) {
        Objects.requireNonNull(components, "components");
        Objects.requireNonNull(usage, "usage");
        Objects.requireNonNull(policy, "policy");
        if (components.isEmpty()) {
            throw new IllegalArgumentException("components must not be empty");
        }

        boolean needsEnergy = components.stream().anyMatch(c -> ENERGY_DEPENDENT.contains(c.type()));
        if (needsEnergy) {
            if (usage.meterQuality() == MeterQuality.MISSING) {
                return BillCalculation.needsReview("MISSING_METER", policy);
            }
            if (usage.meterQuality() == MeterQuality.NEGATIVE) {
                return BillCalculation.needsReview("NEGATIVE_METER", policy);
            }
            if (usage.meterQuality() == MeterQuality.RESET) {
                return BillCalculation.needsReview("METER_RESET", policy);
            }
            if (usage.meterQuality() == MeterQuality.INCOMPLETE) {
                return BillCalculation.needsReview("INCOMPLETE_SESSION", policy);
            }
            if (usage.energyKwh() == null) {
                return BillCalculation.needsReview("MISSING_ENERGY_QUANTITY", policy);
            }
            if (usage.energyKwh().signum() < 0) {
                return BillCalculation.needsReview("NEGATIVE_ENERGY", policy);
            }
        }

        List<BillLineItem> lines = new ArrayList<>();
        BigDecimal subtotal = zero(policy);
        BigDecimal taxTotal = zero(policy);

        for (TariffComponent component : components) {
            BigDecimal quantity = quantityFor(component.type(), usage);
            BigDecimal amount = round(component.unitPriceLkr().multiply(quantity), policy);
            lines.add(new BillLineItem(
                    component.type().name(),
                    component.type(),
                    quantity,
                    scalePrice(component.unitPriceLkr(), policy),
                    amount
            ));
            subtotal = subtotal.add(amount);

            if (component.taxBps() != null && component.taxBps() > 0) {
                BigDecimal tax = round(
                        amount.multiply(BigDecimal.valueOf(component.taxBps()), TAX_CTX)
                                .divide(TEN_THOUSAND, TAX_CTX),
                        policy
                );
                lines.add(new BillLineItem(
                        component.type().name() + "_TAX",
                        component.type(),
                        BigDecimal.valueOf(component.taxBps()),
                        amount,
                        tax
                ));
                taxTotal = taxTotal.add(tax);
            }
        }

        BigDecimal total = round(subtotal.add(taxTotal), policy);
        return new BillCalculation(
                BillOutcome.CALCULATED,
                null,
                lines,
                subtotal,
                taxTotal,
                total,
                policy
        );
    }

    private static BigDecimal quantityFor(TariffComponentType type, SessionUsage usage) {
        return switch (type) {
            case ENERGY_KWH -> usage.energyKwh() != null ? usage.energyKwh() : BigDecimal.ZERO;
            case TIME_MINUTE -> usage.durationMinutes();
            case IDLE_MINUTE -> usage.idleMinutes();
            case SESSION -> usage.sessionCount();
        };
    }

    private static BigDecimal round(BigDecimal value, RoundingPolicy policy) {
        return value.setScale(policy.scale(), policy.mode());
    }

    private static BigDecimal scalePrice(BigDecimal value, RoundingPolicy policy) {
        // Keep unit prices readable at policy scale for snapshots without inventing extra precision.
        if (value.scale() <= policy.scale()) {
            return value.setScale(policy.scale(), policy.mode());
        }
        return value;
    }

    private static BigDecimal zero(RoundingPolicy policy) {
        return BigDecimal.ZERO.setScale(policy.scale(), policy.mode());
    }
}
