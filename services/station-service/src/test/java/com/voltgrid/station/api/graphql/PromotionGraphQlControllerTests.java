package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.promotion.PromotionService;
import com.voltgrid.station.application.promotion.PromotionStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.promotion.PromotionKind;
import com.voltgrid.station.domain.promotion.PromotionRule;
import com.voltgrid.station.domain.promotion.PromotionRuleStatus;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(PromotionGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class PromotionGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private PromotionService promotionService;

    @MockitoBean
    private PromotionStore promotionStore;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
        SecurityContext.set(new AuthenticatedUser("ops-1", "ops@voltgrid.lk", Set.of("ORG_ADMIN"), "org-a"));
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportLiveApplicationDisabled() {
        graphQlTester.document("""
                query {
                  promotionStatus(organizationId: "org-a") {
                    applicationMode
                    liveApplicationAllowed
                    sandboxPublishAllowed
                    historicBillMutationAllowed
                  }
                }
                """)
                .execute()
                .path("promotionStatus.applicationMode").entity(String.class).isEqualTo("DISABLED")
                .path("promotionStatus.liveApplicationAllowed").entity(Boolean.class).isEqualTo(false)
                .path("promotionStatus.sandboxPublishAllowed").entity(Boolean.class).isEqualTo(true)
                .path("promotionStatus.historicBillMutationAllowed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldPublishSandboxRuleWithoutLiveApplication() {
        PromotionRule rule = new PromotionRule(
                "promo_1", "org-a", "site-1", PromotionKind.OFF_PEAK,
                "Off-peak 20% evenings", new BigDecimal("20.00"),
                Instant.parse("2026-12-01T00:00:00Z"),
                Instant.parse("2026-12-31T00:00:00Z"),
                PromotionRuleStatus.PUBLISHED_SANDBOX, false,
                "Sandbox promotion published with driver disclosure; live application DISABLED",
                1,
                Instant.parse("2026-12-01T10:00:00Z"),
                Instant.parse("2026-12-01T10:00:00Z")
        );
        when(promotionService.publishSandboxRule(
                eq("org-a"), eq("site-1"), eq(PromotionKind.OFF_PEAK),
                eq("Off-peak 20% evenings"), eq(new BigDecimal("20.00")), any(), any()
        )).thenReturn(rule);

        graphQlTester.document("""
                mutation {
                  publishSandboxPromotion(input: {
                    organizationId: "org-a"
                    siteId: "site-1"
                    kind: OFF_PEAK
                    disclosureText: "Off-peak 20% evenings"
                    percentOff: "20.00"
                    effectiveFrom: "2026-12-01T00:00:00Z"
                    effectiveTo: "2026-12-31T00:00:00Z"
                  }) {
                    id
                    kind
                    liveApplicationAuthorized
                    status
                    disclosureText
                  }
                }
                """)
                .execute()
                .path("publishSandboxPromotion.id").entity(String.class).isEqualTo("promo_1")
                .path("publishSandboxPromotion.liveApplicationAuthorized").entity(Boolean.class).isEqualTo(false)
                .path("publishSandboxPromotion.status").entity(String.class).isEqualTo("PUBLISHED_SANDBOX");

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    @Test
    void shouldListOrgRules() {
        when(promotionStore.listByOrganization("org-a")).thenReturn(List.of(
                new PromotionRule(
                        "promo_1", "org-a", null, PromotionKind.IDLE_FEE_WAIVER,
                        "Idle fee waived", null,
                        Instant.parse("2026-12-01T00:00:00Z"), null,
                        PromotionRuleStatus.PUBLISHED_SANDBOX, false, "note", 1,
                        Instant.parse("2026-12-01T10:00:00Z"),
                        Instant.parse("2026-12-01T10:00:00Z")
                )
        ));

        graphQlTester.document("""
                query {
                  promotionRules(organizationId: "org-a") {
                    id
                    kind
                    liveApplicationAuthorized
                  }
                }
                """)
                .execute()
                .path("promotionRules[0].id").entity(String.class).isEqualTo("promo_1")
                .path("promotionRules[0].liveApplicationAuthorized").entity(Boolean.class).isEqualTo(false);
    }
}
