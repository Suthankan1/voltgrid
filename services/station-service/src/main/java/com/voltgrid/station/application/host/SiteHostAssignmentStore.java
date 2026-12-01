package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.host.SiteHostAssignment;

import java.util.List;
import java.util.Optional;

public interface SiteHostAssignmentStore {

    SiteHostAssignment save(SiteHostAssignment assignment);

    Optional<SiteHostAssignment> findByOrgSiteUser(String organizationId, String siteId, String userId);

    List<SiteHostAssignment> listActiveByOrgUser(String organizationId, String userId);

    List<SiteHostAssignment> listActiveByOrgSite(String organizationId, String siteId);
}
