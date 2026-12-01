package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.V2gProgramEnrollment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Unit-test double; production uses {@code JpaV2gStore}. */
public class InMemoryV2gStore implements V2gStore {

    private final Map<String, V2gProgramEnrollment> byId = new ConcurrentHashMap<>();

    @Override
    public V2gProgramEnrollment save(V2gProgramEnrollment enrollment) {
        byId.put(enrollment.id(), enrollment);
        return enrollment;
    }

    @Override
    public Optional<V2gProgramEnrollment> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public List<V2gProgramEnrollment> listBySite(String siteId) {
        List<V2gProgramEnrollment> result = new ArrayList<>();
        for (V2gProgramEnrollment enrollment : byId.values()) {
            if (enrollment.siteId().equals(siteId)) {
                result.add(enrollment);
            }
        }
        result.sort(Comparator.comparing(V2gProgramEnrollment::createdAt));
        return result;
    }
}
