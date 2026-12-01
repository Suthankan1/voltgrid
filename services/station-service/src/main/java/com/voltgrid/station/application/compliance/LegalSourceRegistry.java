package com.voltgrid.station.application.compliance;

/**
 * Counsel-verification status for legal source IDs referenced by compliance records.
 * Default implementation returns false for every source until owner/counsel updates it.
 */
public interface LegalSourceRegistry {
    boolean isCounselVerified(String legalSourceId);
}
