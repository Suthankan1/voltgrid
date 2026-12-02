package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.fleet.FleetAccessDeniedException;
import com.voltgrid.station.application.lankaqr.LankaQrService;
import com.voltgrid.station.application.lankaqr.LankaQrStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.lankaqr.LankaQrPaymentIntent;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * PAY-03 LANKAQR GraphQL surface.
 * Live acquirer capture stays DISABLED; sandbox intents only.
 */
@Controller
public class LankaQrGraphQlController {

    private final LankaQrService lankaQrService;
    private final LankaQrStore lankaQrStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public LankaQrGraphQlController(
            LankaQrService lankaQrService,
            LankaQrStore lankaQrStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.lankaQrService = lankaQrService;
        this.lankaQrStore = lankaQrStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public LankaQrStatusView lankaQrStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return LankaQrStatusView.current();
    }

    @QueryMapping
    public LankaQrPaymentIntentView lankaQrIntent(
            @Argument String organizationId,
            @Argument String intentId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return lankaQrStore.findById(intentId)
                .filter(intent -> intent.organizationId().equals(org))
                .map(LankaQrPaymentIntentView::from)
                .orElse(null);
    }

    @QueryMapping
    public LankaQrPaymentIntentView lankaQrIntentByOrder(
            @Argument String organizationId,
            @Argument String orderReference
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return lankaQrStore.findByOrderReference(org, orderReference)
                .map(LankaQrPaymentIntentView::from)
                .orElse(null);
    }

    @MutationMapping
    public LankaQrPaymentIntentView createSandboxLankaQrIntent(
            @Argument CreateSandboxLankaQrIntentInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        Duration ttl = input.ttlSeconds() == null ? null : Duration.ofSeconds(input.ttlSeconds().longValue());
        return LankaQrPaymentIntentView.from(lankaQrService.createSandboxIntent(
                org,
                input.orderReference(),
                input.sessionOrOrderId(),
                parseAmount(input.amountLkr()),
                ttl
        ));
    }

    @MutationMapping
    public LankaQrPaymentIntentView expireLankaQrIntent(@Argument LankaQrIntentIdInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        requireOwnedIntent(org, input.intentId());
        return LankaQrPaymentIntentView.from(lankaQrService.expireIfNeeded(input.intentId()));
    }

    private LankaQrPaymentIntent requireOwnedIntent(String organizationId, String intentId) {
        LankaQrPaymentIntent intent = lankaQrStore.findById(intentId)
                .orElseThrow(() -> new FleetAccessDeniedException("LANKAQR intent not found"));
        if (!intent.organizationId().equals(organizationId)) {
            throw new FleetAccessDeniedException("LANKAQR intent not in active organization");
        }
        return intent;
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
