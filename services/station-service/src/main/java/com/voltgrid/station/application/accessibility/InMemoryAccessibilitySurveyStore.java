package com.voltgrid.station.application.accessibility;

import com.voltgrid.station.domain.accessibility.SiteAccessibilitySurvey;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaAccessibilitySurveyStore}.
 */
public class InMemoryAccessibilitySurveyStore implements AccessibilitySurveyStore {

    private final Map<String, SiteAccessibilitySurvey> byId = new ConcurrentHashMap<>();

    @Override
    public SiteAccessibilitySurvey save(SiteAccessibilitySurvey survey) {
        byId.put(survey.id(), survey);
        return survey;
    }

    @Override
    public Optional<SiteAccessibilitySurvey> findActiveBySite(String organizationId, String siteId) {
        return byId.values().stream()
                .filter(s -> s.organizationId().equals(organizationId)
                        && s.siteId().equals(siteId)
                        && "ACTIVE".equals(s.status()))
                .max(Comparator.comparing(SiteAccessibilitySurvey::surveyAt));
    }

    @Override
    public List<SiteAccessibilitySurvey> listActiveByOrganization(String organizationId) {
        List<SiteAccessibilitySurvey> result = new ArrayList<>();
        for (SiteAccessibilitySurvey survey : byId.values()) {
            if (survey.organizationId().equals(organizationId) && "ACTIVE".equals(survey.status())) {
                result.add(survey);
            }
        }
        result.sort(Comparator.comparing(SiteAccessibilitySurvey::surveyAt).reversed());
        return result;
    }
}
