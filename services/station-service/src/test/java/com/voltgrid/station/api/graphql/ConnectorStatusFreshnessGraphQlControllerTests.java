package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.freshness.ConnectorStatusFreshnessEvaluator;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.Permission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(ConnectorStatusFreshnessGraphQlController.class)
@Import({StationGraphQlExceptionHandler.class, ConnectorStatusFreshnessGraphQlControllerTests.FreshnessTestConfig.class})
class ConnectorStatusFreshnessGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
    }

    @Test
    void shouldReportFailClosedFreshnessPolicy() {
        graphQlTester.document("""
                query {
                  connectorStatusFreshnessPolicy(organizationId: "org-a") {
                    staleAfterSeconds
                    maxFutureSkewSeconds
                    commercialActivationWired
                    staleCountsAsAvailable
                  }
                }
                """)
                .execute()
                .path("connectorStatusFreshnessPolicy.staleAfterSeconds").entity(Integer.class).isEqualTo(600)
                .path("connectorStatusFreshnessPolicy.maxFutureSkewSeconds").entity(Integer.class).isEqualTo(120)
                .path("connectorStatusFreshnessPolicy.commercialActivationWired").entity(Boolean.class).isEqualTo(false)
                .path("connectorStatusFreshnessPolicy.staleCountsAsAvailable").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.STATION_READ);
    }

    @TestConfiguration
    static class FreshnessTestConfig {
        @Bean
        ConnectorStatusFreshnessEvaluator connectorStatusFreshnessEvaluator() {
            return new ConnectorStatusFreshnessEvaluator(600, 120);
        }
    }
}
