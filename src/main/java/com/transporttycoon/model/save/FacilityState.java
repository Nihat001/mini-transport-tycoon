package com.transporttycoon.model.save;

import java.io.Serializable;
import java.util.Map;
import java.util.Set;

import com.transporttycoon.model.goods.GoodsType;

public record FacilityState(
        int startX,
        int startY,
        int width,
        int height,
        String name,
        Set<GoodsType> producedGoods,
        Set<GoodsType> consumedGoods,
        Map<GoodsType, Integer> storedGoods,
        Map<GoodsType, Integer> consumedGoodsInventory,
        Map<GoodsType, Double> productionRatePerSecond,
        Map<GoodsType, Double> consumptionRatePerSecond,
        Map<GoodsType, Integer> totalConsumedGoods
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
