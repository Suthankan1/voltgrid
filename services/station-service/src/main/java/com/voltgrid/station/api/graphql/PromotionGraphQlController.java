package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.promotion.PromotionService;
import com.voltgrid.station.application.promotion.PromotionStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.promotion.PromotionKind;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * PAY-07 promotion GraphQL surface.
 * Live application stays DISABLED; sandbox publish + disclosure only.
 */
@Controller
public class PromotionGraphQlController {

    private final PromotionService promotionService;
    private final PromotionStore promotionStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public PromotionGraphQlController(
            PromotionService promotionService,
            PromotionStore promotionStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.promotionService = promotionService;
        this.promotionStore = promotionStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public PromotionStatusView promotionStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return PromotionStatusView.current();
    }

    @QueryMapping
    public List<PromotionRuleView> promotionRules(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return promotionStore.listByOrganization(org).stream()
                .map(PromotionRuleView::from)
                .toList();
    }

    @QueryMapping
    public PromotionRuleView promotionRule(
            @Argument String organizationId,
            @Argument String ruleId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return promotionStore.findById(ruleId)
                .filter(rule -> rule.organizationId().equals(org))
                .map(PromotionRuleView::from)
                .orElse(null);
    }

    @MutationMapping
    public PromotionRuleView publishSandboxPromotion(@Argument PublishSandboxPromotionInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        PromotionKind kind = parseKind(input.kind());
        BigDecimal percent = null;
        if (input.percentOff() != null && !input.percentOff().isBlank()) {
            percent = new BigDecimal(input.percentOff().trim());
        }
        Instant effectiveTo = input.effectiveTo() == null || input.effectiveTo().isBlank()
                ? null
                : Instant.parse(input.effectiveTo());
        return PromotionRuleView.from(promotionService.publishSandboxRule(
                org,
                input.siteId(),
                kind,
                input.disclosureText(),
                percent,
                Instant.parse(input.effectiveFrom()),
                effectiveTo
        ));
    }

    private static PromotionKind parseKind(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("kind is required");
        }
        try {
            return PromotionKind.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported promotion kind: " + raw);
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
