package com.transporttycoon.model.goods;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GoodsTypeTest {

    @Test
    void shouldIncludePassengersType() {
        assertEquals(GoodsType.PASSENGERS, GoodsType.valueOf("PASSENGERS"));
        assertFalse(GoodsType.PASSENGERS.isIndustrial());
    }

    @Test
    void shouldContainAtLeastThreeIndustrialGoods() {
        assertTrue(GoodsType.industrialGoods().size() >= 3);
        assertTrue(GoodsType.COAL.isIndustrial());
        assertTrue(GoodsType.STEEL.isIndustrial());
        assertTrue(GoodsType.FOOD.isIndustrial());
    }

    @Test
    void industrialGoodsShouldNotContainPassengers() {
        assertFalse(GoodsType.industrialGoods().contains(GoodsType.PASSENGERS));
    }
}
