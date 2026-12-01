package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.StationConnectorWriter;
import com.voltgrid.station.domain.StationConnector;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class JpaStationConnectorWriter
        implements StationConnectorWriter {

    private final StationConnectorJpaRepository repository;
    private final StationEvseJpaRepository evseRepository;

    public JpaStationConnectorWriter(
            StationConnectorJpaRepository repository,
            StationEvseJpaRepository evseRepository
    ) {
        this.repository = repository;
        this.evseRepository = evseRepository;
    }

    @Override
    @Transactional
    public void save(StationConnector connector) {
        StationEvseId evseId = new StationEvseId(connector.stationId(), connector.evseId());
        if (!evseRepository.existsById(evseId)) {
            evseRepository.save(new StationEvseEntity(evseId));
        }

        StationConnectorId id = new StationConnectorId(
                connector.stationId(),
                connector.evseId(),
                connector.connectorId()
        );
        StationConnectorEntity entity = repository.findById(id).orElseGet(
                () -> new StationConnectorEntity(id, connector.status(), connector.statusUpdatedAt())
        );
        entity.applyStatus(connector.status(), connector.statusUpdatedAt());
        entity.applyCapability(
                connector.connectorStandard(),
                connector.powerType(),
                connector.ratedCurrentAmps(),
                connector.ratedPowerKw(),
                connector.supportedCommandsJson(),
                connector.capabilitySource(),
                connector.capabilityVerifiedAt(),
                connector.capabilityVersion()
        );
        repository.save(entity);
    }
}
