package com.voltgrid.station.domain.gateway;

/**
 * PAY-02 compliant sandbox payment options (two distinct methods).
 * Not evidence of licensed-provider approval.
 */
public enum GatewayPaymentOption {
    HOSTED_CARD_CHECKOUT,
    BANK_ACCOUNT_REDIRECT
}
