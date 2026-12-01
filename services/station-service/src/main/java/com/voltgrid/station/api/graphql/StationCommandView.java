package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.StationCommand;

public record StationCommandView(
        String id,
        String stationId,
        String action,
        CommandStatus status,
        String idempotencyKey,
        String transactionId,
        Integer evseId,
        Integer remoteStartId,
        String requestedAt,
        String expiresAt,
        String respondedAt,
        String observedAt
) {

    public static StationCommandView from(StationCommand command) {
        return new StationCommandView(
                command.id().toString(),
                command.stationId(),
                command.action(),
                command.status(),
                command.idempotencyKey(),
                command.transactionId(),
                command.evseId(),
                command.remoteStartId(),
                command.requestedAt() == null ? null : command.requestedAt().toString(),
                command.expiresAt() == null ? null : command.expiresAt().toString(),
                command.respondedAt() == null ? null : command.respondedAt().toString(),
                command.observedAt() == null ? null : command.observedAt().toString()
        );
    }
}
