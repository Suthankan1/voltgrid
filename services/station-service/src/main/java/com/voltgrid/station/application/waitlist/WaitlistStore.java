package com.voltgrid.station.application.waitlist;

import com.voltgrid.station.domain.waitlist.WaitlistEntry;

import java.util.List;
import java.util.Optional;

public interface WaitlistStore {

    WaitlistEntry save(WaitlistEntry entry);

    Optional<WaitlistEntry> findById(String id);

    Optional<WaitlistEntry> findActive(String organizationId, String stationId, int evseId, String driverSubjectId);

    List<WaitlistEntry> listActive(String organizationId, String stationId, int evseId);
}
