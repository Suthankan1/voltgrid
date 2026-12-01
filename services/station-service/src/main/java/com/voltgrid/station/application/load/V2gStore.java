package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.V2gProgramEnrollment;

import java.util.List;
import java.util.Optional;

public interface V2gStore {

    V2gProgramEnrollment save(V2gProgramEnrollment enrollment);

    Optional<V2gProgramEnrollment> findById(String id);

    List<V2gProgramEnrollment> listBySite(String siteId);
}
