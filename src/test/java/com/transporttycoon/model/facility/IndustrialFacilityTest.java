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
    }
}
