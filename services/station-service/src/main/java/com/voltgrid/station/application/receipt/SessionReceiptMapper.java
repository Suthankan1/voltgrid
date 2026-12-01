package com.voltgrid.station.application.receipt;

import com.voltgrid.station.application.tariff.TariffJsonCodec;
import com.voltgrid.station.domain.receipt.ReceiptLifecycleStatus;
import com.voltgrid.station.domain.receipt.ReceiptPaymentStatus;
import com.voltgrid.station.domain.receipt.SessionReceipt;
import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.infrastructure.persistence.jpa.SessionReceiptEntity;
import org.springframework.stereotype.Component;

@Component
public class SessionReceiptMapper {

    private final TariffJsonCodec codec;

    public SessionReceiptMapper(TariffJsonCodec codec) {
        this.codec = codec;
    }

    public SessionReceipt toDomain(SessionReceiptEntity entity) {
        return new SessionReceipt(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getReceiptNumber(),
                entity.getReceiptSequence(),
                entity.getStationId(),
                entity.getTransactionId(),
                entity.getSiteId(),
                entity.getEvseId(),
                entity.getQuoteId(),
                entity.getTariffVersionId(),
                entity.getCurrency(),
                entity.getTimezone(),
                RoundingPolicy.valueOf(entity.getRoundingPolicy()),
                ReceiptLifecycleStatus.valueOf(entity.getLifecycleStatus()),
                ReceiptPaymentStatus.valueOf(entity.getPaymentStatus()),
                entity.getPaymentIntentId(),
                codec.readComponents(entity.getComponentsJson()),
                codec.readUsage(entity.getUsageJson()),
                codec.readBill(entity.getBillJson()),
                entity.getAdjustsReceiptId(),
                entity.getIssuedAt(),
                entity.getCreatedAt(),
                entity.getCreatedBy()
        );
    }

    public SessionReceiptEntity toNewEntity(SessionReceipt receipt) {
        return new SessionReceiptEntity(
                receipt.id(),
                receipt.organizationId(),
                receipt.receiptNumber(),
                receipt.receiptSequence(),
                receipt.stationId(),
                receipt.transactionId(),
                receipt.siteId(),
                receipt.evseId(),
                receipt.quoteId(),
                receipt.tariffVersionId(),
                receipt.currency(),
                receipt.timezone(),
                receipt.roundingPolicy().name(),
                receipt.lifecycleStatus().name(),
                receipt.paymentStatus().name(),
                receipt.paymentIntentId(),
                codec.writeComponents(receipt.components()),
                codec.writeUsage(receipt.usage()),
                codec.writeBill(receipt.bill()),
                receipt.bill().totalLkr(),
                receipt.adjustsReceiptId(),
                receipt.issuedAt(),
                receipt.createdBy()
        );
    }
}
