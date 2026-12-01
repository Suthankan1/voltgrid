package com.voltgrid.station.api.graphql;

import jakarta.validation.constraints.NotBlank;

/**
 * PAY-05 issue input. Payment capture stays disabled; meterQuality defaults to VALID for estimates.
 */
public record IssueSessionReceiptInput(
        @NotBlank String organizationId,
        @NotBlank String stationId,
        @NotBlank String transactionId,
        @NotBlank String quoteId,
        Double energyKwh,
        Double durationMinutes,
        Double idleMinutes,
        String meterQuality
) {
}
