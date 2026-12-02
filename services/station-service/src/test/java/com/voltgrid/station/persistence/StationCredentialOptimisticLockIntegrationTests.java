package com.voltgrid.station.persistence;

import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCredentialEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCredentialJpaRepository;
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
 * Concurrent rotate/revoke-style saves on the same credential row must fail closed
 * via JPA {@code @Version} rather than last-write-wins.
 */
@SpringBootTest(
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false",
                "spring.kafka.listener.auto-startup=false"
        }
)
@Import(PostgresTestConfiguration.class)
class StationCredentialOptimisticLockIntegrationTests {

    private static final String CREDENTIAL_ID = "cred_lock_001";
    private static final String STATION_ID = "STATION-CRED-LOCK-001";

    @Autowired
    private ChargingStationJpaRepository stationRepository;

    @Autowired
    private StationCredentialJpaRepository credentialRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void seed() {
        credentialRepository.findById(CREDENTIAL_ID).ifPresent(credentialRepository::delete);
        credentialRepository.flush();
        stationRepository.findById(STATION_ID).ifPresent(stationRepository::delete);
        stationRepository.flush();

        stationRepository.saveAndFlush(new ChargingStationEntity(
                STATION_ID, "Credential Lock Station", StationStatus.OFFLINE));
        credentialRepository.saveAndFlush(new StationCredentialEntity(
                CREDENTIAL_ID,
                STATION_ID,
                "BASIC_AUTH",
                "pbkdf2:testsalthex:testhashhex",
                "ACTIVE"
        ));
    }

    @Test
    void concurrentStaleCredentialWriteIsRejected() {
        StationCredentialEntity first = credentialRepository.findById(CREDENTIAL_ID).orElseThrow();
        StationCredentialEntity second = credentialRepository.findById(CREDENTIAL_ID).orElseThrow();
        assertThat(first.getRowVersion()).isEqualTo(second.getRowVersion());

        transactionTemplate.executeWithoutResult(status -> {
            StationCredentialEntity loaded = credentialRepository.findById(CREDENTIAL_ID).orElseThrow();
            loaded.setStatus("ROTATED");
            credentialRepository.saveAndFlush(loaded);
        });

        second.setStatus("REVOKED");
        second.setRevokedAt(Instant.parse("2026-12-02T07:40:00Z"));

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status ->
                credentialRepository.saveAndFlush(second)
        )).isInstanceOf(ObjectOptimisticLockingFailureException.class);

        StationCredentialEntity reloaded = credentialRepository.findById(CREDENTIAL_ID).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo("ROTATED");
        assertThat(reloaded.getRevokedAt()).isNull();
        assertThat(reloaded.getRowVersion()).isGreaterThan(0L);
    }
}
