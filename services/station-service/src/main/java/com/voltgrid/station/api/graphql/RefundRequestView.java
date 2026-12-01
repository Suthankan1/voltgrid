package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.refund.ProviderPayoutStatus;
import com.voltgrid.station.domain.refund.RefundRequest;
import com.voltgrid.station.domain.refund.RefundStatus;

public record RefundRequestView(
        String id,
        String organizationId,
        String receiptId,
        String stationId,
        String transactionId,
        double amountLkr,
        String currency,
        RefundStatus status,
        String reasonCode,
        String providerPayoutStatus,
        String ledgerGroupId,
        String createdAt,
        String createdBy,
        boolean fundsTransferred
) {
    public static RefundRequestView from(RefundRequest refund) {
        return new RefundRequestView(
                refund.id(),
                refund.organizationId(),
                refund.receiptId(),
                refund.stationId(),
                refund.transactionId(),
                refund.amountLkr().doubleValue(),
                refund.currency(),
                refund.status(),
                refund.reasonCode(),
                refund.providerPayoutStatus().name(),
                refund.ledgerGroupId(),
                refund.createdAt().toString(),
                refund.createdBy(),
                refund.providerPayoutStatus() != ProviderPayoutStatus.DISABLED
                        && refund.providerPayoutStatus() != ProviderPayoutStatus.PENDING
        );
    }
}
