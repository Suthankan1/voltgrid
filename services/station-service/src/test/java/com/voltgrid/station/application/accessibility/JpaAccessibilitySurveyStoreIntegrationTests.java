package com.voltgrid.station.application.accessibility;

import com.voltgrid.station.domain.accessibility.AccessibilityAttributeValue;
import com.voltgrid.station.domain.accessibility.AccessibilityInferenceMode;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaAccessibilitySurveyStore;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteAccessibilitySurveyJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "voltgrid.security.require-auth=false",
                "voltgrid.ocpp.auth-required=false",
                "voltgrid.ocpp.require-secure-transport=false",
                "management.otlp.metrics.export.enabled=false"
        }
)
@Import(PostgresTestConfiguration.class)
class JpaAccessibilitySurveyStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T16:45:00Z");
    private static final String ORG = "org_voltgrid_default";
    private static final String SITE = "site_drv11_it";

    @Autowired
    private JpaAccessibilitySurveyStore store;

    @Autowired
    private SiteAccessibilitySurveyJpaRepository repository;

    @Autowired
    private SiteJpaRepository siteRepository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
        siteRepository.findById(SITE).ifPresent(siteRepository::delete);
        siteRepository.saveAndFlush(new SiteEntity(SITE, ORG, "DRV-11 IT Site", "ACTIVE"));
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaAccessibilitySurveyStore.class);
        assertThat(store).isNotInstanceOf(InMemoryAccessibilitySurveyStore.class);
    }

    @Test
    void recordAndSupersedeSurviveReloadWithInferenceDisabled() {
        AccessibilitySurveyService service = new AccessibilitySurveyService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.inferenceMode()).isEqualTo(AccessibilityInferenceMode.DISABLED);
        assertThat(service.inferFromPhotoOrChargerType("wheelchair ramp")).isEqualTo(AccessibilityAttributeValue.UNKNOWN);

        var first = service.recordSurvey(
                ORG, SITE, NOW.minusSeconds(3600), "field-survey", "surveyor-1",
                AccessibilityAttributeValue.VERIFIED_YES,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                "initial"
        );
        assertThat(first.status()).isEqualTo("ACTIVE");

        var second = service.recordSurvey(
                ORG, SITE, NOW, "field-survey", "surveyor-2",
                AccessibilityAttributeValue.VERIFIED_NO,
                AccessibilityAttributeValue.VERIFIED_YES,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                "updated"
        );
        assertThat(second.wheelchairAccess()).isEqualTo(AccessibilityAttributeValue.VERIFIED_NO);
        assertThat(store.findActiveBySite(ORG, SITE).orElseThrow().id()).isEqualTo(second.id());
        assertThat(store.findActiveBySite(ORG, SITE).orElseThrow().status()).isEqualTo("ACTIVE");
        assertThat(repository.findById(first.id()).orElseThrow().getStatus()).isEqualTo("SUPERSEDED");
    }
}
