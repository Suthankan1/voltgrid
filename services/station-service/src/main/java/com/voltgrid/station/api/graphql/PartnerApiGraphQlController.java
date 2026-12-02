package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.partner.PartnerApiReadinessService;
import com.voltgrid.station.application.partner.PartnerApiStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * INT-03 partner API GraphQL surface.
 * Live partner traffic/webhook delivery stays DISABLED; sandbox registration only.
 */
@Controller
public class PartnerApiGraphQlController {

    private final PartnerApiReadinessService partnerApiReadinessService;
    private final PartnerApiStore partnerApiStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public PartnerApiGraphQlController(
            PartnerApiReadinessService partnerApiReadinessService,
            PartnerApiStore partnerApiStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.partnerApiReadinessService = partnerApiReadinessService;
        this.partnerApiStore = partnerApiStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public PartnerApiStatusView partnerApiStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return PartnerApiStatusView.current();
    }

    @QueryMapping
    public List<PartnerApiClientView> partnerApiClients(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return partnerApiStore.listClients(org).stream()
                .map(PartnerApiClientView::from)
                .toList();
    }

    @QueryMapping
    public PartnerApiClientView partnerApiClient(
            @Argument String organizationId,
            @Argument String clientId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return partnerApiStore.findClient(clientId)
                .filter(client -> client.organizationId().equals(org))
                .map(PartnerApiClientView::from)
                .orElse(null);
    }

    @QueryMapping
    public List<PartnerWebhookSubscriptionView> partnerWebhookSubscriptions(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return partnerApiStore.listWebhooks(org).stream()
                .map(PartnerWebhookSubscriptionView::from)
                .toList();
    }

    @MutationMapping
    public PartnerApiClientView registerSandboxPartnerApiClient(
            @Argument RegisterSandboxPartnerApiClientInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        Set<String> scopes = input.scopes() == null ? Set.of() : new HashSet<>(input.scopes());
        int quota = input.quotaPerMinute() == null ? 60 : input.quotaPerMinute();
        return PartnerApiClientView.from(partnerApiReadinessService.registerSandboxClient(
                org,
                input.clientKeyId(),
                input.rawApiKeyMaterial(),
                scopes,
                quota,
                input.idempotencyKey()
        ));
    }

    @MutationMapping
    public PartnerWebhookSubscriptionView registerSandboxPartnerWebhook(
            @Argument RegisterSandboxPartnerWebhookInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        Set<String> events = input.eventTypes() == null ? Set.of() : new HashSet<>(input.eventTypes());
        return PartnerWebhookSubscriptionView.from(partnerApiReadinessService.registerSandboxWebhook(
                org,
                input.clientId(),
                input.targetUrl(),
                input.rawSigningSecret(),
                events,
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
                    Permission.ORG_READ.name()
            );
        }
        return user.userId();
    }
}
