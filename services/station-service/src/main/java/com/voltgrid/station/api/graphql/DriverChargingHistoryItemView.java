package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.history.DriverChargingHistoryItem;

public record DriverChargingHistoryItemView(
        String organizationId,
        String stationId,
        String transactionId,
        int evseId,
        String lifecycleStatus,
        String completenessStatus,
        String startedAt,
        String endedAt,
        String linkedAt,
        DriverChargingHistoryReceiptView receipt,
        String supportReference,
        boolean exportAllowed
) {
    public static DriverChargingHistoryItemView from(DriverChargingHistoryItem item) {
        return new DriverChargingHistoryItemView(
                item.organizationId(),
                item.stationId(),
                item.transactionId(),
                item.evseId(),
                item.lifecycleStatus().name(),
                item.completenessStatus().name(),
                item.startedAt() == null ? null : item.startedAt().toString(),
                item.endedAt() == null ? null : item.endedAt().toString(),
                item.linkedAt().toString(),
                DriverChargingHistoryReceiptView.from(item.receipt()),
                item.supportReference(),
                item.exportAllowed()
        );
    }
}
