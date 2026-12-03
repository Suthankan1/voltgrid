package com.voltgrid.station.application.receipt;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.tariff.TariffBillCalculator;
import com.voltgrid.station.application.tariff.TariffJsonCodec;
import com.voltgrid.station.application.tariff.TariffQuoteService;
import com.voltgrid.station.domain.receipt.ReceiptLifecycleStatus;
import com.voltgrid.station.domain.receipt.ReceiptPaymentStatus;
import com.voltgrid.station.domain.receipt.SessionReceipt;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.BillCalculation;
import com.voltgrid.station.domain.tariff.BillOutcome;
import com.voltgrid.station.domain.tariff.MeterQuality;
import com.voltgrid.station.domain.tariff.QuoteSnapshot;
import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.domain.tariff.SessionUsage;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffComponentType;
import com.voltgrid.station.domain.tariff.TariffVersion;
import com.voltgrid.station.infrastructure.persistence.jpa.DriverSessionOwnershipJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SessionReceiptEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SessionReceiptJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SessionReceiptSequenceEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SessionReceiptSequenceJpaRepository;
import org.junit.jupiter.api.AfterEach;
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
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessionReceiptIssuanceServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T05:30:00Z");

    @Mock
    private SessionReceiptJpaRepository receipts;
    @Mock
    private SessionReceiptSequenceJpaRepository sequences;
    @Mock
    private DriverSessionOwnershipJpaRepository sessionOwnership;
    @Mock
    private TariffQuoteService quotes;
    @Mock
    private TenantAuthorizationService authorization;
    @Mock
    private AdministrativeAuditService audit;

    private SessionReceiptIssuanceService service;
    private TariffJsonCodec codec;

    @BeforeEach
    void setUp() {
        codec = new TariffJsonCodec();
        service = new SessionReceiptIssuanceService(
                receipts,
                sessionOwnership,
                sequences,
                new SessionReceiptMapper(codec),
                quotes,
                new TariffBillCalculator(),
                authorization,
                audit,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void issuesImmutableUnsettledReceiptFromQuoteComponents() {
        stubNoExisting();
        when(sequences.findForUpdate("org-1")).thenReturn(Optional.of(new SessionReceiptSequenceEntity("org-1", 1L)));
        when(sequences.save(any(SessionReceiptSequenceEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(quotes.requireQuote("org-1", "quote_1")).thenReturn(quote());
        when(receipts.save(any(SessionReceiptEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        SessionUsage actual = SessionUsage.estimate(new BigDecimal("2.5"), new BigDecimal("30"), BigDecimal.ZERO);
        SessionReceipt receipt = service.issueFromQuote("org-1", "STATION-1", "tx-1", "quote_1", actual);

        assertThat(receipt.lifecycleStatus()).isEqualTo(ReceiptLifecycleStatus.ISSUED);
        assertThat(receipt.paymentStatus()).isEqualTo(ReceiptPaymentStatus.UNSETTLED);
        assertThat(receipt.paymentIntentId()).isNull();
        assertThat(receipt.isPaidInvoiceClaim()).isFalse();
        assertThat(receipt.bill().totalLkr()).isEqualByComparingTo("300.00");
        assertThat(receipt.receiptNumber()).startsWith("VG-R-ORG1-2026-");
        verify(authorization).assertAuthorized("org-1", Permission.RECEIPT_ISSUE);
        verify(audit).recordEvent(
                eq("SESSION_RECEIPT_ISSUE"),
                any(),
                eq("USER"),
                eq("org-1"),
                eq("RECEIPT"),
                eq(receipt.id()),
                eq("ISSUE"),
                eq("SUCCESS"),
                eq(null),
                any()
        );
    }

    @Test
    void laterTariffPriceChangeDoesNotAffectIssuedReceiptTotal() {
        stubNoExisting();
        when(sequences.findForUpdate("org-1")).thenReturn(Optional.of(new SessionReceiptSequenceEntity("org-1", 3L)));
        when(sequences.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(quotes.requireQuote("org-1", "quote_1")).thenReturn(quote());
        when(receipts.save(any(SessionReceiptEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        SessionUsage actual = SessionUsage.estimate(new BigDecimal("2.5"), new BigDecimal("0"), BigDecimal.ZERO);
        SessionReceipt receipt = service.issueFromQuote("org-1", "STATION-1", "tx-9", "quote_1", actual);

        // Frozen quote: 2.5 * 80 + session 100 = 300. Live edit of unit price must not rewrite receipt.
        BillCalculation fromLiveEdit = new TariffBillCalculator().calculate(
                List.of(
                        new TariffComponent(TariffComponentType.ENERGY_KWH, new BigDecimal("999.00"), null),
                        new TariffComponent(TariffComponentType.SESSION, new BigDecimal("100.00"), null)
                ),
                actual,
                RoundingPolicy.HALF_UP_SCALE_2
        );
        assertThat(receipt.bill().totalLkr()).isEqualByComparingTo("300.00");
        assertThat(fromLiveEdit.totalLkr()).isEqualByComparingTo("2597.50");
        assertThat(receipt.bill().totalLkr()).isNotEqualByComparingTo(fromLiveEdit.totalLkr());
    }

    @Test
    void missingMeterCreatesPendingNotFabricatedFinal() {
        stubNoExisting();
        when(sequences.findForUpdate("org-1")).thenReturn(Optional.of(new SessionReceiptSequenceEntity("org-1", 1L)));
        when(sequences.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(quotes.requireQuote("org-1", "quote_1")).thenReturn(quote());
        when(receipts.save(any(SessionReceiptEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        SessionUsage bad = new SessionUsage(
                null, new BigDecimal("10"), BigDecimal.ZERO, BigDecimal.ONE, MeterQuality.MISSING
        );
        SessionReceipt receipt = service.issueFromQuote("org-1", "STATION-1", "tx-2", "quote_1", bad);

        assertThat(receipt.lifecycleStatus()).isEqualTo(ReceiptLifecycleStatus.PENDING);
        assertThat(receipt.issuedAt()).isNull();
        assertThat(receipt.bill().outcome()).isEqualTo(BillOutcome.NEEDS_REVIEW);
        assertThat(receipt.paymentStatus()).isEqualTo(ReceiptPaymentStatus.UNSETTLED);
    }

    @Test
    void duplicateIssueReturnsExistingIssuedReceipt() {
        SessionReceiptEntity existing = issuedEntity();
        when(receipts.findByOrganizationIdAndStationIdAndTransactionIdAndLifecycleStatusAndAdjustsReceiptIdIsNull(
                "org-1", "STATION-1", "tx-1", "ISSUED"
        )).thenReturn(Optional.of(existing));

        SessionReceipt receipt = service.issueFromQuote(
                "org-1",
                "STATION-1",
                "tx-1",
                "quote_1",
                SessionUsage.estimate(new BigDecimal("1"), BigDecimal.ZERO, BigDecimal.ZERO)
        );

        assertThat(receipt.id()).isEqualTo(existing.getId());
        verify(receipts, never()).save(any());
        verify(quotes, never()).requireQuote(any(), any());
    }

    @Test
    void unauthorizedIssueIsDeniedAndAudited() {
        doThrow(TenantAccessDeniedException.of(
                "Organization permission denied",
                "ACCESS_DENIED",
                "org-1",
                "ORGANIZATION",
                "org-1",
                "RECEIPT_ISSUE"
        )).when(authorization).assertAuthorized("org-1", Permission.RECEIPT_ISSUE);

        assertThatThrownBy(() -> service.issueFromQuote(
                "org-1",
                "STATION-1",
                "tx-1",
                "quote_1",
                SessionUsage.estimate(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO)
        )).isInstanceOf(TenantAccessDeniedException.class);

        verify(audit).recordDeniedEvent(
                eq("SESSION_RECEIPT_ISSUE"),
                any(),
                eq("USER"),
                eq("org-1"),
                eq("RECEIPT"),
                eq("STATION-1/tx-1"),
                eq("ISSUE"),
                any(),
                eq(null)
        );
        verify(receipts, never()).save(any());
    }

    @Test
    void mutationIsRejectedAndAudited() {
        assertThatThrownBy(() -> service.rejectMutation("org-1", "receipt_abc"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Immutable");

        verify(audit).recordDeniedEvent(
                eq("SESSION_RECEIPT_MUTATE"),
                any(),
                eq("USER"),
                eq("org-1"),
                eq("RECEIPT"),
                eq("receipt_abc"),
                eq("MUTATE"),
                any(),
                eq(null)
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContext.clear();
    }

    @Test
    void driverReceiptRequiresTheLinkedSubjectAndHidesForeignOrMissingReceipts() {
        SessionReceiptEntity receipt = issuedEntity();
        String id = receipt.getId();
        when(receipts.findById(id)).thenReturn(Optional.of(receipt));
        when(sessionOwnership.existsByOrganizationIdAndStationIdAndTransactionIdAndDriverSubjectId(
                "org-1", "STATION-1", "tx-1", "driver-1")).thenReturn(true);

        SecurityContext.set(new AuthenticatedUser("driver-1", null, Set.of(), "org-1"));
        assertThat(service.requireDriverReceipt("org-1", id).id()).isEqualTo(id);

        SecurityContext.set(new AuthenticatedUser("driver-2", null, Set.of(), "org-1"));
        assertThatThrownBy(() -> service.requireDriverReceipt("org-1", id))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Receipt not found: " + id);

        SecurityContext.set(new AuthenticatedUser("driver-1", null, Set.of(), "org-2"));
        assertThatThrownBy(() -> service.requireDriverReceipt("org-2", id))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Receipt not found: " + id);
        assertThatThrownBy(() -> service.requireDriverReceipt("org-2", "unknown"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Receipt not found: unknown");
        verify(sessionOwnership, never()).existsByOrganizationIdAndStationIdAndTransactionIdAndDriverSubjectId(
                eq("org-2"), any(), any(), any());
    }

    @Test
    void driverReceiptDeniesMissingAuthenticatedSubjectBeforeReadingData() {
        assertThatThrownBy(() -> service.requireDriverReceipt("org-1", "receipt_1"))
                .isInstanceOf(TenantAccessDeniedException.class);
        verify(receipts, never()).findById(any());
    }

    @Test
    void formatsStableReceiptNumbers() {
        assertThat(SessionReceiptIssuanceService.formatReceiptNumber(
                "org_voltgrid_default", 42, NOW, "Asia/Colombo"
        )).isEqualTo("VG-R-ORGVOLTGRIDD-2026-000042");
    }

    private void stubNoExisting() {
        when(receipts.findByOrganizationIdAndStationIdAndTransactionIdAndLifecycleStatusAndAdjustsReceiptIdIsNull(
                any(), any(), any(), eq("ISSUED")
        )).thenReturn(Optional.empty());
        when(receipts.findByOrganizationIdAndStationIdAndTransactionIdAndLifecycleStatusAndAdjustsReceiptIdIsNull(
                any(), any(), any(), eq("PENDING")
        )).thenReturn(Optional.empty());
    }

    private QuoteSnapshot quote() {
        return new QuoteSnapshot(
                "quote_1",
                "org-1",
                "site-1",
                "STATION-1",
                1,
                "tariff_v1",
                NOW.minusSeconds(60),
                TariffVersion.DEFAULT_TIMEZONE,
                TariffVersion.CURRENCY_LKR,
                RoundingPolicy.HALF_UP_SCALE_2,
                List.of(
                        new TariffComponent(TariffComponentType.ENERGY_KWH, new BigDecimal("80.00"), null),
                        new TariffComponent(TariffComponentType.SESSION, new BigDecimal("100.00"), null)
                ),
                SessionUsage.estimate(new BigDecimal("2.5"), new BigDecimal("30"), BigDecimal.ZERO),
                new TariffBillCalculator().calculate(
                        List.of(
                                new TariffComponent(TariffComponentType.ENERGY_KWH, new BigDecimal("80.00"), null),
                                new TariffComponent(TariffComponentType.SESSION, new BigDecimal("100.00"), null)
                        ),
                        SessionUsage.estimate(new BigDecimal("2.5"), new BigDecimal("30"), BigDecimal.ZERO),
                        RoundingPolicy.HALF_UP_SCALE_2
                )
        );
    }

    private SessionReceiptEntity issuedEntity() {
        QuoteSnapshot q = quote();
        return new SessionReceiptEntity(
                "receipt_existing",
                "org-1",
                "VG-R-ORG1-2026-000001",
                1L,
                "STATION-1",
                "tx-1",
                "site-1",
                1,
                "quote_1",
                "tariff_v1",
                "LKR",
                "Asia/Colombo",
                "HALF_UP_SCALE_2",
                "ISSUED",
                "UNSETTLED",
                null,
                codec.writeComponents(q.components()),
                codec.writeUsage(q.usage()),
                codec.writeBill(q.bill()),
                q.bill().totalLkr(),
                null,
                NOW,
                "finance"
        );
    }
}
