package com.transporttycoon.model.save;

import java.io.Serializable;
import java.util.Map;

import com.transporttycoon.model.goods.GoodsType;

public record CityState(
        int startX,
        int startY,
        int width,
        int height,
        String name,
        Map<GoodsType, Integer> demandProfile,
        Map<GoodsType, Integer> maxDemandProfile,
        Map<GoodsType, Double> demandIncreaseRatePerSecond
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
