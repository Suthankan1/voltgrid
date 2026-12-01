package com.voltgrid.operations.application.complaint;

import com.voltgrid.operations.domain.complaint.ComplaintSlaPolicyMode;
import com.voltgrid.operations.domain.complaint.ComplaintSlaPolicyVerificationStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

/**
 * ADM-03 SLA facade. Does not hard-code unverified Sri Lankan complaint deadlines.
 */
@Service
public class ComplaintSlaPolicyService {

    public static final ComplaintSlaPolicyMode MODE = ComplaintSlaPolicyMode.DISABLED;
    public static final ComplaintSlaPolicyVerificationStatus VERIFICATION_STATUS =
            ComplaintSlaPolicyVerificationStatus.UNVERIFIED_BY_COUNSEL;

    public ComplaintSlaPolicyMode mode() {
        return MODE;
    }

    public ComplaintSlaPolicyVerificationStatus verificationStatus() {
        return VERIFICATION_STATUS;
    }

    public Optional<Instant> acknowledgementDeadline(Instant filedAt) {
        return Optional.empty();
    }

    public Optional<Instant> resolutionDeadline(Instant filedAt) {
        return Optional.empty();
    }

    public boolean mayDisplaySlaTimers() {
        return MODE != ComplaintSlaPolicyMode.DISABLED
                && VERIFICATION_STATUS != ComplaintSlaPolicyVerificationStatus.UNVERIFIED_BY_COUNSEL;
    }
}
