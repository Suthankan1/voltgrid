package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.SmartChargingSchedule;

import java.util.List;
import java.util.Optional;

public interface SmartChargingStore {

    SmartChargingSchedule save(SmartChargingSchedule schedule);

    Optional<SmartChargingSchedule> findById(String id);

    List<SmartChargingSchedule> listBySite(String siteId);
}
