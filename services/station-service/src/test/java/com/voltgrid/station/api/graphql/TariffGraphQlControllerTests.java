package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.tariff.TariffQuoteService;
import com.voltgrid.station.application.tariff.TariffVersionLifecycleService;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.BillCalculation;
import com.voltgrid.station.domain.tariff.BillOutcome;
import com.voltgrid.station.domain.tariff.QuoteSnapshot;
import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.domain.tariff.SessionUsage;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffComponentType;
import com.voltgrid.station.domain.tariff.TariffScope;
import com.voltgrid.station.domain.tariff.TariffStatus;
import com.voltgrid.station.domain.tariff.TariffVersion;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@GraphQlTest(TariffGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class TariffGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private TariffVersionLifecycleService tariffLifecycleService;

    @MockitoBean
    private TariffQuoteService tariffQuoteService;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-1");
    }

    @Test
    void shouldListTariffVersions() {
        when(tariffLifecycleService.listOrganizationTariffs("org-1")).thenReturn(List.of(
                new TariffVersion(
                        "tariff_v1",
                        "org-1",
                        null,
                        null,
                        null,
                        TariffScope.ORGANIZATION,
                        1,
                        "LKR",
                        "Asia/Colombo",
                        RoundingPolicy.HALF_UP_SCALE_2,
                        Instant.parse("2026-12-01T00:00:00Z"),
                        null,
                        TariffStatus.ACTIVE,
                        List.of(new TariffComponent(TariffComponentType.ENERGY_KWH, new BigDecimal("80.00"), null)),
                        "admin",
                        Instant.parse("2026-12-01T00:00:00Z")
                )
        ));

        graphQlTester.document("""
                query {
                  tariffVersions(organizationId: "org-1") {
                    id
                    currency
                    status
                    components { type unitPriceLkr }
                  }
                }
                """)
                .execute()
                .path("tariffVersions[0].id").entity(String.class).isEqualTo("tariff_v1")
                .path("tariffVersions[0].currency").entity(String.class).isEqualTo("LKR")
                .path("tariffVersions[0].status").entity(String.class).isEqualTo("ACTIVE");
    }

    @Test
    void shouldCreateQuoteWithPaymentCaptureDisabled() {
        Instant quotedAt = Instant.parse("2026-12-01T04:45:00Z");
        when(tariffQuoteService.quote(eq("org-1"), isNull(), isNull(), isNull(), any(SessionUsage.class)))
                .thenReturn(new QuoteSnapshot(
                        "quote_1",
                        "org-1",
                        null,
                        null,
                        null,
                        "tariff_v1",
                        quotedAt,
                        "Asia/Colombo",
                        "LKR",
                        RoundingPolicy.HALF_UP_SCALE_2,
                        List.of(new TariffComponent(TariffComponentType.ENERGY_KWH, new BigDecimal("80.00"), null)),
                        SessionUsage.estimate(new BigDecimal("10"), new BigDecimal("30"), BigDecimal.ZERO),
                        new BillCalculation(
                                BillOutcome.CALCULATED,
                                null,
                                List.of(),
                                new BigDecimal("800.00"),
                                new BigDecimal("0.00"),
                                new BigDecimal("800.00"),
                                RoundingPolicy.HALF_UP_SCALE_2
                        )
                ));

        graphQlTester.document("""
                mutation {
                  createTariffQuote(input: {
                    organizationId: "org-1"
                    energyKwh: 10
                    durationMinutes: 30
                  }) {
                    id
                    currency
                    totalLkr
                    billOutcome
                    paymentCaptureEnabled
                  }
                }
                """)
                .execute()
                .path("createTariffQuote.id").entity(String.class).isEqualTo("quote_1")
                .path("createTariffQuote.currency").entity(String.class).isEqualTo("LKR")
                .path("createTariffQuote.billOutcome").entity(String.class).isEqualTo("CALCULATED")
                .path("createTariffQuote.paymentCaptureEnabled").entity(Boolean.class).isEqualTo(false);

        org.mockito.Mockito.verify(tenantAuthorizationService)
                .assertAuthorized("org-1", Permission.TARIFF_READ);
    }
}
