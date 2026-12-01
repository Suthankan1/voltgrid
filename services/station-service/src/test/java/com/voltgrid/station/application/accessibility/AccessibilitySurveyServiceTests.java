package com.voltgrid.station.application.accessibility;

import com.voltgrid.station.domain.accessibility.AccessibilityAttributeValue;
import com.voltgrid.station.domain.accessibility.AccessibilityInferenceMode;
import com.voltgrid.station.domain.accessibility.SiteAccessibilitySurvey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class AccessibilitySurveyServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private AccessibilitySurveyService service;

    @BeforeEach
    void setUp() {
        service = new AccessibilitySurveyService(new InMemoryAccessibilitySurveyStore(), CLOCK);
    }

    @Test
    void inferenceStaysDisabledAndUnknownIsNotInferredAsNo() {
        assertThat(service.inferenceMode()).isEqualTo(AccessibilityInferenceMode.DISABLED);
        assertThat(service.inferFromPhotoOrChargerType("looks accessible"))
                .isEqualTo(AccessibilityAttributeValue.UNKNOWN);
        assertThat(service.isUnknownDistinctFromNo(AccessibilityAttributeValue.UNKNOWN)).isTrue();
        assertThat(service.isUnknownDistinctFromNo(AccessibilityAttributeValue.VERIFIED_NO)).isFalse();
    }

    @Test
    void recordsSurveySupersedesPriorAndFiltersVerifiedNonStale() {
        var first = service.recordSurvey(
                "org-a", "site-1", NOW.minusSeconds(86400), "field-survey", "surveyor-1",
                AccessibilityAttributeValue.VERIFIED_YES,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.VERIFIED_YES,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                "initial"
        );
        assertThat(first.wheelchairAccess()).isEqualTo(AccessibilityAttributeValue.VERIFIED_YES);

        var second = service.recordSurvey(
                "org-a", "site-1", NOW, "field-survey", "surveyor-2",
                AccessibilityAttributeValue.VERIFIED_YES,
                AccessibilityAttributeValue.VERIFIED_YES,
                AccessibilityAttributeValue.VERIFIED_NO,
                AccessibilityAttributeValue.VERIFIED_YES,
                AccessibilityAttributeValue.VERIFIED_YES,
                AccessibilityAttributeValue.UNKNOWN,
                "updated"
        );
        assertThat(service.activeSurvey("org-a", "site-1").orElseThrow().id()).isEqualTo(second.id());

        service.recordSurvey(
                "org-a", "site-2", NOW.minus(SiteAccessibilitySurvey.DEFAULT_STALE_AFTER).minusSeconds(10),
                "field-survey", "surveyor-1",
                AccessibilityAttributeValue.VERIFIED_YES,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                AccessibilityAttributeValue.UNKNOWN,
                "stale"
        );

        assertThat(service.filterVerifiedWheelchairAccess("org-a", false))
                .extracting(SiteAccessibilitySurvey::siteId)
                .containsExactly("site-1");
        assertThat(service.filterVerifiedWheelchairAccess("org-a", true))
                .extracting(SiteAccessibilitySurvey::siteId)
                .containsExactlyInAnyOrder("site-1", "site-2");
    }
}
