package com.voltgrid.station.application;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "voltgrid.station.command-dispatch.recovery-enabled", havingValue = "true")
public class StationCommandDispatchScheduler {

    private static final int MAX_PER_POLL = 25;

    private final StationCommandDispatchRelay relay;

    public StationCommandDispatchScheduler(StationCommandDispatchRelay relay) {
        this.relay = relay;
    }

    @Scheduled(fixedDelayString = "${voltgrid.station.command-dispatch.poll-delay-ms:1000}")
    public void recoverOutstandingCommands() {
        for (int recovered = 0; recovered < MAX_PER_POLL; recovered++) {
            if (!relay.recoverNextScheduled()) {
                return;
            }
        }
    }
}
