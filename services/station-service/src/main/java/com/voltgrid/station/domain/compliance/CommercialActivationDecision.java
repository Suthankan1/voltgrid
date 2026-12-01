package com.voltgrid.station.domain.compliance;

public record CommercialActivationDecision(
        boolean allowed,
        String reasonCode,
        String detail
) {
    public static CommercialActivationDecision allow(String detail) {
        return new CommercialActivationDecision(true, "ALLOWED", detail);
    }

    public static CommercialActivationDecision deny(String reasonCode, String detail) {
        return new CommercialActivationDecision(false, reasonCode, detail);
    }
}
