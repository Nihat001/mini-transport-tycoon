package com.transporttycoon.model.facility;

import com.transporttycoon.model.goods.GoodsType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CityTest {

    @Test
    void shouldExposeDefaultDemandProfileForPassengersAndGoods() {
        City city = new City(2, 3, 4, 4, "Northport");

        assertTrue(city.getDemandFor(GoodsType.PASSENGERS) > 0);
        assertTrue(city.getDemandFor(GoodsType.FOOD) > 0);
        assertTrue(city.getDemandFor(GoodsType.STEEL) > 0);
    }

    @Test
    void shouldAllowUpdatingDemandForSpecificGoodsType() {
        City city = new City(0, 0, 3, 3, "Delta");

        city.setDemandFor(GoodsType.FOOD, 95);

        assertEquals(95, city.getDemandFor(GoodsType.FOOD));
    }

    @Test
    void shouldRejectInvalidDemandUpdates() {
        City city = new City(0, 0, 3, 3, "Delta");

        assertThrows(IllegalArgumentException.class, () -> city.setDemandFor(null, 10));
        assertThrows(IllegalArgumentException.class, () -> city.setDemandFor(GoodsType.COAL, -1));
    }
}
