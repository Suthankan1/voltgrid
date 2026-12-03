package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.receipt.SessionReceiptIssuanceService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.receipt.ReceiptLifecycleStatus;
import com.voltgrid.station.domain.receipt.ReceiptPaymentStatus;
import com.voltgrid.station.domain.receipt.SessionReceipt;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.BillCalculation;
import com.voltgrid.station.domain.tariff.BillOutcome;
import com.voltgrid.station.domain.tariff.MeterQuality;
import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.domain.tariff.SessionUsage;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffComponentType;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(SessionReceiptGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class SessionReceiptGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private SessionReceiptIssuanceService receiptIssuanceService;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-1");
    }

    @Test
    void shouldDispatchDriverReceiptThroughSubjectScopedLookup() {
        when(receiptIssuanceService.requireDriverReceipt("org-1", "receipt_1")).thenReturn(issuedUnsettled());

        graphQlTester.document("""
                query {
                  driverSessionReceipt(organizationId: "org-1", receiptId: "receipt_1") {
                    id
                  }
                }
                """)
                .execute()
                .path("driverSessionReceipt.id").entity(String.class).isEqualTo("receipt_1");
    }

    @Test
    void shouldReadReceiptWithoutPaidInvoiceClaimWhenUnsettled() {
        when(receiptIssuanceService.requireReceipt("org-1", "receipt_1")).thenReturn(issuedUnsettled());

        graphQlTester.document("""
                query {
                  sessionReceipt(organizationId: "org-1", receiptId: "receipt_1") {
                    id
                    receiptNumber
                    lifecycleStatus
                    paymentStatus
                    totalLkr
                    paidInvoiceClaim
                    paymentCaptureEnabled
                  }
                }
                """)
                .execute()
                .path("sessionReceipt.id").entity(String.class).isEqualTo("receipt_1")
                .path("sessionReceipt.receiptNumber").entity(String.class).isEqualTo("VG-R-ORG1-2026-000001")
                .path("sessionReceipt.lifecycleStatus").entity(String.class).isEqualTo("ISSUED")
                .path("sessionReceipt.paymentStatus").entity(String.class).isEqualTo("UNSETTLED")
                .path("sessionReceipt.paidInvoiceClaim").entity(Boolean.class).isEqualTo(false)
                .path("sessionReceipt.paymentCaptureEnabled").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-1", Permission.RECEIPT_READ);
    }

    @Test
    void shouldIssueReceiptWithPaymentCaptureDisabled() {
        when(receiptIssuanceService.issueFromQuote(
                eq("org-1"),
                eq("STATION-1"),
                eq("tx-1"),
                eq("quote_1"),
                any(SessionUsage.class)
        )).thenReturn(issuedUnsettled());

        graphQlTester.document("""
                mutation {
                  issueSessionReceipt(input: {
                    organizationId: "org-1"
                    stationId: "STATION-1"
                    transactionId: "tx-1"
                    quoteId: "quote_1"
                    energyKwh: 10
                    durationMinutes: 30
                  }) {
                    id
                    lifecycleStatus
                    paymentStatus
                    paidInvoiceClaim
                    paymentCaptureEnabled
                    billOutcome
                  }
                }
                """)
                .execute()
                .path("issueSessionReceipt.id").entity(String.class).isEqualTo("receipt_1")
                .path("issueSessionReceipt.lifecycleStatus").entity(String.class).isEqualTo("ISSUED")
                .path("issueSessionReceipt.paymentStatus").entity(String.class).isEqualTo("UNSETTLED")
                .path("issueSessionReceipt.paidInvoiceClaim").entity(Boolean.class).isEqualTo(false)
                .path("issueSessionReceipt.paymentCaptureEnabled").entity(Boolean.class).isEqualTo(false)
                .path("issueSessionReceipt.billOutcome").entity(String.class).isEqualTo("CALCULATED");

        verify(tenantAuthorizationService).assertAuthorized("org-1", Permission.RECEIPT_ISSUE);
    }

    private static SessionReceipt issuedUnsettled() {
        Instant issuedAt = Instant.parse("2026-12-01T12:00:00Z");
        return new SessionReceipt(
                "receipt_1",
                "org-1",
                "VG-R-ORG1-2026-000001",
                1L,
                "STATION-1",
                "tx-1",
                null,
                1,
                "quote_1",
                "tariff_v1",
                "LKR",
                "Asia/Colombo",
                RoundingPolicy.HALF_UP_SCALE_2,
                ReceiptLifecycleStatus.ISSUED,
                ReceiptPaymentStatus.UNSETTLED,
                null,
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
                ),
                null,
                issuedAt,
                issuedAt,
                "admin"
        );
    }
}
