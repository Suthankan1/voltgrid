package com.voltgrid.station.application.resilience;

import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.command.LiveHardwareDispatchMode;
import com.voltgrid.station.domain.resilience.ChargerOfflineCapabilityMode;
import com.voltgrid.station.domain.resilience.DisconnectBillingPosture;
import com.voltgrid.station.domain.resilience.OfflineDisconnectDisposition;
import org.springframework.stereotype.Service;

/**
 * OPS-05 offline / low-connectivity policy foundation.
 * Separates charger offline capability from the PWA shell; does not enable universal offline start
 * or live remote dispatch while disconnected.
 */
@Service
public class OfflineResiliencePolicyService {

    public static final ChargerOfflineCapabilityMode CHARGER_OFFLINE_CAPABILITY_MODE =
            ChargerOfflineCapabilityMode.DISABLED;
    public static final LiveHardwareDispatchMode LIVE_HARDWARE_DISPATCH_MODE =
            LiveHardwareDispatchMode.DISABLED;

    public ChargerOfflineCapabilityMode chargerOfflineCapabilityMode() {
        return CHARGER_OFFLINE_CAPABILITY_MODE;
    }

    public boolean mayOfferUniversalOfflineStart() {
        return false;
    }

    public boolean mayDispatchRemoteCommandWhileStationOffline() {
        return LIVE_HARDWARE_DISPATCH_MODE != LiveHardwareDispatchMode.DISABLED
                && CHARGER_OFFLINE_CAPABILITY_MODE != ChargerOfflineCapabilityMode.DISABLED;
    }

    public boolean mayAuthorizeLocallyOffline() {
        return CHARGER_OFFLINE_CAPABILITY_MODE != ChargerOfflineCapabilityMode.DISABLED;
    }

    /**
     * Maps VG-208 disconnect semantics into OPS-05 billing/dispatch posture.
     * PENDING commands become uncertain for billing; REQUESTED remain recoverable without inventing settlement.
     */
    public OfflineDisconnectDisposition dispositionForDisconnect(
            CommandStatus commandStatus,
            String transactionId
    ) {
        boolean pending = commandStatus == CommandStatus.PENDING;
        boolean hasSession = transactionId != null && !transactionId.isBlank();
        DisconnectBillingPosture posture = hasSession
                ? DisconnectBillingPosture.QUEUE_RECONCILIATION_CANDIDATE
                : DisconnectBillingPosture.NO_DEFINITIVE_BILLING;

        return new OfflineDisconnectDisposition(
                pending,
                hasSession,
                mayDispatchRemoteCommandWhileStationOffline(),
                mayOfferUniversalOfflineStart(),
                posture,
                pending
                        ? "PENDING command marked uncertain on disconnect; no definitive billing"
                        : "disconnect observed; remote dispatch remains gated; no fabricated settlement"
        );
    }

    public boolean shouldOpenIncompleteSessionReconciliation(String transactionId) {
        return transactionId != null && !transactionId.isBlank();
    }
}
