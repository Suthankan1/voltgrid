package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.SmartChargingSchedule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Unit-test double; production uses {@code JpaSmartChargingStore}. */
public class InMemorySmartChargingStore implements SmartChargingStore {

    private final Map<String, SmartChargingSchedule> byId = new ConcurrentHashMap<>();

    @Override
    public SmartChargingSchedule save(SmartChargingSchedule schedule) {
        byId.put(schedule.id(), schedule);
        return schedule;
    }

    @Override
    public Optional<SmartChargingSchedule> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public List<SmartChargingSchedule> listBySite(String siteId) {
        List<SmartChargingSchedule> result = new ArrayList<>();
        for (SmartChargingSchedule schedule : byId.values()) {
            if (schedule.siteId().equals(siteId)) {
                result.add(schedule);
            }
        }
        result.sort(Comparator.comparing(SmartChargingSchedule::createdAt));
        return result;
    }
}
