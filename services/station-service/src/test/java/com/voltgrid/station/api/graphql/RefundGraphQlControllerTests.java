package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.refund.RefundRequestService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.refund.ProviderPayoutStatus;
import com.voltgrid.station.domain.refund.RefundRequest;
import com.voltgrid.station.domain.refund.RefundStatus;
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

@GraphQlTest(RefundGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class RefundGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private RefundRequestService refundRequestService;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
        SecurityContext.set(new AuthenticatedUser("fin-1", "fin@voltgrid.lk", Set.of("ORG_ADMIN"), "org-a"));
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportProviderPayoutDisabled() {
        graphQlTester.document("""
                query {
                  refundProviderStatus(organizationId: "org-a") {
                    providerPayoutStatus
                    providerPayoutEnabled
                  }
                }
                """)
                .execute()
                .path("refundProviderStatus.providerPayoutStatus").entity(String.class).isEqualTo("DISABLED")
                .path("refundProviderStatus.providerPayoutEnabled").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.REFUND_MANAGE);
    }

    @Test
    void shouldRequestLocalRefundWithoutFundsTransfer() {
        when(refundRequestService.requestRefund(
                eq("org-a"), eq("rcpt_1"), any(), eq("CUSTOMER_COMPLAINT"), eq("idem-r1")
        )).thenReturn(sample());

        graphQlTester.document("""
                mutation {
                  requestRefund(input: {
                    organizationId: "org-a"
                    receiptId: "rcpt_1"
                    amountLkr: 250.50
                    reasonCode: "CUSTOMER_COMPLAINT"
                    idempotencyKey: "idem-r1"
                  }) {
                    id
                    status
                    providerPayoutStatus
                    fundsTransferred
                  }
                }
                """)
                .execute()
                .path("requestRefund.id").entity(String.class).isEqualTo("refund_1")
                .path("requestRefund.status").entity(String.class).isEqualTo("APPROVED_LOCAL")
                .path("requestRefund.providerPayoutStatus").entity(String.class).isEqualTo("DISABLED")
                .path("requestRefund.fundsTransferred").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldListRefundsForReceipt() {
        when(refundRequestService.listForReceipt("org-a", "rcpt_1")).thenReturn(List.of(sample()));

        graphQlTester.document("""
                query {
                  refundRequests(organizationId: "org-a", receiptId: "rcpt_1") {
                    id
                    fundsTransferred
                  }
                }
                """)
                .execute()
                .path("refundRequests[0].id").entity(String.class).isEqualTo("refund_1")
                .path("refundRequests[0].fundsTransferred").entity(Boolean.class).isEqualTo(false);
    }

    private static RefundRequest sample() {
        return new RefundRequest(
                "refund_1", "org-a", "rcpt_1", "st-1", "tx-1",
                new BigDecimal("250.50"), "LKR",
                RefundStatus.APPROVED_LOCAL,
                "CUSTOMER_COMPLAINT",
                ProviderPayoutStatus.DISABLED,
                "lg_1",
                "idem-r1",
                Instant.parse("2026-12-01T10:00:00Z"),
                "fin-1"
        );
    }
}
