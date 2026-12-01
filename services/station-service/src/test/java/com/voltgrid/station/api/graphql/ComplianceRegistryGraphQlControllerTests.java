package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.compliance.CommercialActivationGate;
import com.voltgrid.station.application.compliance.LegalSourceRegistry;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.compliance.CommercialActivationDecision;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.infrastructure.persistence.jpa.ComplianceAuthorityRecordEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ComplianceAuthorityRecordJpaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(ComplianceRegistryGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class ComplianceRegistryGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private CommercialActivationGate commercialActivationGate;

    @MockitoBean
    private ComplianceAuthorityRecordJpaRepository complianceAuthorityRecords;

    @MockitoBean
    private LegalSourceRegistry legalSourceRegistry;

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
    void shouldReportCounselUnverifiedByDefault() {
        graphQlTester.document("""
                query {
                  complianceRegistryStatus(organizationId: "org-a") {
                    counselVerificationMode
                    counselVerifiedSourcesPresent
                    commercialActivationAllowedByDefault
                    registryReadsAllowed
                  }
                }
                """)
                .execute()
                .path("complianceRegistryStatus.counselVerificationMode").entity(String.class)
                .isEqualTo("UNVERIFIED_BY_DEFAULT")
                .path("complianceRegistryStatus.commercialActivationAllowedByDefault").entity(Boolean.class)
                .isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldListAuthorityRecordsWithUnverifiedFlag() {
        when(complianceAuthorityRecords.findByOrganizationIdOrderByTypeAndVersionDesc("org-a"))
                .thenReturn(List.of(sampleRecord()));
        when(legalSourceRegistry.isCounselVerified("src-1")).thenReturn(false);

        graphQlTester.document("""
                query {
                  complianceAuthorityRecords(organizationId: "org-a") {
                    id
                    authorityType
                    legalSourceCounselVerified
                    reviewStatus
                  }
                }
                """)
                .execute()
                .path("complianceAuthorityRecords[0].id").entity(String.class).isEqualTo("car_1")
                .path("complianceAuthorityRecords[0].legalSourceCounselVerified").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldEvaluateCommercialActivationDenied() {
        when(commercialActivationGate.evaluateOrganization("org-a"))
                .thenReturn(CommercialActivationDecision.deny("LEGAL_SOURCE_UNVERIFIED", "unverified"));

        graphQlTester.document("""
                query {
                  evaluateCommercialActivation(organizationId: "org-a") {
                    allowed
                    reasonCode
                  }
                }
                """)
                .execute()
                .path("evaluateCommercialActivation.allowed").entity(Boolean.class).isEqualTo(false)
                .path("evaluateCommercialActivation.reasonCode").entity(String.class)
                .isEqualTo("LEGAL_SOURCE_UNVERIFIED");
    }

    @Test
    void shouldReturnSingleRecord() {
        when(complianceAuthorityRecords.findById("car_1")).thenReturn(Optional.of(sampleRecord()));
        when(legalSourceRegistry.isCounselVerified("src-1")).thenReturn(false);

        graphQlTester.document("""
                query {
                  complianceAuthorityRecord(organizationId: "org-a", recordId: "car_1") {
                    id
                    issuer
                  }
                }
                """)
                .execute()
                .path("complianceAuthorityRecord.issuer").entity(String.class).isEqualTo("PUCSL");
    }

    private static ComplianceAuthorityRecordEntity sampleRecord() {
        return new ComplianceAuthorityRecordEntity(
                "car_1", "org-a", null, null,
                "CPO_AUTHORITY", "PUCSL", "evidence://1", "src-1",
                Instant.parse("2026-01-01T00:00:00Z"), Instant.parse("2027-01-01T00:00:00Z"),
                "ACTIVE", "reviewer-1", 1, null
        );
    }
}
