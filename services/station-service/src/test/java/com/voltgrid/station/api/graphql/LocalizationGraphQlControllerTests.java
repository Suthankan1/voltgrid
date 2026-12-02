package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.localization.LocalizationCatalogService;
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

import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(LocalizationGraphQlController.class)
@Import({StationGraphQlExceptionHandler.class, LocalizationCatalogService.class})
class LocalizationGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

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
    void shouldReportNativeReviewUnverified() {
        graphQlTester.document("""
                query {
                  localizationStatus(organizationId: "org-a") {
                    translationReviewStatus
                    nativeReviewClaimed
                    defaultLocale
                    supportedLocales
                  }
                }
                """)
                .execute()
                .path("localizationStatus.translationReviewStatus").entity(String.class)
                .isEqualTo("UNVERIFIED_BY_NATIVE_REVIEW")
                .path("localizationStatus.nativeReviewClaimed").entity(Boolean.class).isEqualTo(false)
                .path("localizationStatus.defaultLocale").entity(String.class).isEqualTo("en")
                .path("localizationStatus.supportedLocales").entityList(String.class)
                .containsExactly("en", "si", "ta");

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldReturnSinhalaCatalogEntries() {
        graphQlTester.document("""
                query {
                  localizationCatalog(organizationId: "org-a", locale: "si") {
                    key
                    locale
                    text
                  }
                }
                """)
                .execute()
                .path("localizationCatalog[0].locale").entity(String.class).isEqualTo("si")
                .path("localizationCatalog").entityList(Object.class).hasSize(15);
    }

    @Test
    void shouldFallbackUnknownLocaleToEnglish() {
        graphQlTester.document("""
                query {
                  resolveLocalizationLocale(organizationId: "org-a", preferredLocale: "fr-FR")
                }
                """)
                .execute()
                .path("resolveLocalizationLocale").entity(String.class).isEqualTo("en");
    }
}
