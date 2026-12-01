package com.voltgrid.station.application.accessibility;

import com.voltgrid.station.domain.accessibility.AccessibilityAttributeValue;
import com.voltgrid.station.domain.accessibility.AccessibilityInferenceMode;
import com.voltgrid.station.domain.accessibility.SiteAccessibilitySurvey;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * DRV-11 accessibility survey foundation.
 * Never infer attributes; {@link AccessibilityInferenceMode#DISABLED}.
 */
@Service
public class AccessibilitySurveyService {

    public static final AccessibilityInferenceMode INFERENCE_MODE = AccessibilityInferenceMode.DISABLED;

    private final AccessibilitySurveyStore store;
    private final Clock clock;

    public AccessibilitySurveyService(AccessibilitySurveyStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public AccessibilityInferenceMode inferenceMode() {
        return INFERENCE_MODE;
    }

    public SiteAccessibilitySurvey recordSurvey(
            String organizationId,
            String siteId,
            Instant surveyAt,
            String source,
            String surveyedBy,
            AccessibilityAttributeValue wheelchairAccess,
            AccessibilityAttributeValue accessibleParking,
            AccessibilityAttributeValue connectorReach,
            AccessibilityAttributeValue approachPath,
            AccessibilityAttributeValue lighting,
            AccessibilityAttributeValue assistanceAvailable,
            String notes
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(siteId, "siteId");
        requireNonBlank(source, "source");
        requireNonBlank(surveyedBy, "surveyedBy");
        Objects.requireNonNull(surveyAt, "surveyAt");
        Objects.requireNonNull(wheelchairAccess, "wheelchairAccess");
        Objects.requireNonNull(accessibleParking, "accessibleParking");
        Objects.requireNonNull(connectorReach, "connectorReach");
        Objects.requireNonNull(approachPath, "approachPath");
        Objects.requireNonNull(lighting, "lighting");
        Objects.requireNonNull(assistanceAvailable, "assistanceAvailable");

        store.findActiveBySite(organizationId, siteId).ifPresent(active -> {
            Instant now = clock.instant();
            store.save(new SiteAccessibilitySurvey(
                    active.id(), active.organizationId(), active.siteId(), active.surveyAt(),
                    active.source(), active.surveyedBy(), active.wheelchairAccess(),
                    active.accessibleParking(), active.connectorReach(), active.approachPath(),
                    active.lighting(), active.assistanceAvailable(), active.notes(),
                    "SUPERSEDED", active.createdAt()
            ));
        });

        Instant now = clock.instant();
        SiteAccessibilitySurvey survey = new SiteAccessibilitySurvey(
                "a11y_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                siteId.trim(),
                surveyAt,
                source.trim(),
                surveyedBy.trim(),
                wheelchairAccess,
                accessibleParking,
                connectorReach,
                approachPath,
                lighting,
                assistanceAvailable,
                notes,
                "ACTIVE",
                now
        );
        return store.save(survey);
    }

    /**
     * Inference path stays disabled — photos/charger type must not invent attributes.
     */
    public AccessibilityAttributeValue inferFromPhotoOrChargerType(String hint) {
        if (INFERENCE_MODE == AccessibilityInferenceMode.DISABLED) {
            return AccessibilityAttributeValue.UNKNOWN;
        }
        throw new UnsupportedOperationException("inference not implemented");
    }

    public Optional<SiteAccessibilitySurvey> activeSurvey(String organizationId, String siteId) {
        return store.findActiveBySite(organizationId, siteId);
    }

    public List<SiteAccessibilitySurvey> filterVerifiedWheelchairAccess(
            String organizationId,
            boolean includeStale
    ) {
        Instant now = clock.instant();
        Duration maxAge = SiteAccessibilitySurvey.DEFAULT_STALE_AFTER;
        return store.listActiveByOrganization(organizationId).stream()
                .filter(s -> s.wheelchairAccess() == AccessibilityAttributeValue.VERIFIED_YES)
                .filter(s -> includeStale || !s.isStale(now, maxAge))
                .toList();
    }

    public boolean isUnknownDistinctFromNo(AccessibilityAttributeValue value) {
        return value == AccessibilityAttributeValue.UNKNOWN;
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
