package com.transporttycoon.model.facility;

import com.transporttycoon.model.goods.GoodsType;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IndustrialFacilityTest {

    @Test
    void shouldStoreProducedAndConsumedGoods() {
        IndustrialFacility facility = new IndustrialFacility(
                5, 6, 3, 2, "Steel Mill",
                Set.of(GoodsType.STEEL),
                Set.of(GoodsType.COAL));

        assertTrue(facility.getProducedGoods().contains(GoodsType.STEEL));
        assertTrue(facility.getConsumedGoods().contains(GoodsType.COAL));
        assertEquals(8, facility.getEndX());
        assertEquals(8, facility.getEndY());
    }

    @Test
    void shouldDetectContainedTiles() {
        IndustrialFacility facility = new IndustrialFacility(
                10, 10, 2, 3, "Food Plant",
                Set.of(GoodsType.FOOD),
                Set.of());

        assertTrue(facility.contains(10, 10));
        assertTrue(facility.contains(11, 12));
    }

    @Test
    void shouldRejectInvalidConstructionArguments() {
        assertThrows(IllegalArgumentException.class, () -> new IndustrialFacility(
                0, 0, 0, 2, "A", Set.of(), Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new IndustrialFacility(
                0, 0, 2, 0, "A", Set.of(), Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new IndustrialFacility(
                0, 0, 2, 2, " ", Set.of(), Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new IndustrialFacility(
                0, 0, 2, 2, "A", null, Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new IndustrialFacility(
                0, 0, 2, 2, "A", Set.of(GoodsType.PASSENGERS), Set.of()));
    }

    @Test
    void applyProductionShouldGenerateGoodsByRate() {
        IndustrialFacility facility = new IndustrialFacility(
                2, 2, 3, 3, "Coal Mine",
                Set.of(GoodsType.COAL),
                Set.of());

        facility.applyProduction(3.0);

        assertEquals(6, facility.getStoredAmount(GoodsType.COAL));
    }

    @Test
    void applyProductionShouldAccumulateFractionalOutputAcrossTicks() {
        IndustrialFacility facility = new IndustrialFacility(
                0, 0, 2, 2, "Food Plant",
                Set.of(GoodsType.FOOD),
                Set.of());

        facility.setProductionRatePerSecond(GoodsType.FOOD, 0.6);
        facility.applyProduction(1.0);
        facility.applyProduction(1.0);
        facility.applyProduction(1.0);
        facility.applyProduction(1.0);

        assertEquals(2, facility.getStoredAmount(GoodsType.FOOD));
    }

    @Test
    void takeProducedGoodsShouldRemoveOnlyAvailableAmount() {
        IndustrialFacility facility = new IndustrialFacility(
                1, 1, 2, 2, "Steel Mill",
                Set.of(GoodsType.STEEL),
                Set.of(GoodsType.COAL));

        facility.applyProduction(10.0);
        int removed = facility.takeProducedGoods(GoodsType.STEEL, 8);

        assertEquals(8, removed);
        assertEquals(4, facility.getStoredAmount(GoodsType.STEEL));
    }

    @Test
    void shouldRejectProductionOperationsForNonProducedGoods() {
        IndustrialFacility facility = new IndustrialFacility(
                1, 1, 2, 2, "Steel Mill",
                Set.of(GoodsType.STEEL),
                Set.of(GoodsType.COAL));

        assertThrows(IllegalArgumentException.class,
                () -> facility.getProductionRatePerSecond(GoodsType.FOOD));
        assertThrows(IllegalArgumentException.class,
                () -> facility.setProductionRatePerSecond(GoodsType.FOOD, 1.0));
        assertThrows(IllegalArgumentException.class,
                () -> facility.takeProducedGoods(GoodsType.FOOD, 1));
    }
}
