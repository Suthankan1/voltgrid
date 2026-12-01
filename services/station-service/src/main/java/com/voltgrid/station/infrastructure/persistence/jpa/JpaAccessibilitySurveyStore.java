package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.accessibility.AccessibilitySurveyStore;
import com.voltgrid.station.domain.accessibility.AccessibilityAttributeValue;
import com.voltgrid.station.domain.accessibility.SiteAccessibilitySurvey;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable DRV-11 accessibility survey store on Flyway V42 {@code site_accessibility_surveys}.
 * Inference remains {@code AccessibilityInferenceMode.DISABLED}.
 */
@Component
public class JpaAccessibilitySurveyStore implements AccessibilitySurveyStore {

    private final SiteAccessibilitySurveyJpaRepository repository;

    public JpaAccessibilitySurveyStore(SiteAccessibilitySurveyJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public SiteAccessibilitySurvey save(SiteAccessibilitySurvey survey) {
        Optional<SiteAccessibilitySurveyEntity> existing = repository.findById(survey.id());
        if (existing.isPresent()) {
            SiteAccessibilitySurveyEntity entity = existing.get();
            entity.replaceMutableState(survey.status());
            return toDomain(repository.saveAndFlush(entity));
        }
        return toDomain(repository.saveAndFlush(fromDomain(survey)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SiteAccessibilitySurvey> findActiveBySite(String organizationId, String siteId) {
        return repository.findFirstByOrganizationIdAndSiteIdAndStatusOrderBySurveyAtDesc(
                        organizationId, siteId, "ACTIVE")
                .map(JpaAccessibilitySurveyStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SiteAccessibilitySurvey> listActiveByOrganization(String organizationId) {
        return repository.findByOrganizationIdAndStatusOrderBySurveyAtDesc(organizationId, "ACTIVE")
                .stream()
                .map(JpaAccessibilitySurveyStore::toDomain)
                .toList();
    }

    private static SiteAccessibilitySurvey toDomain(SiteAccessibilitySurveyEntity entity) {
        return new SiteAccessibilitySurvey(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getSurveyAt(),
                entity.getSource(),
                entity.getSurveyedBy(),
                AccessibilityAttributeValue.valueOf(entity.getWheelchairAccess()),
                AccessibilityAttributeValue.valueOf(entity.getAccessibleParking()),
                AccessibilityAttributeValue.valueOf(entity.getConnectorReach()),
                AccessibilityAttributeValue.valueOf(entity.getApproachPath()),
                AccessibilityAttributeValue.valueOf(entity.getLighting()),
                AccessibilityAttributeValue.valueOf(entity.getAssistanceAvailable()),
                entity.getNotes(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }

    private static SiteAccessibilitySurveyEntity fromDomain(SiteAccessibilitySurvey survey) {
        return new SiteAccessibilitySurveyEntity(
                survey.id(),
                survey.organizationId(),
                survey.siteId(),
                survey.surveyAt(),
                survey.source(),
                survey.surveyedBy(),
                survey.wheelchairAccess().name(),
                survey.accessibleParking().name(),
                survey.connectorReach().name(),
                survey.approachPath().name(),
                survey.lighting().name(),
                survey.assistanceAvailable().name(),
                survey.notes(),
                survey.status(),
                survey.createdAt()
        );
    }
}
