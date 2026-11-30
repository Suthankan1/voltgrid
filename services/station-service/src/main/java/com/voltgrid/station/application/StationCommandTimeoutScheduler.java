package com.voltgrid.station.application;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "voltgrid.station.command-timeout.enabled", havingValue = "true", matchIfMissing = true)
public class StationCommandTimeoutScheduler {

    private final StationCommandService commandService;

    public StationCommandTimeoutScheduler(StationCommandService commandService) {
        this.commandService = commandService;
    }

    @Scheduled(fixedDelayString = "${voltgrid.station.command-timeout.poll-delay-ms:1000}")
    public void expireOutstandingCommands() {
        commandService.checkTimeouts();
    }
}
