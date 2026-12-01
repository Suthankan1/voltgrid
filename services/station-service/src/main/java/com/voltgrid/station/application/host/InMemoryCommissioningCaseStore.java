package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.host.CommissioningCase;
import com.voltgrid.station.domain.host.CommissioningEvidence;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaCommissioningCaseStore}.
 */
public class InMemoryCommissioningCaseStore implements CommissioningCaseStore {

    private final Map<String, CommissioningCase> cases = new ConcurrentHashMap<>();
    private final Map<String, List<CommissioningEvidence>> evidenceByCase = new ConcurrentHashMap<>();

    @Override
    public CommissioningCase saveCase(CommissioningCase commissioningCase) {
        List<CommissioningEvidence> evidence = evidenceByCase.getOrDefault(
                commissioningCase.id(), List.copyOf(commissioningCase.evidence())
        );
        CommissioningCase stored = commissioningCase.withEvidence(evidence);
        cases.put(stored.id(), stored);
        return stored;
    }

    @Override
    public CommissioningEvidence saveEvidence(CommissioningEvidence evidence) {
        evidenceByCase.compute(evidence.caseId(), (id, existing) -> {
            List<CommissioningEvidence> next = new ArrayList<>(existing == null ? List.of() : existing);
            next.removeIf(e -> e.evidenceType() == evidence.evidenceType());
            next.add(evidence);
            return List.copyOf(next);
        });
        CommissioningCase current = cases.get(evidence.caseId());
        if (current != null) {
            cases.put(current.id(), current.withEvidence(evidenceByCase.get(evidence.caseId())));
        }
        return evidence;
    }

    @Override
    public Optional<CommissioningCase> findById(String caseId) {
        return Optional.ofNullable(cases.get(caseId)).map(this::hydrate);
    }

    @Override
    public Optional<CommissioningCase> findLatest(String organizationId, String siteId, String caseKey) {
        return listVersions(organizationId, siteId, caseKey).stream().findFirst();
    }

    @Override
    public List<CommissioningCase> listVersions(String organizationId, String siteId, String caseKey) {
        List<CommissioningCase> versions = new ArrayList<>();
        for (CommissioningCase c : cases.values()) {
            if (c.organizationId().equals(organizationId)
                    && c.siteId().equals(siteId)
                    && c.caseKey().equals(caseKey)) {
                versions.add(hydrate(c));
            }
        }
        versions.sort(Comparator.comparingInt(CommissioningCase::version).reversed());
        return versions;
    }

    private CommissioningCase hydrate(CommissioningCase c) {
        return c.withEvidence(evidenceByCase.getOrDefault(c.id(), List.of()));
    }
}
