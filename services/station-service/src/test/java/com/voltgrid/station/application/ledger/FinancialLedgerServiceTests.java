package com.voltgrid.station.application.ledger;

import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.ledger.FinancialLedgerEntry;
import com.voltgrid.station.domain.ledger.LedgerEntryType;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.infrastructure.persistence.jpa.FinancialLedgerEntryEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.FinancialLedgerEntryJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinancialLedgerServiceTests {

    @Mock
    private FinancialLedgerEntryJpaRepository repository;
    @Mock
    private TenantAuthorizationService authorization;

    private FinancialLedgerService service;

    @BeforeEach
    void setUp() {
        service = new FinancialLedgerService(
                repository,
                authorization,
                Clock.fixed(Instant.parse("2026-12-01T06:00:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void recordsBalancedDebitCreditPairIdempotently() {
        when(repository.findByOrganizationIdAndIdempotencyKey("org-1", "sale:1:DEBIT"))
                .thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(repository.findByOrganizationIdAndEntryGroupIdOrderByCreatedAtAsc(eq("org-1"), any()))
                .thenAnswer(inv -> {
                    String groupId = inv.getArgument(1);
                    return List.of(
                            entity(groupId, "DEBIT", "100.00"),
                            entity(groupId, "CREDIT", "100.00")
                    );
                });

        String groupId = service.recordBalancedPair(
                "org-1",
                FinancialLedgerService.ACCOUNT_RECEIVABLE,
                FinancialLedgerService.ACCOUNT_REVENUE,
                new BigDecimal("100.00"),
                "RECEIPT",
                "receipt_1",
                "STATION-1",
                "tx-1",
                "receipt_1",
                "sale:1"
        );

        assertThat(groupId).startsWith("lg_");
        verify(authorization).assertAuthorized("org-1", Permission.LEDGER_WRITE);
        ArgumentCaptor<FinancialLedgerEntryEntity> captor =
                ArgumentCaptor.forClass(FinancialLedgerEntryEntity.class);
        verify(repository, org.mockito.Mockito.times(2)).save(captor.capture());
        assertThat(captor.getAllValues()).extracting(FinancialLedgerEntryEntity::getEntryType)
                .containsExactly("DEBIT", "CREDIT");
    }

    @Test
    void amountsBalanceHelperRejectsUnbalancedSets() {
        FinancialLedgerEntry debit = new FinancialLedgerEntry(
                "a", "org", "g", LedgerEntryType.DEBIT, new BigDecimal("10.00"), "LKR",
                "A", "R", "r", null, null, null, "k1", Instant.now(), "u"
        );
        FinancialLedgerEntry credit = new FinancialLedgerEntry(
                "b", "org", "g", LedgerEntryType.CREDIT, new BigDecimal("9.00"), "LKR",
                "B", "R", "r", null, null, null, "k2", Instant.now(), "u"
        );
        assertThat(FinancialLedgerService.amountsBalance(List.of(debit, credit))).isFalse();
    }

    private static FinancialLedgerEntryEntity entity(String groupId, String type, String amount) {
        return new FinancialLedgerEntryEntity(
                "le_" + type, "org-1", groupId, type, new BigDecimal(amount), "LKR",
                "ACCT", "RECEIPT", "receipt_1", "STATION-1", "tx-1", "receipt_1",
                "sale:1:" + type, "tester"
        );
    }
}
