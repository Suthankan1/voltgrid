package com.voltgrid.station.application.promotion;

import com.voltgrid.station.domain.promotion.PromotionRule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Unit-test double; production uses {@code JpaPromotionStore}. */
public class InMemoryPromotionStore implements PromotionStore {

    private final Map<String, PromotionRule> byId = new ConcurrentHashMap<>();

    @Override
    public PromotionRule save(PromotionRule rule) {
        byId.put(rule.id(), rule);
        return rule;
    }

    @Override
    public Optional<PromotionRule> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public List<PromotionRule> listByOrganization(String organizationId) {
        List<PromotionRule> result = new ArrayList<>();
        for (PromotionRule rule : byId.values()) {
            if (rule.organizationId().equals(organizationId)) {
                result.add(rule);
            }
        }
        result.sort(Comparator.comparing(PromotionRule::createdAt));
        return result;
    }
}
