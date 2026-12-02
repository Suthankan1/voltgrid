package com.voltgrid.station.application.history;

import com.voltgrid.station.application.PageBounds;
import com.voltgrid.station.application.PageResult;
import com.voltgrid.station.domain.ChargingTransaction;
import com.voltgrid.station.domain.TransactionDataStatus;
import com.voltgrid.station.domain.history.DriverChargingHistoryItem;
import com.voltgrid.station.domain.history.DriverChargingHistoryReceiptSummary;
import com.voltgrid.station.domain.history.DriverHistoryExportMode;
import com.voltgrid.station.domain.history.DriverSessionOwnership;
import com.voltgrid.station.domain.receipt.ReceiptLifecycleStatus;
import com.voltgrid.station.domain.receipt.SessionReceipt;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * DRV-06 driver charging history foundation.
 * Filters by immutable ownership subject; never invents totals; export stays DISABLED.
 */
@Service
public class DriverChargingHistoryQueryService {

    /** @deprecated Prefer {@link PageBounds#MAX_PAGE_SIZE}; retained for callers. */
    public static final int MAX_PAGE_SIZE = PageBounds.MAX_PAGE_SIZE;
    public static final DriverHistoryExportMode EXPORT_MODE = DriverHistoryExportMode.DISABLED;

    public DriverHistoryExportMode exportMode() {
        return EXPORT_MODE;
    }

    public PageResult<DriverChargingHistoryItem> list(
            List<DriverChargingHistoryCandidate> candidates,
            DriverChargingHistoryPageFilter filter,
            int page,
            int size
    ) {
        Objects.requireNonNull(candidates, "candidates");
        Objects.requireNonNull(filter, "filter");

        int boundedPage = PageBounds.requirePage(page);
        int boundedSize = PageBounds.requirePageSize(size);

        if (isBlank(filter.driverSubjectId())) {
            return emptyPage(boundedPage, boundedSize);
        }

        List<DriverChargingHistoryItem> matched = new ArrayList<>();
        for (DriverChargingHistoryCandidate candidate : candidates) {
            if (candidate == null || candidate.ownership() == null || candidate.transaction() == null) {
                continue;
            }
            DriverSessionOwnership ownership = candidate.ownership();
            if (!filter.driverSubjectId().equals(ownership.driverSubjectId())) {
                continue;
            }
            if (!isBlank(filter.organizationId())
                    && !filter.organizationId().equals(ownership.organizationId())) {
                continue;
            }
            if (!isBlank(filter.stationId())
                    && !filter.stationId().equals(ownership.stationId())) {
                continue;
            }
            if (!isBlank(filter.transactionId())
                    && !filter.transactionId().equals(ownership.transactionId())) {
                continue;
            }
            // Ownership session keys must match transaction keys (no cross-wiring).
            ChargingTransaction tx = candidate.transaction();
            if (!ownership.stationId().equals(tx.stationId())
                    || !ownership.transactionId().equals(tx.transactionId())) {
                continue;
            }
            matched.add(toItem(candidate));
        }

        matched.sort(Comparator
                .comparing(DriverChargingHistoryItem::linkedAt).reversed()
                .thenComparing(DriverChargingHistoryItem::stationId)
                .thenComparing(DriverChargingHistoryItem::transactionId));

        long total = matched.size();
        int from = Math.min(boundedPage * boundedSize, matched.size());
        int to = Math.min(from + boundedSize, matched.size());
        List<DriverChargingHistoryItem> content = matched.subList(from, to);
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / boundedSize);
        boolean hasNext = boundedPage + 1 < totalPages;
        return new PageResult<>(content, boundedPage, boundedSize, total, totalPages, hasNext);
    }

    /**
     * Detail lookup: returns empty when not owned by the driver (no existence leak via typed errors).
     */
    public Optional<DriverChargingHistoryItem> requireOwned(
            List<DriverChargingHistoryCandidate> candidates,
            String driverSubjectId,
            String organizationId,
            String stationId,
            String transactionId
    ) {
        if (isBlank(driverSubjectId) || isBlank(stationId) || isBlank(transactionId)) {
            return Optional.empty();
        }
        DriverChargingHistoryPageFilter filter = new DriverChargingHistoryPageFilter(
                driverSubjectId, organizationId, stationId, transactionId
        );
        PageResult<DriverChargingHistoryItem> page = list(candidates, filter, 0, 1);
        if (page.content().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(page.content().getFirst());
    }

    public boolean isExportAllowed() {
        return EXPORT_MODE != DriverHistoryExportMode.DISABLED;
    }

    private static DriverChargingHistoryItem toItem(DriverChargingHistoryCandidate candidate) {
        DriverSessionOwnership ownership = candidate.ownership();
        ChargingTransaction tx = candidate.transaction();
        TransactionDataStatus completeness = candidate.completenessStatus() == null
                ? TransactionDataStatus.UNKNOWN
                : candidate.completenessStatus();
        DriverChargingHistoryReceiptSummary receipt = summarizeReceipt(candidate.issuedReceipt());
        String supportReference = receipt.missingReceipt()
                ? ownership.stationId() + ":" + ownership.transactionId()
                : Objects.requireNonNullElse(receipt.receiptNumber(), ownership.stationId() + ":" + ownership.transactionId());
        return new DriverChargingHistoryItem(
                ownership.organizationId(),
                ownership.stationId(),
                ownership.transactionId(),
                tx.evseId(),
                tx.status(),
                completeness,
                tx.startedAt(),
                tx.endedAt(),
                ownership.linkedAt(),
                receipt,
                supportReference,
                false
        );
    }

    private static DriverChargingHistoryReceiptSummary summarizeReceipt(SessionReceipt receipt) {
        if (receipt == null || receipt.lifecycleStatus() != ReceiptLifecycleStatus.ISSUED) {
            return DriverChargingHistoryReceiptSummary.missing();
        }
        return new DriverChargingHistoryReceiptSummary(
                false,
                receipt.id(),
                receipt.receiptNumber(),
                receipt.lifecycleStatus(),
                receipt.paymentStatus(),
                receipt.bill() == null ? null : receipt.bill().totalLkr(),
                receipt.isPaidInvoiceClaim()
        );
    }

    private static PageResult<DriverChargingHistoryItem> emptyPage(int page, int size) {
        return new PageResult<>(List.of(), page, size, 0, 0, false);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
