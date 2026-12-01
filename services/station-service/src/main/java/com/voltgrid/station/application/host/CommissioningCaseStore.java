package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.host.CommissioningCase;
import com.voltgrid.station.domain.host.CommissioningEvidence;

import java.util.List;
import java.util.Optional;

public interface CommissioningCaseStore {

    CommissioningCase saveCase(CommissioningCase commissioningCase);

    CommissioningEvidence saveEvidence(CommissioningEvidence evidence);

    Optional<CommissioningCase> findById(String caseId);

    Optional<CommissioningCase> findLatest(String organizationId, String siteId, String caseKey);

    List<CommissioningCase> listVersions(String organizationId, String siteId, String caseKey);
}
