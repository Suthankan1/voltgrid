package com.voltgrid.operations.application;

import com.voltgrid.operations.api.graphql.StationOperationalStatus;
import com.voltgrid.operations.api.graphql.StationStatusView;
import com.voltgrid.operations.projection.station.StationStatusProjectionEntity;
import com.voltgrid.operations.projection.station.StationStatusProjectionRepository;
import org.springframework.data.domain.KeysetScrollPosition;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Window;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StationStatusQueryService {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;
    private static final int MIN_PAGE_SIZE = 1;

    private final StationStatusProjectionRepository repository;

    public StationStatusQueryService(StationStatusProjectionRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public StationStatusView findByStationId(String stationId) {
        return repository.findById(stationId)
                .map(this::toView)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public StationStatusView findByStationIdAndOrganizationId(String stationId, String organizationId) {
        if (organizationId == null || organizationId.isBlank()) {
            return findByStationId(stationId);
        }
        return repository.findByStationIdAndOrganizationId(stationId, organizationId)
                .map(this::toView)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public Window<StationStatusView> findAll(
            ScrollPosition position,
            int count,
            StationOperationalStatus status
    ) {
        return findAllByOrganizationId(position, count, status, null);
    }

    @Transactional(readOnly = true)
    public Window<StationStatusView> findAllByOrganizationId(
            ScrollPosition position,
            int count,
            StationOperationalStatus status,
            String organizationId
    ) {
        validatePageSize(count);
        validateCursor(position, organizationId);
        var limit = Limit.of(count);

        if (organizationId == null || organizationId.isBlank()) {
            var projections = status == null
                    ? repository.findAllByOrderByStationIdAsc(position, limit)
                    : repository.findByCurrentStatusOrderByStationIdAsc(status.name(), position, limit);
            return projections.map(this::toView);
        }

        var projections = status == null
                ? repository.findByOrganizationIdOrderByStationIdAsc(organizationId, position, limit)
                : repository.findByOrganizationIdAndCurrentStatusOrderByStationIdAsc(organizationId, status.name(), position, limit);

        return projections.map(this::toView);
    }

    private void validateCursor(ScrollPosition position, String organizationId) {
        if (!(position instanceof KeysetScrollPosition keyset) || !keyset.scrollsForward()) {
            throw new IllegalArgumentException("Invalid station status cursor");
        }
        if (keyset.isInitial()) {
            return;
        }
        if (keyset.getKeys().size() != 1 || !(keyset.getKeys().get("stationId") instanceof String stationId)
                || stationId.isBlank()) {
            throw new IllegalArgumentException("Invalid station status cursor");
        }
        if (organizationId != null && !organizationId.isBlank()
                && !repository.existsByStationIdAndOrganizationId(stationId, organizationId)) {
            throw new IllegalArgumentException("Invalid station status cursor");
        }
    }

    private void validatePageSize(int count) {
        if (count < MIN_PAGE_SIZE || count > MAX_PAGE_SIZE) {
            throw new InvalidStationStatusPageSizeException(MIN_PAGE_SIZE, MAX_PAGE_SIZE);
        }
    }

    private StationStatusView toView(StationStatusProjectionEntity projection) {
        return new StationStatusView(
                projection.getStationId(),
                projection.getCurrentStatus(),
                projection.getLastEventId().toString(),
                projection.getStatusChangedAt().toString(),
                projection.getUpdatedAt().toString()
        );
    }
}
