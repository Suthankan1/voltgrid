package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.accessibility.AccessibilitySurveyService;
import com.voltgrid.station.application.accessibility.AccessibilitySurveyStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.accessibility.AccessibilityAttributeValue;
import com.voltgrid.station.domain.accessibility.SiteAccessibilitySurvey;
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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(AccessibilitySurveyGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class AccessibilitySurveyGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private AccessibilitySurveyService accessibilitySurveyService;

    @MockitoBean
    private AccessibilitySurveyStore accessibilitySurveyStore;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @MockitoBean
    private Clock clock;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
        SecurityContext.set(new AuthenticatedUser("ops-1", "ops@voltgrid.lk", Set.of("ORG_ADMIN"), "org-a"));
        when(clock.instant()).thenReturn(Instant.parse("2026-12-01T12:00:00Z"));
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportInferenceDisabled() {
        graphQlTester.document("""
                query {
                  accessibilitySurveyStatus(organizationId: "org-a") {
                    inferenceMode
                    inferenceAllowed
                    surveyRecordingAllowed
                    unknownDistinctFromNo
                  }
                }
                """)
                .execute()
                .path("accessibilitySurveyStatus.inferenceMode").entity(String.class).isEqualTo("DISABLED")
                .path("accessibilitySurveyStatus.inferenceAllowed").entity(Boolean.class).isEqualTo(false)
                .path("accessibilitySurveyStatus.unknownDistinctFromNo").entity(Boolean.class).isEqualTo(true);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldRecordSurveyWithoutInference() {
        SiteAccessibilitySurvey survey = sampleSurvey();
        when(accessibilitySurveyService.recordSurvey(
                eq("org-a"), eq("site-1"), eq(Instant.parse("2026-11-01T00:00:00Z")),
                eq("FIELD"), eq("ops-1"),
                eq(AccessibilityAttributeValue.VERIFIED_YES),
                eq(AccessibilityAttributeValue.UNKNOWN),
                eq(AccessibilityAttributeValue.VERIFIED_YES),
                eq(AccessibilityAttributeValue.VERIFIED_YES),
                eq(AccessibilityAttributeValue.UNKNOWN),
                eq(AccessibilityAttributeValue.VERIFIED_NO),
                eq("Ramp present")
        )).thenReturn(survey);

        graphQlTester.document("""
                mutation {
                  recordAccessibilitySurvey(input: {
                    organizationId: "org-a"
                    siteId: "site-1"
                    surveyAt: "2026-11-01T00:00:00Z"
                    source: "FIELD"
                    wheelchairAccess: VERIFIED_YES
                    accessibleParking: UNKNOWN
                    connectorReach: VERIFIED_YES
                    approachPath: VERIFIED_YES
                    lighting: UNKNOWN
                    assistanceAvailable: VERIFIED_NO
                    notes: "Ramp present"
                  }) {
                    id
                    wheelchairAccess
                    accessibleParking
                    status
                  }
                }
                """)
                .execute()
                .path("recordAccessibilitySurvey.id").entity(String.class).isEqualTo("a11y_1")
                .path("recordAccessibilitySurvey.wheelchairAccess").entity(String.class).isEqualTo("VERIFIED_YES")
                .path("recordAccessibilitySurvey.accessibleParking").entity(String.class).isEqualTo("UNKNOWN");

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    @Test
    void shouldListVerifiedWheelchairSites() {
        when(accessibilitySurveyService.filterVerifiedWheelchairAccess("org-a", false))
                .thenReturn(List.of(sampleSurvey()));

        graphQlTester.document("""
                query {
                  verifiedWheelchairAccessibleSites(organizationId: "org-a") {
                    id
                    wheelchairAccess
                  }
                }
                """)
                .execute()
                .path("verifiedWheelchairAccessibleSites[0].id").entity(String.class).isEqualTo("a11y_1");
    }

    @Test
    void shouldLoadActiveSiteSurvey() {
        when(accessibilitySurveyStore.findActiveBySite("org-a", "site-1"))
                .thenReturn(Optional.of(sampleSurvey()));

        graphQlTester.document("""
                query {
                  siteAccessibilitySurvey(organizationId: "org-a", siteId: "site-1") {
                    id
                    stale
                  }
                }
                """)
                .execute()
                .path("siteAccessibilitySurvey.id").entity(String.class).isEqualTo("a11y_1")
                .path("siteAccessibilitySurvey.stale").entity(Boolean.class).isEqualTo(false);
    }

    private static SiteAccessibilitySurvey sampleSurvey() {
        Instant now = Instant.parse("2026-11-01T00:00:00Z");
        return new SiteAccessibilitySurvey(
                "a11y_1", "org-a", "site-1", now, "FIELD", "ops-1",
                AccessibilityAttributeValue.VERIFIED_YES,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.VERIFIED_YES,
                AccessibilityAttributeValue.VERIFIED_YES,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.VERIFIED_NO,
                "Ramp present", "ACTIVE", now
        );
    }
}
