package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.waitlist.WaitlistService;
import com.voltgrid.station.domain.waitlist.WaitlistEntry;
import com.voltgrid.station.domain.waitlist.WaitlistStatus;

public record WaitlistEntryView(
        String id,
        String organizationId,
        String driverSubjectId,
        String stationId,
        int evseId,
        int position,
        WaitlistStatus status,
        String expiresAt,
        Integer etaSeconds,
        int etaSampleSize,
        boolean etaUncertain,
        boolean guaranteedStartClaimed,
        String createdAt,
        String updatedAt
) {
    public static WaitlistEntryView from(WaitlistEntry entry) {
        return new WaitlistEntryView(
                entry.id(),
                entry.organizationId(),
                entry.driverSubjectId(),
                entry.stationId(),
                entry.evseId(),
                entry.position(),
                entry.status(),
                entry.expiresAt().toString(),
                entry.etaSeconds(),
                entry.etaSampleSize(),
                entry.etaUncertain(),
                false,
                entry.createdAt().toString(),
                entry.updatedAt().toString()
        );
    }

    public static WaitlistEntryView from(WaitlistEntry entry, WaitlistService service) {
        return new WaitlistEntryView(
                entry.id(),
                entry.organizationId(),
                entry.driverSubjectId(),
                entry.stationId(),
                entry.evseId(),
                entry.position(),
                entry.status(),
                entry.expiresAt().toString(),
                entry.etaSeconds(),
                entry.etaSampleSize(),
                entry.etaUncertain(),
                service.mayClaimGuaranteedStartTime(entry),
                entry.createdAt().toString(),
                entry.updatedAt().toString()
        );
    }
}
