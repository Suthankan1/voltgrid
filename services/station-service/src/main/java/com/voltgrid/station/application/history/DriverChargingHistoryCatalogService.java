package com.voltgrid.station.application.history;

import com.voltgrid.station.application.StationTransactionQueryService;
import com.voltgrid.station.application.TransactionCompletenessService;
import com.voltgrid.station.application.receipt.SessionReceiptMapper;
import com.voltgrid.station.domain.TransactionDataStatus;
import com.voltgrid.station.domain.history.DriverSessionLinkageSource;
import com.voltgrid.station.domain.history.DriverSessionOwnership;
import com.voltgrid.station.domain.receipt.ReceiptLifecycleStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.DriverSessionOwnershipEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.DriverSessionOwnershipJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SessionReceiptJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * DRV-06 durable catalog: ownership rows joined to transactions/receipts.
 * Never invents totals; missing receipts stay missing.
 */
@Service
public class DriverChargingHistoryCatalogService {

    private final DriverSessionOwnershipJpaRepository ownershipRepository;
    private final StationTransactionQueryService transactionQueryService;
    private final TransactionCompletenessService completenessService;
    private final SessionReceiptJpaRepository receiptRepository;
    private final SessionReceiptMapper receiptMapper;

    public DriverChargingHistoryCatalogService(
            DriverSessionOwnershipJpaRepository ownershipRepository,
            StationTransactionQueryService transactionQueryService,
            TransactionCompletenessService completenessService,
            SessionReceiptJpaRepository receiptRepository,
            SessionReceiptMapper receiptMapper
    ) {
        this.ownershipRepository = ownershipRepository;
        this.transactionQueryService = transactionQueryService;
        this.completenessService = completenessService;
        this.receiptRepository = receiptRepository;
        this.receiptMapper = receiptMapper;
    }

    public boolean ownsSession(String organizationId, String stationId, String transactionId, String driverSubjectId) {
        return ownershipRepository.existsByOrganizationIdAndStationIdAndTransactionIdAndDriverSubjectId(
                organizationId, stationId, transactionId, driverSubjectId);
    }

    @Transactional(readOnly = true)
    public List<DriverChargingHistoryCandidate> listCandidates(String driverSubjectId, String organizationId) {
        Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        List<DriverSessionOwnershipEntity> rows;
        if (organizationId == null || organizationId.isBlank()) {
            rows = ownershipRepository.findByDriverSubjectIdOrderByLinkedAtDesc(driverSubjectId);
        } else {
            rows = ownershipRepository.findByDriverSubjectIdAndOrganizationIdOrderByLinkedAtDesc(
                    driverSubjectId,
                    organizationId
            );
        }

        List<DriverChargingHistoryCandidate> candidates = new ArrayList<>();
        for (DriverSessionOwnershipEntity row : rows) {
            var txOpt = transactionQueryService.findByIdAndOrganizationId(
                    row.getStationId(),
                    row.getTransactionId(),
                    row.getOrganizationId()
            );
            if (txOpt.isEmpty()) {
                continue;
            }
            TransactionDataStatus completeness = completenessService
                    .calculate(row.getStationId(), row.getTransactionId())
                    .status();
            var receipt = receiptRepository
                    .findByOrganizationIdAndStationIdAndTransactionIdAndLifecycleStatusAndAdjustsReceiptIdIsNull(
                            row.getOrganizationId(),
                            row.getStationId(),
                            row.getTransactionId(),
                            ReceiptLifecycleStatus.ISSUED.name()
                    )
                    .map(receiptMapper::toDomain)
                    .orElse(null);
            candidates.add(new DriverChargingHistoryCandidate(
                    toOwnership(row),
                    txOpt.get(),
                    completeness,
                    receipt
            ));
        }
        return candidates;
    }

    private static DriverSessionOwnership toOwnership(DriverSessionOwnershipEntity row) {
        return new DriverSessionOwnership(
                row.getId(),
                row.getOrganizationId(),
                row.getDriverSubjectId(),
                row.getStationId(),
                row.getTransactionId(),
                row.getLinkedAt(),
                DriverSessionLinkageSource.valueOf(row.getLinkageSource()),
                row.getAuthorizationTokenFingerprint()
        );
    }
}
