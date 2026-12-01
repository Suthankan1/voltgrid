package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.host.CommissioningActivationDecision;
import com.voltgrid.station.domain.host.CommissioningCase;
import com.voltgrid.station.domain.host.CommissioningCaseStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

/**
 * HOST-02 server-side activation gate for incomplete/rejected/expired commissioning.
 * Does not claim physical installation or regulatory approval. CommercialActivationGate stays separate/unwired.
 */
@Service
public class CommissioningActivationGate {

    public static final String DEFAULT_CASE_KEY = "site-commissioning";

    private final CommissioningCaseStore store;
    private final Clock clock;

    public CommissioningActivationGate(CommissioningCaseStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public CommissioningActivationDecision evaluate(String organizationId, String siteId) {
        if (organizationId == null || organizationId.isBlank()) {
            return CommissioningActivationDecision.deny("MISSING_ORGANIZATION", "organizationId is required");
        }
        if (siteId == null || siteId.isBlank()) {
            return CommissioningActivationDecision.deny("MISSING_SITE", "siteId is required");
        }

        CommissioningCase latest = store.findLatest(organizationId, siteId, DEFAULT_CASE_KEY).orElse(null);
        if (latest == null) {
            return CommissioningActivationDecision.deny(
                    "NO_COMMISSIONING_CASE",
                    "No commissioning case for site " + siteId
            );
        }

        Instant now = clock.instant();
        return switch (latest.status()) {
            case APPROVED -> {
                if (latest.expiresAt() != null && !latest.expiresAt().isAfter(now)) {
                    yield CommissioningActivationDecision.deny(
                            "COMMISSIONING_EXPIRED",
                            "Approved commissioning expired at " + latest.expiresAt()
                    );
                }
                yield CommissioningActivationDecision.allow(
                        "Approved commissioning version " + latest.version() + " for site " + siteId
                );
            }
            case DRAFT -> CommissioningActivationDecision.deny(
                    "COMMISSIONING_INCOMPLETE",
                    "Commissioning still DRAFT (version " + latest.version() + ")"
            );
            case SUBMITTED -> CommissioningActivationDecision.deny(
                    "COMMISSIONING_PENDING_REVIEW",
                    "Commissioning SUBMITTED awaiting reviewer (version " + latest.version() + ")"
            );
            case REJECTED -> CommissioningActivationDecision.deny(
                    "COMMISSIONING_REJECTED",
                    "Latest commissioning REJECTED: " + latest.rejectionReason()
            );
            case EXPIRED -> CommissioningActivationDecision.deny(
                    "COMMISSIONING_EXPIRED",
                    "Latest commissioning marked EXPIRED"
            );
        };
    }
}
