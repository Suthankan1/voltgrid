package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.StationReader;
import com.voltgrid.station.domain.ChargingStation;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class JpaStationReader implements StationReader {

    private final ChargingStationJpaRepository repository;

    public JpaStationReader(ChargingStationJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<ChargingStation> findById(String id) {
        return repository.findById(id)
                .map(this::toDomain);
    }

    @Override
    public Optional<ChargingStation> findByIdForUpdate(String id) {
        return repository.findByIdForUpdate(id).map(this::toDomain);
    }

    @Override
    public List<ChargingStation> findAll() {
        return repository.findAll()
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<ChargingStation> findByOrganizationId(String organizationId) {
        return findByOrganizationId(organizationId, Pageable.unpaged());
    }

    @Override
    public List<ChargingStation> findByOrganizationId(String organizationId, Pageable pageable) {
        if (organizationId == null || organizationId.isBlank()) {
            return List.of();
        }
        Pageable effective = pageable == null ? Pageable.unpaged() : pageable;
        return repository.findByOrganizationIdOrderByIdAsc(organizationId, effective)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Optional<ChargingStation> findByIdAndOrganizationId(String id, String organizationId) {
        if (organizationId == null || organizationId.isBlank()) {
            return Optional.empty();
        }
        return repository.findByIdAndOrganizationId(id, organizationId).map(this::toDomain);
    }

    private ChargingStation toDomain(ChargingStationEntity entity) {
        return new ChargingStation(
                entity.getId(),
                entity.getName(),
                entity.getStatus(),
                entity.getLastSeenAt(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getConnectionGeneration(),
                entity.getStatusSequenceNumber()
        );
    }
}
