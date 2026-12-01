package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.refund.RefundRequestService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.util.List;

/**
 * PAY-06 refund GraphQL surface.
 * Local APPROVED_LOCAL refunds never claim provider payout while DISABLED.
 */
@Controller
public class RefundGraphQlController {

    private final RefundRequestService refundRequestService;
    private final TenantAuthorizationService tenantAuthorizationService;

    public RefundGraphQlController(
            RefundRequestService refundRequestService,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.refundRequestService = refundRequestService;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public RefundProviderStatusView refundProviderStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.REFUND_MANAGE);
        requireCurrentUserId(org);
        return RefundProviderStatusView.current();
    }

    @QueryMapping
    public List<RefundRequestView> refundRequests(
            @Argument String organizationId,
            @Argument String receiptId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        requireCurrentUserId(org);
        return refundRequestService.listForReceipt(org, receiptId).stream()
                .map(RefundRequestView::from)
                .toList();
    }

    @QueryMapping
    public RefundRequestView refundRequest(
            @Argument String organizationId,
            @Argument String refundId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        requireCurrentUserId(org);
        return RefundRequestView.from(refundRequestService.requireRefund(org, refundId));
    }

    @MutationMapping
    public RefundRequestView requestRefund(@Argument RequestRefundInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        requireCurrentUserId(org);
        if (input.amountLkr() == null || input.amountLkr() <= 0) {
            throw new IllegalArgumentException("amountLkr must be positive");
        }
        return RefundRequestView.from(refundRequestService.requestRefund(
                org,
                input.receiptId(),
                BigDecimal.valueOf(input.amountLkr()),
                input.reasonCode(),
                input.idempotencyKey()
        ));
    }

    private static String requireCurrentUserId(String organizationId) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            throw TenantAccessDeniedException.of(
                    "Authenticated operator required",
                    "ACCESS_DENIED",
                    organizationId,
                    "ORGANIZATION",
                    organizationId,
                    Permission.REFUND_MANAGE.name()
            );
        }
        return user.userId();
    }
}
