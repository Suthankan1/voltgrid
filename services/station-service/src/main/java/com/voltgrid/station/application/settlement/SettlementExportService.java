package com.voltgrid.station.application.settlement;

import com.voltgrid.station.domain.settlement.RoamingExportMode;
import com.voltgrid.station.domain.settlement.SettlementExportJob;
import com.voltgrid.station.domain.settlement.SettlementPeriodSnapshot;
import com.voltgrid.station.domain.settlement.SettlementScopeType;
import com.voltgrid.station.domain.settlement.SettlementSnapshotStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * ADM-05 settlement snapshot + bounded CSV export foundation.
 * Never invents revenue; missing sources are counted. Roaming export DISABLED.
 */
@Service
public class SettlementExportService {

    public static final RoamingExportMode ROAMING_EXPORT_MODE = RoamingExportMode.DISABLED;
    public static final int MAX_EXPORT_ROWS = 5_000;

    private final SettlementStore store;
    private final Clock clock;

    public SettlementExportService(SettlementStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public RoamingExportMode roamingExportMode() {
        return ROAMING_EXPORT_MODE;
    }

    public SettlementPeriodSnapshot createSnapshot(
            String organizationId,
            SettlementScopeType scopeType,
            String scopeId,
            Instant periodStart,
            Instant periodEnd,
            List<LedgerSourceLine> sourceLines
    ) {
        requireNonBlank(organizationId, "organizationId");
        Objects.requireNonNull(scopeType, "scopeType");
        Objects.requireNonNull(periodStart, "periodStart");
        Objects.requireNonNull(periodEnd, "periodEnd");
        if (scopeType == SettlementScopeType.ROAMING_PARTNER
                && ROAMING_EXPORT_MODE == RoamingExportMode.DISABLED) {
            throw new RoamingExportDisabledException(ROAMING_EXPORT_MODE);
        }

        List<LedgerSourceLine> lines = sourceLines == null ? List.of() : sourceLines;
        long gross = 0;
        long refunds = 0;
        long fees = 0;
        int missing = 0;
        for (LedgerSourceLine line : lines) {
            if (line == null || line.referenceId() == null || line.referenceId().isBlank()) {
                missing++;
                continue;
            }
            gross += Math.max(0, line.grossMinor());
            refunds += Math.max(0, line.refundMinor());
            fees += Math.max(0, line.feeMinor());
        }
        long net = gross - refunds - fees;
        Instant now = clock.instant();
        SettlementPeriodSnapshot snapshot = new SettlementPeriodSnapshot(
                "sps_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                scopeType,
                blankToNull(scopeId),
                periodStart,
                periodEnd,
                "LKR",
                gross,
                refunds,
                fees,
                net,
                lines.size() - missing,
                missing,
                SettlementSnapshotStatus.OPEN,
                now,
                null
        );
        return store.saveSnapshot(snapshot);
    }

    public SettlementPeriodSnapshot closeSnapshot(String organizationId, String snapshotId) {
        SettlementPeriodSnapshot snapshot = requireOwnedSnapshot(organizationId, snapshotId);
        if (snapshot.status() == SettlementSnapshotStatus.CLOSED) {
            return snapshot;
        }
        Instant now = clock.instant();
        SettlementPeriodSnapshot closed = new SettlementPeriodSnapshot(
                snapshot.id(), snapshot.organizationId(), snapshot.scopeType(), snapshot.scopeId(),
                snapshot.periodStart(), snapshot.periodEnd(), snapshot.currency(),
                snapshot.grossMinor(), snapshot.refundMinor(), snapshot.feeMinor(), snapshot.netMinor(),
                snapshot.sourceEntryCount(), snapshot.missingSourceCount(),
                SettlementSnapshotStatus.CLOSED, snapshot.createdAt(), now
        );
        return store.saveSnapshot(closed);
    }

    public SettlementExportJob exportCsv(String organizationId, String snapshotId, String createdBy) {
        SettlementPeriodSnapshot snapshot = requireOwnedSnapshot(organizationId, snapshotId);
        requireNonBlank(createdBy, "createdBy");
        if (snapshot.scopeType() == SettlementScopeType.ROAMING_PARTNER
                && ROAMING_EXPORT_MODE == RoamingExportMode.DISABLED) {
            throw new RoamingExportDisabledException(ROAMING_EXPORT_MODE);
        }

        String csv = buildCsv(snapshot);
        Instant now = clock.instant();
        SettlementExportJob job = new SettlementExportJob(
                "sej_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                snapshot.id(),
                "CSV",
                "READY",
                2,
                sha256(csv),
                csv,
                createdBy.trim(),
                now
        );
        if (job.rowCount() > MAX_EXPORT_ROWS) {
            throw new IllegalStateException("export exceeds bounded row limit");
        }
        return store.saveExport(job);
    }

    static String csvSafe(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value;
        if (trimmed.startsWith("=") || trimmed.startsWith("+") || trimmed.startsWith("-") || trimmed.startsWith("@")) {
            trimmed = "'" + trimmed;
        }
        if (trimmed.contains(",") || trimmed.contains("\"") || trimmed.contains("\n")) {
            return "\"" + trimmed.replace("\"", "\"\"") + "\"";
        }
        return trimmed;
    }

    private static String buildCsv(SettlementPeriodSnapshot snapshot) {
        StringBuilder sb = new StringBuilder();
        sb.append("organization_id,scope_type,scope_id,period_start,period_end,currency,gross_minor,refund_minor,fee_minor,net_minor,source_entry_count,missing_source_count,status\n");
        sb.append(csvSafe(snapshot.organizationId())).append(',')
                .append(csvSafe(snapshot.scopeType().name())).append(',')
                .append(csvSafe(snapshot.scopeId())).append(',')
                .append(csvSafe(snapshot.periodStart().toString())).append(',')
                .append(csvSafe(snapshot.periodEnd().toString())).append(',')
                .append(csvSafe(snapshot.currency())).append(',')
                .append(snapshot.grossMinor()).append(',')
                .append(snapshot.refundMinor()).append(',')
                .append(snapshot.feeMinor()).append(',')
                .append(snapshot.netMinor()).append(',')
                .append(snapshot.sourceEntryCount()).append(',')
                .append(snapshot.missingSourceCount()).append(',')
                .append(csvSafe(snapshot.status().name())).append('\n');
        return sb.toString();
    }

    private SettlementPeriodSnapshot requireOwnedSnapshot(String organizationId, String snapshotId) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(snapshotId, "snapshotId");
        SettlementPeriodSnapshot snapshot = store.findSnapshot(snapshotId)
                .orElseThrow(() -> new IllegalArgumentException("Snapshot not found"));
        if (!snapshot.organizationId().equals(organizationId)) {
            throw new IllegalArgumentException("Snapshot not in organization");
        }
        return snapshot;
    }

    private static String sha256(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }

    public record LedgerSourceLine(
            String referenceId,
            long grossMinor,
            long refundMinor,
            long feeMinor
    ) {}
}
