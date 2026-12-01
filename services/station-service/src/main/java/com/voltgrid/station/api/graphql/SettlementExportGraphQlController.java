package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.settlement.SettlementExportService;
import com.voltgrid.station.application.settlement.SettlementStore;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.settlement.SettlementScopeType;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.time.Instant;
import java.util.List;

/**
 * ADM-05 settlement export GraphQL surface.
 * Roaming partner export stays DISABLED; totals never invent missing revenue.
 */
@Controller
public class SettlementExportGraphQlController {

    private final SettlementExportService settlementExportService;
    private final SettlementStore settlementStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public SettlementExportGraphQlController(
            SettlementExportService settlementExportService,
            SettlementStore settlementStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.settlementExportService = settlementExportService;
        this.settlementStore = settlementStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public SettlementExportStatusView settlementExportStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return SettlementExportStatusView.current();
    }

    @QueryMapping
    public SettlementPeriodSnapshotView settlementPeriodSnapshot(
            @Argument String organizationId,
            @Argument String snapshotId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return settlementStore.findSnapshot(snapshotId)
                .filter(snapshot -> snapshot.organizationId().equals(org))
                .map(SettlementPeriodSnapshotView::from)
                .orElse(null);
    }

    @QueryMapping
    public SettlementExportJobView settlementExportJob(
            @Argument String organizationId,
            @Argument String exportId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return settlementStore.findExport(exportId)
                .filter(job -> job.organizationId().equals(org))
                .map(SettlementExportJobView::from)
                .orElse(null);
    }

    @MutationMapping
    public SettlementPeriodSnapshotView createSettlementPeriodSnapshot(
            @Argument CreateSettlementPeriodSnapshotInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        List<SettlementExportService.LedgerSourceLine> lines = mapLines(input.sourceLines());
        return SettlementPeriodSnapshotView.from(settlementExportService.createSnapshot(
                org,
                parseScope(input.scopeType()),
                input.scopeId(),
                Instant.parse(input.periodStart()),
                Instant.parse(input.periodEnd()),
                lines
        ));
    }

    @MutationMapping
    public SettlementPeriodSnapshotView closeSettlementPeriodSnapshot(
            @Argument CloseSettlementPeriodSnapshotInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        return SettlementPeriodSnapshotView.from(
                settlementExportService.closeSnapshot(org, input.snapshotId()));
    }

    @MutationMapping
    public SettlementExportJobView exportSettlementCsv(@Argument ExportSettlementCsvInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        String actorId = requireCurrentUserId(org);
        return SettlementExportJobView.from(
                settlementExportService.exportCsv(org, input.snapshotId(), actorId));
    }

    private static List<SettlementExportService.LedgerSourceLine> mapLines(
            List<SettlementLedgerSourceLineInput> raw
    ) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        return raw.stream()
                .map(line -> new SettlementExportService.LedgerSourceLine(
                        line.referenceId(),
                        line.grossMinor() == null ? 0L : line.grossMinor().longValue(),
                        line.refundMinor() == null ? 0L : line.refundMinor().longValue(),
                        line.feeMinor() == null ? 0L : line.feeMinor().longValue()
                ))
                .toList();
    }

    private static SettlementScopeType parseScope(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("scopeType is required");
        }
        try {
            return SettlementScopeType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported settlement scopeType: " + raw);
        }
    }

    private static String requireCurrentUserId(String organizationId) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            throw TenantAccessDeniedException.of(
                    "Authenticated operator required",
                    "ACCESS_DENIED",
                    organizationId,
                    "ORGANIZATION",
                    organizationId,
                    Permission.ORG_READ.name()
            );
        }
        return user.userId();
    }
}
