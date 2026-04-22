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
    void constructorShouldRejectCitiesSmallerThanThreeByThree() {
        assertThrows(IllegalArgumentException.class, () -> new City(0, 0, 2, 3, "Too Narrow"));
        assertThrows(IllegalArgumentException.class, () -> new City(0, 0, 3, 2, "Too Short"));
        assertThrows(IllegalArgumentException.class, () -> new City(0, 0, 1, 1, "Too Small"));
    }

    @Test
    void constructorShouldAcceptMinimumThreeByThreeCity() {
        City city = new City(1, 2, 3, 3, "Minimum City");

        assertEquals(3, city.getWidth());
        assertEquals(3, city.getHeight());
        assertTrue(city.contains(1, 2));
        assertTrue(city.contains(3, 4));
    }

    @Test
    void shouldRejectInvalidDemandUpdates() {
        City city = new City(0, 0, 3, 3, "Delta");

        assertThrows(IllegalArgumentException.class, () -> city.setDemandFor(null, 10));
        assertThrows(IllegalArgumentException.class, () -> city.setDemandFor(GoodsType.COAL, -1));
    }

    @Test
    void shouldSupportDemandOnlyForPassengersAndFinishedGoods() {
        City city = new City(0, 0, 4, 4, "Harbor");

        assertTrue(city.supportsDemandFor(GoodsType.PASSENGERS));
        assertTrue(city.supportsDemandFor(GoodsType.FOOD));
        assertTrue(city.supportsDemandFor(GoodsType.STEEL));
        assertEquals(0, city.getDemandFor(GoodsType.COAL));
    }

    @Test
    void deliverGoodsShouldReduceOutstandingDemandAndReturnAcceptedUnits() {
        City city = new City(1, 1, 3, 3, "Westfield");
        city.setDemandFor(GoodsType.FOOD, 50);

        int accepted = city.deliverGoods(GoodsType.FOOD, 30);

        assertEquals(30, accepted);
        assertEquals(20, city.getDemandFor(GoodsType.FOOD));
    }

    @Test
    void deliverGoodsShouldCapAcceptedUnitsToCurrentDemand() {
        City city = new City(1, 1, 3, 3, "Westfield");
        city.setDemandFor(GoodsType.STEEL, 10);

        int accepted = city.deliverGoods(GoodsType.STEEL, 30);

        assertEquals(10, accepted);
        assertEquals(0, city.getDemandFor(GoodsType.STEEL));
    }

    @Test
    void demandTickShouldIncreaseDemandUsingConfiguredRateAndRespectMaxCap() {
        City city = new City(2, 2, 4, 4, "Northport");
        city.setDemandFor(GoodsType.PASSENGERS, 0);
        city.setMaxDemandFor(GoodsType.PASSENGERS, 5);
        city.setDemandIncreaseRatePerSecond(GoodsType.PASSENGERS, 2.0);

        city.applyDemandTick(1.2); // +2
        city.applyDemandTick(1.2); // +2
        city.applyDemandTick(1.2); // +1 (capped)

        assertEquals(5, city.getDemandFor(GoodsType.PASSENGERS));
    }

    @Test
    void shouldRejectDeliveriesAndRatesForUnsupportedOrInvalidDemandInputs() {
        City city = new City(0, 0, 3, 3, "Delta");

        assertThrows(IllegalArgumentException.class, () -> city.deliverGoods(GoodsType.COAL, 10));
        assertThrows(IllegalArgumentException.class, () -> city.deliverGoods(GoodsType.FOOD, -1));
        assertThrows(IllegalArgumentException.class, () -> city.setDemandIncreaseRatePerSecond(GoodsType.STEEL, -0.1));
        assertThrows(IllegalArgumentException.class, () -> city.setMaxDemandFor(GoodsType.FOOD, -1));
    }
}
