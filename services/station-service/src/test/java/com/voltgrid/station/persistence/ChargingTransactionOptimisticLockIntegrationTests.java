package com.voltgrid.station.persistence;

import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.domain.TransactionStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingTransactionEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingTransactionId;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingTransactionJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Concurrent lifecycle saves on the same charging_transactions row must fail closed
 * via JPA {@code @Version} rather than last-write-wins.
 */
@SpringBootTest(
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false",
                "spring.kafka.listener.auto-startup=false"
        }
)
@Import(PostgresTestConfiguration.class)
class ChargingTransactionOptimisticLockIntegrationTests {

    private static final String STATION_ID = "STATION-TXN-LOCK-001";
    private static final String TRANSACTION_ID = "txn_lock_001";
    private static final ChargingTransactionId TXN_ID =
            new ChargingTransactionId(STATION_ID, TRANSACTION_ID);

    @Autowired
    private ChargingStationJpaRepository stationRepository;

    @Autowired
    private ChargingTransactionJpaRepository transactionRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void seed() {
        transactionRepository.findById(TXN_ID).ifPresent(transactionRepository::delete);
        transactionRepository.flush();
        stationRepository.findById(STATION_ID).ifPresent(stationRepository::delete);
        stationRepository.flush();

        stationRepository.saveAndFlush(new ChargingStationEntity(
                STATION_ID, "Transaction lock station", StationStatus.ONLINE));
        transactionRepository.saveAndFlush(new ChargingTransactionEntity(
                TXN_ID,
                1,
                1,
                TransactionStatus.ACTIVE,
                Instant.parse("2026-12-02T08:00:00Z"),
                null,
                1
        ));
    }

    @Test
    void concurrentStaleTransactionWriteIsRejected() {
        ChargingTransactionEntity first = transactionRepository.findById(TXN_ID).orElseThrow();
        ChargingTransactionEntity second = transactionRepository.findById(TXN_ID).orElseThrow();
        assertThat(first.getRowVersion()).isEqualTo(second.getRowVersion());

        transactionTemplate.executeWithoutResult(status -> {
            ChargingTransactionEntity loaded = transactionRepository.findById(TXN_ID).orElseThrow();
            loaded.applyLifecycle(
                    1,
                    1,
                    TransactionStatus.ACTIVE,
                    Instant.parse("2026-12-02T08:00:00Z"),
                    null,
                    2
            );
            transactionRepository.saveAndFlush(loaded);
        });

        second.applyLifecycle(
                1,
                1,
                TransactionStatus.ENDED,
                Instant.parse("2026-12-02T08:00:00Z"),
                Instant.parse("2026-12-02T08:05:00Z"),
                3
        );

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status ->
                transactionRepository.saveAndFlush(second)
        )).isInstanceOf(ObjectOptimisticLockingFailureException.class);

        ChargingTransactionEntity reloaded = transactionRepository.findById(TXN_ID).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(TransactionStatus.ACTIVE);
        assertThat(reloaded.getEndedAt()).isNull();
        assertThat(reloaded.getLastSequenceNumber()).isEqualTo(2);
        assertThat(reloaded.getRowVersion()).isGreaterThan(0L);
    }
}
