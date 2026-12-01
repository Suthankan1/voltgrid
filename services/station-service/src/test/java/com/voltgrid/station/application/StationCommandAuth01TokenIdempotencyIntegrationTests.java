package com.voltgrid.station.application;

import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * AUTH-01 token-aware idempotency: fingerprint conflict + safe backfill of null fingerprints.
 */
@SpringBootTest(properties = {
        "voltgrid.security.require-auth=false",
        "voltgrid.station.command-dispatch.recovery-enabled=false"
})
@Import(PostgresTestConfiguration.class)
class StationCommandAuth01TokenIdempotencyIntegrationTests {

    private static final String STATION_ID = "STATION-AUTH01-IDEMP-01";

    @Autowired
    private StationCommandService commandService;

    @Autowired
    private StationCommandJpaRepository commandRepository;

    @Autowired
    private ChargingStationJpaRepository stationRepository;

    @Autowired
    private CommandDispatchSealer sealer;

    @MockitoBean
    private AuthorizationClient authorizationClient;

    private final AtomicInteger sends = new AtomicInteger();

    @BeforeEach
    void setup() {
        sends.set(0);
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED));
        stationRepository.save(new ChargingStationEntity(
                STATION_ID, "AUTH-01 Idempotency", StationStatus.ONLINE, null, "org_voltgrid_default", null));
        commandService.setCommandSender(new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                sends.incrementAndGet();
                return true;
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return true;
            }
        });
    }

    @Test
    void backfillsNullTokenFingerprintThenRejectsConflictingToken() {
        String key = "auth01-backfill-" + UUID.randomUUID();
        var first = commandService.requestStartTransaction(STATION_ID, 1, "RFID-BACKFILL-1", "51001", key);
        assertThat(first.status()).isEqualTo(CommandStatus.PENDING);

        var entity = commandRepository.findById(first.id()).orElseThrow();
        entity.setTokenFingerprint(null);
        commandRepository.saveAndFlush(entity);

        var replay = commandService.requestStartTransaction(STATION_ID, 1, "RFID-BACKFILL-1", "51001", key);
        assertThat(replay.id()).isEqualTo(first.id());
        assertThat(commandRepository.findById(first.id()).orElseThrow().getTokenFingerprint())
                .isEqualTo(sealer.fingerprint("RFID-BACKFILL-1"));
        assertThat(sends.get()).isEqualTo(1);

        assertThatThrownBy(() -> commandService.requestStartTransaction(
                STATION_ID, 1, "RFID-BACKFILL-OTHER", "51001", key))
                .isInstanceOf(ConflictingCommandException.class)
                .hasMessageContaining("Conflicting idToken");
        assertThat(sends.get()).isEqualTo(1);
    }

    @Test
    void sameKeyAndTokenRemainsSingleCommand() {
        String key = "auth01-same-" + UUID.randomUUID();
        var first = commandService.requestStartTransaction(STATION_ID, 2, "RFID-SAME-A", "51002", key);
        var second = commandService.requestStartTransaction(STATION_ID, 2, "RFID-SAME-A", "51002", key);
        assertThat(second.id()).isEqualTo(first.id());
        assertThat(sends.get()).isEqualTo(1);
    }
}
