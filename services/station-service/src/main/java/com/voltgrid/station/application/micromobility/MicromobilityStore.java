package com.voltgrid.station.application.micromobility;

import com.voltgrid.station.domain.micromobility.MicromobilityEvseCapability;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleProfile;

import java.util.List;
import java.util.Optional;

public interface MicromobilityStore {

    MicromobilityVehicleProfile saveProfile(MicromobilityVehicleProfile profile);

    Optional<MicromobilityVehicleProfile> findProfile(String profileId);

    MicromobilityEvseCapability saveCapability(MicromobilityEvseCapability capability);

    List<MicromobilityEvseCapability> listCapabilities(String stationId, int evseId);
}
