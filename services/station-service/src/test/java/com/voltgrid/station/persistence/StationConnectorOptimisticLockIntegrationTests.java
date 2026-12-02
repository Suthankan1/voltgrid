package com.voltgrid.station.persistence;

import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationConnectorEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.StationConnectorId;
import com.voltgrid.station.infrastructure.persistence.jpa.StationConnectorJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationEvseEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.StationEvseId;
import com.voltgrid.station.infrastructure.persistence.jpa.StationEvseJpaRepository;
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

@SpringBootTest(
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false",
                "spring.kafka.listener.auto-startup=false"
        }
)
@Import(PostgresTestConfiguration.class)
class StationConnectorOptimisticLockIntegrationTests {

    private static final String STATION_ID = "STATION-CONN-LOCK-001";
    private static final StationConnectorId CONNECTOR_ID =
            new StationConnectorId(STATION_ID, 1, 1);

    @Autowired
    private ChargingStationJpaRepository stationRepository;

    @Autowired
    private StationEvseJpaRepository evseRepository;

    @Autowired
    private StationConnectorJpaRepository connectorRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void seed() {
        connectorRepository.findById(CONNECTOR_ID).ifPresent(connectorRepository::delete);
        connectorRepository.flush();
        evseRepository.findById(new StationEvseId(STATION_ID, 1)).ifPresent(evseRepository::delete);
        evseRepository.flush();
        stationRepository.findById(STATION_ID).ifPresent(stationRepository::delete);
        stationRepository.flush();

        stationRepository.saveAndFlush(new ChargingStationEntity(
                STATION_ID, "Connector lock station", StationStatus.ONLINE));
        evseRepository.saveAndFlush(new StationEvseEntity(new StationEvseId(STATION_ID, 1)));
        connectorRepository.saveAndFlush(new StationConnectorEntity(
                CONNECTOR_ID,
                ConnectorStatus.AVAILABLE,
                Instant.parse("2026-12-02T06:00:00Z")
        ));
    }

    @Test
    void concurrentStaleConnectorWriteIsRejected() {
        StationConnectorEntity first = connectorRepository.findById(CONNECTOR_ID).orElseThrow();
        StationConnectorEntity second = connectorRepository.findById(CONNECTOR_ID).orElseThrow();
        assertThat(first.getRowVersion()).isEqualTo(second.getRowVersion());

        transactionTemplate.executeWithoutResult(status -> {
            StationConnectorEntity loaded = connectorRepository.findById(CONNECTOR_ID).orElseThrow();
            loaded.applyStatus(ConnectorStatus.OCCUPIED, Instant.parse("2026-12-02T06:01:00Z"));
            connectorRepository.saveAndFlush(loaded);
        });

        second.applyCapability(
                "CCS2",
                "DC",
                null,
                null,
                null,
                "OPERATOR",
                Instant.parse("2026-12-02T06:02:00Z"),
                2
        );

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status ->
                connectorRepository.saveAndFlush(second)
        )).isInstanceOf(ObjectOptimisticLockingFailureException.class);

        StationConnectorEntity reloaded = connectorRepository.findById(CONNECTOR_ID).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(ConnectorStatus.OCCUPIED);
        assertThat(reloaded.getConnectorStandard()).isNull();
        assertThat(reloaded.getRowVersion()).isGreaterThan(0L);
    }
}
