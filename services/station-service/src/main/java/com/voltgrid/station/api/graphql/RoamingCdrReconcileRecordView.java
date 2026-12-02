package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.roaming.RoamingCdrReconcileRecord;
import com.voltgrid.station.domain.roaming.RoamingReconcileStatus;

public record RoamingCdrReconcileRecordView(
        String id,
        String organizationId,
        String partnerPartyId,
        String cdrId,
        String tariffVersionId,
        String expectedAmountLkr,
        String partnerAmountLkr,
        RoamingReconcileStatus status,
        boolean liveSettlementAuthorized,
        String note,
        int version,
        String createdAt,
        String updatedAt
) {
    public static RoamingCdrReconcileRecordView from(RoamingCdrReconcileRecord record) {
        return new RoamingCdrReconcileRecordView(
                record.id(),
                record.organizationId(),
                record.partnerPartyId(),
                record.cdrId(),
                record.tariffVersionId(),
                record.expectedAmountLkr().toPlainString(),
                record.partnerAmountLkr().toPlainString(),
                record.status(),
                record.liveSettlementAuthorized(),
                record.note(),
                record.version(),
                record.createdAt().toString(),
                record.updatedAt().toString()
        );
    }
}
