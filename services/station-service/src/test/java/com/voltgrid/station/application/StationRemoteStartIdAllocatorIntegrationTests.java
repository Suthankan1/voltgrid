package com.voltgrid.station.application;

import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "voltgrid.security.require-auth=false",
        "voltgrid.station.command-dispatch.recovery-enabled=false"
})
@Import(PostgresTestConfiguration.class)
class StationRemoteStartIdAllocatorIntegrationTests {

    private static final String STATION_A = "STATION-RSID-A";
    private static final String STATION_B = "STATION-RSID-B";

    @Autowired
    private StationCommandService commandService;

    @Autowired
    private StationRemoteStartIdAllocator allocator;

    @Autowired
    private ChargingStationJpaRepository stationRepository;

    @MockitoBean
    private AuthorizationClient authorizationClient;

    @BeforeEach
    void setup() {
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED));
        stationRepository.save(new ChargingStationEntity(
                STATION_A, "RSID A", StationStatus.ONLINE, null, "org_voltgrid_default", null));
        stationRepository.save(new ChargingStationEntity(
                STATION_B, "RSID B", StationStatus.ONLINE, null, "org_voltgrid_default", null));
        commandService.setCommandSender(new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                return true;
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return true;
            }
        });
    }

    @Test
    void allocatesMonotonicIdsPerStationWhenCallerOmitsRemoteStartId() {
        String stationMono = "STATION-RSID-MONO-" + UUID.randomUUID();
        String stationPeer = "STATION-RSID-PEER-" + UUID.randomUUID();
        stationRepository.save(new ChargingStationEntity(
                stationMono, "RSID Mono", StationStatus.ONLINE, null, "org_voltgrid_default", null));
        stationRepository.save(new ChargingStationEntity(
                stationPeer, "RSID Peer", StationStatus.ONLINE, null, "org_voltgrid_default", null));

        var first = commandService.requestStartTransaction(
                stationMono, 1, "RFID-A1", null, "rsid-a1-" + UUID.randomUUID());
        var second = commandService.requestStartTransaction(
                stationMono, 2, "RFID-A2", null, "rsid-a2-" + UUID.randomUUID());
        var other = commandService.requestStartTransaction(
                stationPeer, 1, "RFID-B1", null, "rsid-b1-" + UUID.randomUUID());

        assertThat(first.remoteStartId()).isPositive();
        assertThat(second.remoteStartId()).isEqualTo(first.remoteStartId() + 1);
        assertThat(other.remoteStartId()).isEqualTo(1);
        assertThat(first.status()).isEqualTo(CommandStatus.PENDING);
        assertThat(second.status()).isEqualTo(CommandStatus.PENDING);
    }

    @Test
    void callerSuppliedIdAdvancesCounterPastManualValue() {
        var manual = commandService.requestStartTransaction(
                STATION_A, 1, "RFID-MANUAL", "50", "rsid-manual-" + UUID.randomUUID());
        assertThat(manual.remoteStartId()).isEqualTo(50);

        var auto = commandService.requestStartTransaction(
                STATION_A, 2, "RFID-AUTO", null, "rsid-auto-" + UUID.randomUUID());
        assertThat(auto.remoteStartId()).isGreaterThan(50);
    }

    @Test
    void concurrentAllocationYieldsUniqueIds() throws Exception {
        int workers = 8;
        Set<Integer> ids = ConcurrentHashMap.newKeySet();
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(workers)) {
            @SuppressWarnings("unchecked")
            Future<Integer>[] futures = new Future[workers];
            for (int i = 0; i < workers; i++) {
                futures[i] = executor.submit(() -> {
                    start.await();
                    return allocator.allocateNext(STATION_A);
                });
            }
            start.countDown();
            for (Future<Integer> future : futures) {
                ids.add(future.get(15, TimeUnit.SECONDS));
            }
        }
        assertThat(ids).hasSize(workers);
        assertThat(ids).allMatch(id -> id > 0);
    }
}
