package com.voltgrid.station.application.accessibility;

import com.voltgrid.station.domain.accessibility.SiteAccessibilitySurvey;

import java.util.List;
import java.util.Optional;

public interface AccessibilitySurveyStore {

    SiteAccessibilitySurvey save(SiteAccessibilitySurvey survey);

    Optional<SiteAccessibilitySurvey> findActiveBySite(String organizationId, String siteId);

    List<SiteAccessibilitySurvey> listActiveByOrganization(String organizationId);
}
