package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.promotion.PromotionService;
import com.voltgrid.station.domain.promotion.PromotionApplicationMode;

public record PromotionStatusView(
        String applicationMode,
        boolean liveApplicationAllowed,
        boolean sandboxPublishAllowed,
        boolean historicBillMutationAllowed
) {
    public static PromotionStatusView current() {
        PromotionApplicationMode mode = PromotionService.APPLICATION_MODE;
        return new PromotionStatusView(
                mode.name(),
                mode != PromotionApplicationMode.DISABLED,
                true,
                false
        );
    }
}
