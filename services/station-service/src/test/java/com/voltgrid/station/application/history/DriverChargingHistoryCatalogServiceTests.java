package com.voltgrid.station.application.history;

import com.voltgrid.station.application.StationTransactionQueryService;
import com.voltgrid.station.application.TransactionCompletenessService;
import com.voltgrid.station.application.receipt.SessionReceiptMapper;
import com.voltgrid.station.domain.ChargingTransaction;
import com.voltgrid.station.domain.TransactionCompleteness;
import com.voltgrid.station.domain.TransactionDataStatus;
import com.voltgrid.station.domain.TransactionStatus;
import com.voltgrid.station.domain.history.DriverSessionLinkageSource;
import com.voltgrid.station.infrastructure.persistence.jpa.DriverSessionOwnershipEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.DriverSessionOwnershipJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SessionReceiptJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DriverChargingHistoryCatalogServiceTests {

    @Mock
    private DriverSessionOwnershipJpaRepository ownershipRepository;
    @Mock
    private StationTransactionQueryService transactionQueryService;
    @Mock
    private TransactionCompletenessService completenessService;
    @Mock
    private SessionReceiptJpaRepository receiptRepository;
    @Mock
    private SessionReceiptMapper receiptMapper;

    private DriverChargingHistoryCatalogService catalog;

    @BeforeEach
    void setUp() {
        catalog = new DriverChargingHistoryCatalogService(
                ownershipRepository,
                transactionQueryService,
                completenessService,
                receiptRepository,
                receiptMapper
        );
    }

    @Test
    void buildsCandidatesForOwnedSessionsOnlyWhenTransactionExists() {
        Instant linked = Instant.parse("2026-12-01T12:00:00Z");
        when(ownershipRepository.findByDriverSubjectIdAndOrganizationIdOrderByLinkedAtDesc("driver-1", "org-1"))
                .thenReturn(List.of(
                        new DriverSessionOwnershipEntity(
                                "own-1",
                                "org-1",
                                "driver-1",
                                "STA-1",
                                "TX-1",
                                linked,
                                DriverSessionLinkageSource.AUTHORIZATION_ACCEPT.name(),
                                null,
                                linked
                        )
                ));
        when(transactionQueryService.findByIdAndOrganizationId("STA-1", "TX-1", "org-1"))
                .thenReturn(Optional.of(new ChargingTransaction(
                        "STA-1", "TX-1", 1, 1, TransactionStatus.ENDED,
                        Instant.parse("2026-12-01T11:00:00Z"),
                        Instant.parse("2026-12-01T11:30:00Z"),
                        3
                )));
        when(completenessService.calculate("STA-1", "TX-1"))
                .thenReturn(new TransactionCompleteness(
                        "STA-1", "TX-1", TransactionDataStatus.COMPLETE, 0, 3, List.of()
                ));
        when(receiptRepository.findByOrganizationIdAndStationIdAndTransactionIdAndLifecycleStatusAndAdjustsReceiptIdIsNull(
                eq("org-1"), eq("STA-1"), eq("TX-1"), eq("ISSUED")
        )).thenReturn(Optional.empty());

        List<DriverChargingHistoryCandidate> candidates = catalog.listCandidates("driver-1", "org-1");

        assertThat(candidates).hasSize(1);
        assertThat(candidates.getFirst().ownership().driverSubjectId()).isEqualTo("driver-1");
        assertThat(candidates.getFirst().completenessStatus()).isEqualTo(TransactionDataStatus.COMPLETE);
        assertThat(candidates.getFirst().issuedReceipt()).isNull();
    }
}
