package com.voltgrid.station.application.promotion;

import com.voltgrid.station.domain.promotion.PromotionRule;

import java.util.List;
import java.util.Optional;

public interface PromotionStore {

    PromotionRule save(PromotionRule rule);

    Optional<PromotionRule> findById(String id);

    List<PromotionRule> listByOrganization(String organizationId);
}
