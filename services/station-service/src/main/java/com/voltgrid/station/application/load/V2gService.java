package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.V2gActivationMode;
import com.voltgrid.station.domain.load.V2gProgramEnrollment;
import com.voltgrid.station.domain.load.V2gProgramStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * ENR-04 demand response / V2G foundation.
 * {@link V2gActivationMode#DISABLED} — opt-in and constraint checks only; no grid export or live bidirectional dispatch.
 */
@Service
public class V2gService {

    public static final V2gActivationMode ACTIVATION_MODE = V2gActivationMode.DISABLED;

    private final V2gStore store;
    private final Clock clock;

    public V2gService(V2gStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public V2gActivationMode activationMode() {
        return ACTIVATION_MODE;
    }

    public V2gProgramEnrollment enroll(
            String organizationId,
            String siteId,
            String stationId,
            int evseId,
            String vehicleId,
            String utilityProgramId,
            boolean vehicleCompatible,
            boolean evseCompatible,
            boolean protocolSupportsBidirectional,
            boolean driverOptIn,
            int exportLimitWatts,
            int requestedExportWatts
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(siteId, "siteId");
        requireNonBlank(stationId, "stationId");
        requireNonBlank(utilityProgramId, "utilityProgramId");
        if (evseId <= 0) {
            throw new IllegalArgumentException("evseId must be > 0");
        }
        if (exportLimitWatts < 0 || requestedExportWatts < 0) {
            throw new IllegalArgumentException("export watts must be >= 0");
        }
        if (requestedExportWatts > exportLimitWatts) {
            throw new IllegalArgumentException("requestedExportWatts exceeds exportLimitWatts");
        }

        Instant now = clock.instant();
        for (V2gProgramEnrollment prior : store.listBySite(siteId)) {
            if (prior.status() == V2gProgramStatus.OPT_IN_RECORDED || prior.status() == V2gProgramStatus.DRAFT) {
                store.save(new V2gProgramEnrollment(
                        prior.id(), prior.organizationId(), prior.siteId(), prior.stationId(), prior.evseId(),
                        prior.vehicleId(), prior.utilityProgramId(), prior.vehicleCompatible(), prior.evseCompatible(),
                        prior.protocolSupportsBidirectional(), prior.driverOptIn(), prior.exportLimitWatts(),
                        prior.plannedExportWatts(), V2gProgramStatus.SUPERSEDED, false,
                        prior.rationale() + " [superseded]", prior.version(), prior.createdAt(), now
                ));
            }
        }

        String reject = null;
        if (!driverOptIn) {
            reject = "Driver opt-in required before V2G planning";
        } else if (utilityProgramId.isBlank()) {
            reject = "Utility program required";
        } else if (!vehicleCompatible || !evseCompatible) {
            reject = "Vehicle/EVSE not marked compatible for bidirectional charging";
        } else if (!protocolSupportsBidirectional) {
            reject = "Protocol stack does not advertise bidirectional support";
        }

        V2gProgramStatus status;
        String rationale;
        int planned = 0;
        if (reject != null) {
            status = V2gProgramStatus.REJECTED;
            rationale = reject + "; grid export remains DISABLED";
        } else {
            status = V2gProgramStatus.OPT_IN_RECORDED;
            planned = requestedExportWatts;
            rationale = "Opt-in and compatibility recorded under export limit; V2G activation DISABLED pending utility/OEM validation";
        }

        return store.save(new V2gProgramEnrollment(
                newId(),
                organizationId.trim(),
                siteId.trim(),
                stationId.trim(),
                evseId,
                vehicleId,
                utilityProgramId.trim(),
                vehicleCompatible,
                evseCompatible,
                protocolSupportsBidirectional,
                driverOptIn,
                exportLimitWatts,
                planned,
                status,
                false,
                rationale,
                1,
                now,
                now
        ));
    }

    public void authorizeGridExport(String enrollmentId) {
        if (ACTIVATION_MODE == V2gActivationMode.DISABLED) {
            throw new IllegalStateException(
                    "V2G/demand-response activation is DISABLED; no grid export without utility/OEM validation"
            );
        }
        throw new UnsupportedOperationException("grid export not implemented");
    }

    public boolean mayDispatchBidirectionalSession(V2gProgramEnrollment enrollment) {
        return false;
    }

    private static String newId() {
        return "v2g_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
