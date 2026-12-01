package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.fleet.FleetAccessDeniedException;
import com.voltgrid.station.application.gateway.LicensedGatewayService;
import com.voltgrid.station.application.gateway.LicensedGatewayStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.gateway.GatewayPaymentOption;
import com.voltgrid.station.domain.gateway.LicensedGatewayPaymentIntent;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * PAY-02 licensed gateway GraphQL surface.
 * Live capture stays DISABLED; sandbox intents only; no PAN/CVV.
 */
@Controller
public class LicensedGatewayGraphQlController {

    private final LicensedGatewayService licensedGatewayService;
    private final LicensedGatewayStore licensedGatewayStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public LicensedGatewayGraphQlController(
            LicensedGatewayService licensedGatewayService,
            LicensedGatewayStore licensedGatewayStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.licensedGatewayService = licensedGatewayService;
        this.licensedGatewayStore = licensedGatewayStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public LicensedGatewayStatusView licensedGatewayStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return LicensedGatewayStatusView.current();
    }

    @QueryMapping
    public LicensedGatewayPaymentIntentView licensedGatewayIntent(
            @Argument String organizationId,
            @Argument String intentId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return licensedGatewayStore.findById(intentId)
                .filter(intent -> intent.organizationId().equals(org))
                .map(LicensedGatewayPaymentIntentView::from)
                .orElse(null);
    }

    @QueryMapping
    public LicensedGatewayPaymentIntentView licensedGatewayIntentByKey(
            @Argument String organizationId,
            @Argument String idempotencyKey
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return licensedGatewayStore.findByIdempotencyKey(org, idempotencyKey)
                .map(LicensedGatewayPaymentIntentView::from)
                .orElse(null);
    }

    @MutationMapping
    public LicensedGatewayPaymentIntentView createSandboxLicensedGatewayIntent(
            @Argument CreateSandboxLicensedGatewayIntentInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        Duration ttl = input.ttlSeconds() == null ? null : Duration.ofSeconds(input.ttlSeconds().longValue());
        return LicensedGatewayPaymentIntentView.from(licensedGatewayService.createSandboxIntent(
                org,
                input.idempotencyKey(),
                input.sessionOrOrderId(),
                parsePaymentOption(input.paymentOption()),
                parseAmount(input.amountLkr()),
                ttl
        ));
    }

    @MutationMapping
    public LicensedGatewayPaymentIntentView markLicensedGatewayIntentPending(
            @Argument LicensedGatewayIntentIdInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        requireOwnedIntent(org, input.intentId());
        return LicensedGatewayPaymentIntentView.from(licensedGatewayService.markPending(input.intentId()));
    }

    @MutationMapping
    public LicensedGatewayPaymentIntentView applyLicensedGatewaySandboxCallback(
            @Argument ApplyLicensedGatewaySandboxCallbackInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        requireOwnedIntent(org, input.intentId());
        return LicensedGatewayPaymentIntentView.from(licensedGatewayService.applySignedSandboxCallback(
                input.intentId(),
                input.outcome(),
                parseAmount(input.reportedAmountLkr()),
                input.reportedCurrency(),
                input.signatureHex()
        ));
    }

    private LicensedGatewayPaymentIntent requireOwnedIntent(String organizationId, String intentId) {
        LicensedGatewayPaymentIntent intent = licensedGatewayStore.findById(intentId)
                .orElseThrow(() -> new FleetAccessDeniedException("Licensed gateway intent not found"));
        if (!intent.organizationId().equals(organizationId)) {
            throw new FleetAccessDeniedException("Licensed gateway intent not in active organization");
        }
        return intent;
    }

    private static GatewayPaymentOption parsePaymentOption(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("paymentOption is required");
        }
        try {
            return GatewayPaymentOption.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported paymentOption: " + raw);
        }
    }

    private static BigDecimal parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("amountLkr is required");
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("amountLkr must be a decimal string");
        }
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
                    Permission.ORG_READ.name()
            );
        }
        return user.userId();
    }
}
