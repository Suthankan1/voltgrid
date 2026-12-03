package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.receipt.SessionReceiptIssuanceService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.MeterQuality;
import com.voltgrid.station.domain.tariff.SessionUsage;
import jakarta.validation.Valid;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;

/**
 * PAY-05 session receipt product surface.
 * Licensed payment capture stays DISABLED; UNSETTLED is never a paid invoice.
 */
@Controller
public class SessionReceiptGraphQlController {

    private final SessionReceiptIssuanceService receiptIssuanceService;
    private final TenantAuthorizationService tenantAuthorizationService;

    public SessionReceiptGraphQlController(
            SessionReceiptIssuanceService receiptIssuanceService,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.receiptIssuanceService = receiptIssuanceService;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public SessionReceiptView sessionReceipt(
            @Argument String organizationId,
            @Argument String receiptId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.RECEIPT_READ);
        return SessionReceiptView.from(receiptIssuanceService.requireReceipt(org, receiptId));
    }

    @QueryMapping
    public SessionReceiptView driverSessionReceipt(
            @Argument String organizationId,
            @Argument String receiptId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        return SessionReceiptView.from(receiptIssuanceService.requireDriverReceipt(org, receiptId));
    }

    @MutationMapping
    public SessionReceiptView issueSessionReceipt(@Argument @Valid IssueSessionReceiptInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        // Issuance service also asserts RECEIPT_ISSUE and audits denials.
        tenantAuthorizationService.assertAuthorized(org, Permission.RECEIPT_ISSUE);

        SessionUsage usage = new SessionUsage(
                toBigDecimal(input.energyKwh()),
                toBigDecimal(input.durationMinutes()),
                toBigDecimal(input.idleMinutes()),
                BigDecimal.ONE,
                parseMeterQuality(input.meterQuality())
        );
        return SessionReceiptView.from(receiptIssuanceService.issueFromQuote(
                org,
                input.stationId().trim(),
                input.transactionId().trim(),
                input.quoteId().trim(),
                usage
        ));
    }

    private static BigDecimal toBigDecimal(Double value) {
        return value == null ? null : BigDecimal.valueOf(value);
    }

    private static MeterQuality parseMeterQuality(String raw) {
        if (raw == null || raw.isBlank()) {
            return MeterQuality.VALID;
        }
        try {
            return MeterQuality.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported meterQuality: " + raw);
        }
    }
}
