package com.transporttycoon.model.save;

import java.io.Serializable;
import java.util.Map;
import java.util.Set;

import com.transporttycoon.model.goods.GoodsType;

/**
 * Serializable snapshot of an industrial facility.
 *
 * @param startX top-left map x coordinate of the facility footprint
 * @param startY top-left map y coordinate of the facility footprint
 * @param width footprint width in tiles
 * @param height footprint height in tiles
 * @param name display name
 * @param producedGoods goods this facility produces
 * @param consumedGoods goods this facility consumes
 * @param storedGoods currently stored produced-goods inventory
 * @param consumedGoodsInventory currently stored input inventory
 * @param productionRatePerSecond production rates by goods type
 * @param consumptionRatePerSecond input consumption rates by goods type
 * @param totalConsumedGoods lifetime consumed input counters by goods type
 */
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
