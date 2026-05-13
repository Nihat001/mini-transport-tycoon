package com.transporttycoon.model.save;

import java.io.Serializable;
import java.util.Map;

import com.transporttycoon.model.goods.GoodsType;

/**
 * Serializable snapshot of a city and its demand state.
 *
 * @param startX top-left map x coordinate of the city footprint
 * @param startY top-left map y coordinate of the city footprint
 * @param width footprint width in tiles
 * @param height footprint height in tiles
 * @param name display name
 * @param demandProfile current demand by goods type
 * @param maxDemandProfile maximum demand capacity by goods type
 * @param demandIncreaseRatePerSecond passive demand growth rates by goods type
 */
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
