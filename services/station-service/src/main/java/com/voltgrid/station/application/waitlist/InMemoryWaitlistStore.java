package com.voltgrid.station.application.waitlist;

import com.voltgrid.station.domain.waitlist.WaitlistEntry;
import com.voltgrid.station.domain.waitlist.WaitlistStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaWaitlistStore}.
 */
public class InMemoryWaitlistStore implements WaitlistStore {

    private final Map<String, WaitlistEntry> byId = new ConcurrentHashMap<>();

    @Override
    public WaitlistEntry save(WaitlistEntry entry) {
        byId.put(entry.id(), entry);
        return entry;
    }

    @Override
    public Optional<WaitlistEntry> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<WaitlistEntry> findActive(
            String organizationId, String stationId, int evseId, String driverSubjectId
    ) {
        return byId.values().stream()
                .filter(e -> e.organizationId().equals(organizationId)
                        && e.stationId().equals(stationId)
                        && e.evseId() == evseId
                        && e.driverSubjectId().equals(driverSubjectId)
                        && (e.status() == WaitlistStatus.WAITING || e.status() == WaitlistStatus.NOTIFIED))
                .findFirst();
    }

    @Override
    public List<WaitlistEntry> listActive(String organizationId, String stationId, int evseId) {
        List<WaitlistEntry> result = new ArrayList<>();
        for (WaitlistEntry entry : byId.values()) {
            if (entry.organizationId().equals(organizationId) && entry.stationId().equals(stationId)
                    && entry.evseId() == evseId
                    && (entry.status() == WaitlistStatus.WAITING || entry.status() == WaitlistStatus.NOTIFIED)) {
                result.add(entry);
            }
        }
        result.sort(Comparator.comparingInt(WaitlistEntry::position));
        return result;
    }
}
