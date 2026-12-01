package com.voltgrid.station.application.refund;

import com.voltgrid.station.application.ledger.FinancialLedgerService;
import com.voltgrid.station.application.receipt.SessionReceiptIssuanceService;
import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.tariff.TariffBillCalculator;
import com.voltgrid.station.domain.receipt.ReceiptLifecycleStatus;
import com.voltgrid.station.domain.receipt.ReceiptPaymentStatus;
import com.voltgrid.station.domain.receipt.SessionReceipt;
import com.voltgrid.station.domain.refund.ProviderPayoutStatus;
import com.voltgrid.station.domain.refund.RefundRequest;
import com.voltgrid.station.domain.refund.RefundStatus;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.domain.tariff.SessionUsage;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffComponentType;
import com.voltgrid.station.infrastructure.persistence.jpa.RefundRequestEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.RefundRequestJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefundRequestServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T06:15:00Z");

    @Mock
    private RefundRequestJpaRepository refunds;
    @Mock
    private SessionReceiptIssuanceService receipts;
    @Mock
    private FinancialLedgerService ledger;
    @Mock
    private TenantAuthorizationService authorization;
    @Mock
    private AdministrativeAuditService audit;

    private RefundRequestService service;

    @BeforeEach
    void setUp() {
        service = new RefundRequestService(
                refunds, receipts, ledger, authorization, audit,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void approvesLocalPartialRefundWithoutProviderPayout() {
        when(refunds.findByOrganizationIdAndIdempotencyKey("org-1", "idem-1"))
                .thenReturn(Optional.empty());
        when(receipts.requireReceipt("org-1", "receipt_1")).thenReturn(issuedReceipt(new BigDecimal("300.00")));
        when(refunds.sumOpenOrApprovedAmount("org-1", "receipt_1")).thenReturn(BigDecimal.ZERO);
        when(ledger.recordBalancedPair(any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn("lg_refund");
        when(refunds.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RefundRequest refund = service.requestRefund(
                "org-1", "receipt_1", new BigDecimal("50.00"), "CUSTOMER_DISPUTE", "idem-1"
        );

        assertThat(refund.status()).isEqualTo(RefundStatus.APPROVED_LOCAL);
        assertThat(refund.providerPayoutStatus()).isEqualTo(ProviderPayoutStatus.DISABLED);
        assertThat(refund.amountLkr()).isEqualByComparingTo("50.00");
        verify(authorization).assertAuthorized("org-1", Permission.REFUND_MANAGE);
        verify(ledger).recordBalancedPair(
                eq("org-1"),
                eq(FinancialLedgerService.ACCOUNT_REFUND_LIABILITY),
                eq(FinancialLedgerService.ACCOUNT_REVENUE),
                eq(new BigDecimal("50.00")),
                eq("REFUND"),
                any(),
                eq("STATION-1"),
                eq("tx-1"),
                eq("receipt_1"),
                eq("refund:idem-1")
        );
    }

    @Test
    void rejectsOverRefund() {
        when(refunds.findByOrganizationIdAndIdempotencyKey("org-1", "idem-2"))
                .thenReturn(Optional.empty());
        when(receipts.requireReceipt("org-1", "receipt_1")).thenReturn(issuedReceipt(new BigDecimal("100.00")));
        when(refunds.sumOpenOrApprovedAmount("org-1", "receipt_1")).thenReturn(new BigDecimal("80.00"));

        assertThatThrownBy(() -> service.requestRefund(
                "org-1", "receipt_1", new BigDecimal("30.00"), "PARTIAL", "idem-2"
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exceed receipt total");
        verify(refunds, never()).save(any());
    }

    @Test
    void idempotentReplayReturnsExisting() {
        RefundRequestEntity existing = new RefundRequestEntity(
                "refund_existing", "org-1", "receipt_1", "STATION-1", "tx-1",
                new BigDecimal("20.00"), "LKR", "APPROVED_LOCAL", "DUP", "DISABLED",
                "lg_1", "idem-dup", "finance"
        );
        when(refunds.findByOrganizationIdAndIdempotencyKey("org-1", "idem-dup"))
                .thenReturn(Optional.of(existing));

        RefundRequest refund = service.requestRefund(
                "org-1", "receipt_1", new BigDecimal("20.00"), "DUP", "idem-dup"
        );

        assertThat(refund.id()).isEqualTo("refund_existing");
        verify(ledger, never()).recordBalancedPair(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void unauthorizedIsDeniedAndAudited() {
        doThrow(TenantAccessDeniedException.of(
                "denied", "ACCESS_DENIED", "org-1", "ORGANIZATION", "org-1", "REFUND_MANAGE"
        )).when(authorization).assertAuthorized("org-1", Permission.REFUND_MANAGE);

        assertThatThrownBy(() -> service.requestRefund(
                "org-1", "receipt_1", new BigDecimal("10.00"), "X", "idem-x"
        )).isInstanceOf(TenantAccessDeniedException.class);
        verify(audit).recordDeniedEvent(
                eq("REFUND_REQUEST"), any(), eq("USER"), eq("org-1"), eq("REFUND"),
                eq("receipt_1"), eq("REQUEST"), any(), eq(null)
        );
    }

    private static SessionReceipt issuedReceipt(BigDecimal total) {
        var usage = SessionUsage.estimate(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO);
        var components = List.of(new TariffComponent(TariffComponentType.SESSION, total, null));
        var bill = new TariffBillCalculator().calculate(components, usage, RoundingPolicy.HALF_UP_SCALE_2);
        return new SessionReceipt(
                "receipt_1", "org-1", "VG-R-ORG1-2026-000001", 1L, "STATION-1", "tx-1",
                "site-1", 1, "quote_1", "tariff_1", "LKR", "Asia/Colombo",
                RoundingPolicy.HALF_UP_SCALE_2, ReceiptLifecycleStatus.ISSUED,
                ReceiptPaymentStatus.UNSETTLED, null, components, usage, bill, null,
                NOW, NOW, "finance"
        );
    }
}
