package com.voltgrid.station.application.micromobility;

import com.voltgrid.station.domain.micromobility.MicromobilityEvseCapability;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Unit-test double; production uses {@code JpaMicromobilityStore}. */
public class InMemoryMicromobilityStore implements MicromobilityStore {

    private final Map<String, MicromobilityVehicleProfile> profiles = new ConcurrentHashMap<>();
    private final Map<String, MicromobilityEvseCapability> capabilities = new ConcurrentHashMap<>();

    @Override
    public MicromobilityVehicleProfile saveProfile(MicromobilityVehicleProfile profile) {
        profiles.put(profile.id(), profile);
        return profile;
    }

    @Override
    public Optional<MicromobilityVehicleProfile> findProfile(String profileId) {
        return Optional.ofNullable(profiles.get(profileId));
    }

    @Override
    public MicromobilityEvseCapability saveCapability(MicromobilityEvseCapability capability) {
        capabilities.put(capability.id(), capability);
        return capability;
    }

    @Override
    public List<MicromobilityEvseCapability> listCapabilities(String stationId, int evseId) {
        List<MicromobilityEvseCapability> result = new ArrayList<>();
        for (MicromobilityEvseCapability capability : capabilities.values()) {
            if (capability.stationId().equals(stationId) && capability.evseId() == evseId
                    && "ACTIVE".equals(capability.status())) {
                result.add(capability);
            }
        }
        return result;
    }
}
