package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.accessibility.AccessibilitySurveyService;
import com.voltgrid.station.domain.accessibility.AccessibilityInferenceMode;

public record AccessibilitySurveyStatusView(
        String inferenceMode,
        boolean inferenceAllowed,
        boolean surveyRecordingAllowed,
        boolean unknownDistinctFromNo
) {
    public static AccessibilitySurveyStatusView current() {
        AccessibilityInferenceMode mode = AccessibilitySurveyService.INFERENCE_MODE;
        return new AccessibilitySurveyStatusView(
                mode.name(),
                mode != AccessibilityInferenceMode.DISABLED,
                true,
                true
        );
    }
}
