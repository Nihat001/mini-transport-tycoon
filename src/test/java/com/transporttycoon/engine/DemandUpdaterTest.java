package com.transporttycoon.engine;

import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.goods.GoodsType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DemandUpdaterTest {

    private static City createControlledCity() {
        City city = new City(0, 0, 3, 3, "Demand City");
        city.setDemandFor(GoodsType.PASSENGERS, 0);
        city.setMaxDemandFor(GoodsType.PASSENGERS, 100);
        city.setDemandIncreaseRatePerSecond(GoodsType.PASSENGERS, 2.0);

        city.setDemandFor(GoodsType.FOOD, 0);
        city.setMaxDemandFor(GoodsType.FOOD, 100);
        city.setDemandIncreaseRatePerSecond(GoodsType.FOOD, 0.0);

        city.setDemandFor(GoodsType.STEEL, 0);
        city.setMaxDemandFor(GoodsType.STEEL, 100);
        city.setDemandIncreaseRatePerSecond(GoodsType.STEEL, 0.0);
        return city;
    }

    @Test
    void constructorShouldRejectInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> new DemandUpdater(null));
        assertThrows(IllegalArgumentException.class, () -> new DemandUpdater(List::of, 0.0));
    }

    @Test
    void acceptShouldIgnoreNonPositiveDelta() {
        City city = createControlledCity();
        DemandUpdater updater = new DemandUpdater(() -> List.of(city), 2.0);

        updater.accept(0.0);
        updater.accept(-1.0);

        assertEquals(0, city.getDemandFor(GoodsType.PASSENGERS));
    }

    @Test
    void demandShouldUpdateOnlyAfterCompletePeriod() {
        City city = createControlledCity();
        DemandUpdater updater = new DemandUpdater(() -> List.of(city), 2.0);

        updater.accept(1.99);
        assertEquals(0, city.getDemandFor(GoodsType.PASSENGERS));

        updater.accept(0.01);
        assertEquals(4, city.getDemandFor(GoodsType.PASSENGERS));
    }

    @Test
    void demandShouldAccumulateAcrossMultiplePeriods() {
        City city = createControlledCity();
        DemandUpdater updater = new DemandUpdater(() -> List.of(city), 2.0);

        updater.accept(4.1);

        assertEquals(8, city.getDemandFor(GoodsType.PASSENGERS));
    }

    @Test
    void demandShouldApplyToAllCitiesFromSupplier() {
        City cityA = createControlledCity();
        City cityB = createControlledCity();
        DemandUpdater updater = new DemandUpdater(() -> List.of(cityA, cityB), 2.0);

        updater.accept(2.0);

        assertEquals(4, cityA.getDemandFor(GoodsType.PASSENGERS));
        assertEquals(4, cityB.getDemandFor(GoodsType.PASSENGERS));
    }
}
