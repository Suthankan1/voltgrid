package com.voltgrid.station.domain.accessibility;

/**
 * Explicit verified values only. {@link #UNKNOWN} must never be inferred as yes/no.
 */
public enum AccessibilityAttributeValue {
    UNKNOWN,
    VERIFIED_YES,
    VERIFIED_NO
}
