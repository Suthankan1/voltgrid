package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.host.CommissioningAccessDeniedException;
import com.voltgrid.station.application.host.CommissioningActivationGate;
import com.voltgrid.station.application.host.CommissioningCaseService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.host.CommissioningActivationDecision;
import com.voltgrid.station.domain.host.CommissioningCase;
import com.voltgrid.station.domain.host.CommissioningCaseStatus;
import com.voltgrid.station.domain.host.CommissioningEvidence;
import com.voltgrid.station.domain.host.CommissioningEvidenceType;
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

@GraphQlTest(CommissioningGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class CommissioningGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private CommissioningCaseService commissioningCaseService;

    @MockitoBean
    private CommissioningActivationGate commissioningActivationGate;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-1");
        SecurityContext.set(new AuthenticatedUser("tech-1", "tech@voltgrid.lk", Set.of("ORG_ADMIN"), "org-1"));
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldEvaluateActivationWithoutWiringCommercialGate() {
        when(commissioningActivationGate.evaluate("org-1", "site-1"))
                .thenReturn(CommissioningActivationDecision.deny(
                        "NO_COMMISSIONING_CASE",
                        "No commissioning case for site site-1"
                ));

        graphQlTester.document("""
                query {
                  commissioningActivation(organizationId: "org-1", siteId: "site-1") {
                    allowed
                    reasonCode
                    detail
                    commercialActivationWired
                  }
                }
                """)
                .execute()
                .path("commissioningActivation.allowed").entity(Boolean.class).isEqualTo(false)
                .path("commissioningActivation.reasonCode").entity(String.class).isEqualTo("NO_COMMISSIONING_CASE")
                .path("commissioningActivation.commercialActivationWired").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-1", Permission.SITE_READ);
    }

    @Test
    void shouldOpenDraftVersion() {
        when(commissioningCaseService.openDraft(
                eq("org-1"), eq("site-1"), eq("site-commissioning"), any(), eq("tech-1")
        )).thenReturn(sampleDraft());

        graphQlTester.document("""
                mutation {
                  openCommissioningDraft(input: {
                    organizationId: "org-1"
                    siteId: "site-1"
                    caseKey: "site-commissioning"
                    capacityKw: 50
                  }) {
                    id
                    status
                    version
                    commercialActivationWired
                  }
                }
                """)
                .execute()
                .path("openCommissioningDraft.status").entity(String.class).isEqualTo("DRAFT")
                .path("openCommissioningDraft.version").entity(Integer.class).isEqualTo(1)
                .path("openCommissioningDraft.commercialActivationWired").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-1", Permission.SITE_MANAGE);
    }

    @Test
    void shouldDenySameUserAsReviewer() {
        when(commissioningCaseService.approve(eq("cc_1"), eq("tech-1"), any()))
                .thenThrow(new CommissioningAccessDeniedException("Reviewer must differ from technician"));

        graphQlTester.document("""
                mutation {
                  approveCommissioningCase(input: {
                    organizationId: "org-1"
                    caseId: "cc_1"
                  }) {
                    id
                  }
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> {
                    org.assertj.core.api.Assertions.assertThat(errors).hasSize(1);
                    org.assertj.core.api.Assertions.assertThat(errors.get(0).getExtensions())
                            .containsEntry("code", "COMMISSIONING_ACCESS_DENIED");
                });
    }

    @Test
    void shouldAttachEvidenceAsTechnician() {
        when(commissioningCaseService.attachEvidence(
                eq("cc_1"),
                eq(CommissioningEvidenceType.SITE_SURVEY),
                eq("https://evidence.example/survey"),
                eq("abc"),
                eq("tech-1")
        )).thenReturn(new CommissioningEvidence(
                "cev_1",
                "cc_1",
                CommissioningEvidenceType.SITE_SURVEY,
                "https://evidence.example/survey",
                "abc",
                "tech-1",
                Instant.parse("2026-12-01T12:00:00Z")
        ));

        graphQlTester.document("""
                mutation {
                  attachCommissioningEvidence(input: {
                    organizationId: "org-1"
                    caseId: "cc_1"
                    evidenceType: SITE_SURVEY
                    referenceUri: "https://evidence.example/survey"
                    contentSha256: "abc"
                  }) {
                    id
                    evidenceType
                    recordedBy
                  }
                }
                """)
                .execute()
                .path("attachCommissioningEvidence.evidenceType").entity(String.class).isEqualTo("SITE_SURVEY")
                .path("attachCommissioningEvidence.recordedBy").entity(String.class).isEqualTo("tech-1");
    }

    private static CommissioningCase sampleDraft() {
        Instant now = Instant.parse("2026-12-01T12:00:00Z");
        return new CommissioningCase(
                "cc_1",
                "org-1",
                "site-1",
                "site-commissioning",
                1,
                CommissioningCaseStatus.DRAFT,
                BigDecimal.valueOf(50),
                CommissioningCaseService.DEFAULT_CHECKLIST_VERSION,
                "tech-1",
                null,
                null,
                null,
                null,
                null,
                now,
                now,
                List.of()
        );
    }
}
