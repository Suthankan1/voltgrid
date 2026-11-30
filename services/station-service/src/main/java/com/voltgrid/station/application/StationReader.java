package com.voltgrid.station.application;

import com.voltgrid.station.domain.ChargingStation;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface StationReader {

    Optional<ChargingStation> findById(String id);

    default Optional<ChargingStation> findByIdForUpdate(String id) {
        return findById(id);
    }

    List<ChargingStation> findAll();

    default List<ChargingStation> findByOrganizationId(String organizationId) {
        return findByOrganizationId(organizationId, Pageable.unpaged());
    }

    /**
     * Stable tenant-scoped listing. Implementations must apply bounds in the data store
     * when {@code pageable} is paged; the default falls back to an in-memory slice only
     * for lightweight test doubles.
     */
    default List<ChargingStation> findByOrganizationId(String organizationId, Pageable pageable) {
        List<ChargingStation> all = findAll().stream()
                .filter(s -> organizationId != null && organizationId.equals(s.organizationId()))
                .sorted((a, b) -> a.id().compareTo(b.id()))
                .toList();
        if (pageable == null || pageable.isUnpaged()) {
            return all;
        }
        int from = (int) Math.min(pageable.getOffset(), all.size());
        int to = (int) Math.min(from + (long) pageable.getPageSize(), all.size());
        return all.subList(from, to);
    }

    default Optional<ChargingStation> findByIdAndOrganizationId(String id, String organizationId) {
        return findById(id)
                .filter(s -> organizationId != null && organizationId.equals(s.organizationId()));
    }
}
