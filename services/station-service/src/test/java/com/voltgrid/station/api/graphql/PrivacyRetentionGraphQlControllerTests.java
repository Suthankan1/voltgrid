package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.StationDataRetentionService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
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

import java.time.Duration;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(PrivacyRetentionGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class PrivacyRetentionGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private StationDataRetentionService stationDataRetentionService;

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
    void shouldReportDestructivePurgeDisabled() {
        graphQlTester.document("""
                query {
                  privacyRetentionStatus(organizationId: "org-a") {
                    counselVerificationMode
                    destructivePersonalDataPurgeAllowed
                    dryRunAllowed
                    inventoryDocumented
                  }
                }
                """)
                .execute()
                .path("privacyRetentionStatus.destructivePersonalDataPurgeAllowed").entity(Boolean.class).isEqualTo(false)
                .path("privacyRetentionStatus.dryRunAllowed").entity(Boolean.class).isEqualTo(true);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.AUDIT_READ);
    }

    @Test
    void shouldDryRunWithoutDeleting() {
        when(stationDataRetentionService.dryRunPublishedOutboxEvents(eq(Duration.ofHours(24))))
                .thenReturn(7L);

        graphQlTester.document("""
                query {
                  dryRunPublishedOutboxRetention(organizationId: "org-a", retentionWindowHours: 24) {
                    candidateCount
                    rowsDeleted
                    dataset
                  }
                }
                """)
                .execute()
                .path("dryRunPublishedOutboxRetention.candidateCount").entity(Integer.class).isEqualTo(7)
                .path("dryRunPublishedOutboxRetention.rowsDeleted").entity(Boolean.class).isEqualTo(false)
                .path("dryRunPublishedOutboxRetention.dataset").entity(String.class).isEqualTo("PUBLISHED_OUTBOX_EVENTS");
    }
}
