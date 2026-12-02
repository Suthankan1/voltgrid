package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.StationTransactionWriter;
import com.voltgrid.station.domain.ChargingTransaction;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class JpaStationTransactionWriter
        implements StationTransactionWriter {

    private final ChargingTransactionJpaRepository repository;

    public JpaStationTransactionWriter(
            ChargingTransactionJpaRepository repository
    ) {
        this.repository = repository;
    }

    @Override
    public boolean createIfAbsent(
            ChargingTransaction transaction
    ) {
        var inserted = repository.insertIfAbsent(
                transaction.stationId(),
                transaction.transactionId(),
                transaction.evseId(),
                transaction.connectorId(),
                transaction.status().name(),
                transaction.startedAt(),
                transaction.lastSequenceNumber()
        );

        return inserted == 1;
    }

    @Override
    @Transactional
    public void save(
            ChargingTransaction transaction
    ) {
        ChargingTransactionId id = new ChargingTransactionId(
                transaction.stationId(),
                transaction.transactionId()
        );
        ChargingTransactionEntity entity = repository.findById(id).orElseGet(
                () -> new ChargingTransactionEntity(
                        id,
                        transaction.evseId(),
                        transaction.connectorId(),
                        transaction.status(),
                        transaction.startedAt(),
                        transaction.endedAt(),
                        transaction.lastSequenceNumber()
                )
        );
        entity.applyLifecycle(
                transaction.evseId(),
                transaction.connectorId(),
                transaction.status(),
                transaction.startedAt(),
                transaction.endedAt(),
                transaction.lastSequenceNumber()
        );
        repository.save(entity);
    }
}
