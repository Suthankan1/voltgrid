package com.voltgrid.station.persistence;

import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false",
                "spring.kafka.listener.auto-startup=false"
        }
)
@Import(PostgresTestConfiguration.class)
class ChargingStationOptimisticLockIntegrationTests {

    @Autowired
    private ChargingStationJpaRepository repository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void seed() {
        repository.deleteAll();
        repository.save(new ChargingStationEntity(
                "STATION-LOCK-001",
                "Lock Station",
                StationStatus.ONLINE,
                null,
                "org_voltgrid_default",
                null
        ));
    }

    @Test
    void concurrentStaleWriteIsRejected() {
        ChargingStationEntity first = repository.findById("STATION-LOCK-001").orElseThrow();
        ChargingStationEntity second = repository.findById("STATION-LOCK-001").orElseThrow();

        assertThat(first.getRowVersion()).isEqualTo(second.getRowVersion());

        transactionTemplate.executeWithoutResult(status -> {
            ChargingStationEntity loaded = repository.findById("STATION-LOCK-001").orElseThrow();
            loaded.setStatus(StationStatus.OFFLINE);
            repository.saveAndFlush(loaded);
        });

        second.setLastSeenAt(java.time.Instant.parse("2026-12-01T00:00:00Z"));

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status ->
                repository.saveAndFlush(second)
        )).isInstanceOf(ObjectOptimisticLockingFailureException.class);

        ChargingStationEntity reloaded = repository.findById("STATION-LOCK-001").orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(StationStatus.OFFLINE);
        assertThat(reloaded.getLastSeenAt()).isNull();
        assertThat(reloaded.getRowVersion()).isGreaterThan(0L);
    }
}
