package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.host.SiteHostAssignment;
import com.voltgrid.station.domain.host.SiteHostAssignmentStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaSiteHostAssignmentStore}.
 */
public class InMemorySiteHostAssignmentStore implements SiteHostAssignmentStore {

    private final Map<String, SiteHostAssignment> byId = new ConcurrentHashMap<>();

    @Override
    public SiteHostAssignment save(SiteHostAssignment assignment) {
        byId.put(assignment.id(), assignment);
        return assignment;
    }

    @Override
    public Optional<SiteHostAssignment> findByOrgSiteUser(String organizationId, String siteId, String userId) {
        return byId.values().stream()
                .filter(a -> a.organizationId().equals(organizationId)
                        && a.siteId().equals(siteId)
                        && a.userId().equals(userId))
                .findFirst();
    }

    @Override
    public List<SiteHostAssignment> listActiveByOrgUser(String organizationId, String userId) {
        List<SiteHostAssignment> result = new ArrayList<>();
        for (SiteHostAssignment assignment : byId.values()) {
            if (assignment.organizationId().equals(organizationId)
                    && assignment.userId().equals(userId)
                    && assignment.status() == SiteHostAssignmentStatus.ACTIVE) {
                result.add(assignment);
            }
        }
        result.sort(Comparator.comparing(SiteHostAssignment::siteId));
        return result;
    }

    @Override
    public List<SiteHostAssignment> listActiveByOrgSite(String organizationId, String siteId) {
        List<SiteHostAssignment> result = new ArrayList<>();
        for (SiteHostAssignment assignment : byId.values()) {
            if (assignment.organizationId().equals(organizationId)
                    && assignment.siteId().equals(siteId)
                    && assignment.status() == SiteHostAssignmentStatus.ACTIVE) {
                result.add(assignment);
            }
        }
        result.sort(Comparator.comparing(SiteHostAssignment::userId));
        return result;
    }
}
