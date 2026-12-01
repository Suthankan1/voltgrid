package com.voltgrid.operations.application.complaint;

import com.voltgrid.operations.domain.complaint.ComplaintSlaPolicyMode;
import com.voltgrid.operations.domain.complaint.ComplaintSlaPolicyVerificationStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class ComplaintSlaPolicyServiceTests {

    private final ComplaintSlaPolicyService service = new ComplaintSlaPolicyService();

    @Test
    void deadlinesRemainEmptyWhileUnverifiedAndDisabled() {
        Instant filed = Instant.parse("2026-12-01T06:00:00Z");
        assertThat(service.mode()).isEqualTo(ComplaintSlaPolicyMode.DISABLED);
        assertThat(service.verificationStatus())
                .isEqualTo(ComplaintSlaPolicyVerificationStatus.UNVERIFIED_BY_COUNSEL);
        assertThat(service.acknowledgementDeadline(filed)).isEmpty();
        assertThat(service.resolutionDeadline(filed)).isEmpty();
        assertThat(service.mayDisplaySlaTimers()).isFalse();
    }
}
