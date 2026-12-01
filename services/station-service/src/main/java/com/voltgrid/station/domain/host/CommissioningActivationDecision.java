package com.voltgrid.station.domain.host;

public record CommissioningActivationDecision(
        boolean allowed,
        String reasonCode,
        String detail
) {
    public static CommissioningActivationDecision allow(String detail) {
        return new CommissioningActivationDecision(true, "ALLOWED", detail);
    }

    public static CommissioningActivationDecision deny(String reasonCode, String detail) {
        return new CommissioningActivationDecision(false, reasonCode, detail);
    }
}
