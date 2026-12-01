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
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * VG-208: under require-auth, a missing AuthorizationClient must not allow
 * RequestStartTransaction to reach the charger wire.
 */
@SpringBootTest(properties = {
        "voltgrid.security.require-auth=false",
        "voltgrid.authorization.required-for-remote-start=true",
        "voltgrid.station.command-dispatch.recovery-enabled=false",
        "voltgrid.station.command-timeout.enabled=false"
})
@Import(PostgresTestConfiguration.class)
class StationCommandMissingAuthClientIntegrationTests {

    @Autowired
    private StationCommandService commandService;

    @Autowired
    private StationCommandDispatchRelay dispatchRelay;

    @Autowired
    private ChargingStationJpaRepository stationRepository;

    @MockitoBean
    private AuthorizationClient authorizationClient;

    private final List<String> outbound = new ArrayList<>();
    private final AtomicInteger sendAttempts = new AtomicInteger();

    @BeforeEach
    void setUp() {
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED));
        stationRepository.save(new ChargingStationEntity(
                "STATION-AUTH-GATE-01", "Auth Gate Station", StationStatus.ONLINE
        ));
        outbound.clear();
        sendAttempts.set(0);
        commandService.setCommandSender(new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                sendAttempts.incrementAndGet();
                outbound.add(messageId + ":" + action + ":" + payloadJson);
                return true;
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return true;
            }
        });
    }

    @Test
    void missingAuthorizationClientRejectsStartUnderRequireAuth() {
        // Leave the durable command REQUESTED + unpublished via authorization UNAVAILABLE retry.
        when(authorizationClient.authorize(anyString(), anyString()))
                .thenThrow(new IllegalStateException("authorization temporarily unavailable"));

        var command = commandService.requestStartTransaction(
                "STATION-AUTH-GATE-01",
                1,
                "RFID-MISSING-CLIENT",
                "91001",
                "missing-auth-client-" + UUID.randomUUID()
        );
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);

        ReflectionTestUtils.setField(dispatchRelay, "authorizationClient", null);
        sendAttempts.set(0);
        outbound.clear();

        assertThat(dispatchRelay.recoverNext()).isTrue();

        var updated = commandService.getCommand(command.id()).orElseThrow();
        assertThat(updated.status()).isEqualTo(CommandStatus.REJECTED);
        assertThat(updated.responsePayload()).contains("AUTHORIZATION_CLIENT_MISSING");
        assertThat(sendAttempts.get()).isZero();
        assertThat(outbound).isEmpty();
    }
}
