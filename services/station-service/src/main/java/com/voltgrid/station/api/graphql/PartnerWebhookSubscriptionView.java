package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.partner.PartnerWebhookStatus;
import com.voltgrid.station.domain.partner.PartnerWebhookSubscription;

import java.util.List;

public record PartnerWebhookSubscriptionView(
        String id,
        String organizationId,
        String clientId,
        String targetUrl,
        String signingSecretFingerprintSha256,
        List<String> eventTypes,
        PartnerWebhookStatus status,
        boolean liveDeliveryAuthorized,
        String note,
        int version,
        String createdAt,
        String updatedAt
) {
    public static PartnerWebhookSubscriptionView from(PartnerWebhookSubscription subscription) {
        return new PartnerWebhookSubscriptionView(
                subscription.id(),
                subscription.organizationId(),
                subscription.clientId(),
                subscription.targetUrl(),
                subscription.signingSecretFingerprintSha256(),
                List.copyOf(subscription.eventTypes()),
                subscription.status(),
                subscription.liveDeliveryAuthorized(),
                subscription.note(),
                subscription.version(),
                subscription.createdAt().toString(),
                subscription.updatedAt().toString()
        );
    }
}
