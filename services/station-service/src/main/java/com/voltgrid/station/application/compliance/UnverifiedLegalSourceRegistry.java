package com.voltgrid.station.application.compliance;

import org.springframework.stereotype.Component;

@Component
public class UnverifiedLegalSourceRegistry implements LegalSourceRegistry {
    @Override
    public boolean isCounselVerified(String legalSourceId) {
        return false;
    }
}
