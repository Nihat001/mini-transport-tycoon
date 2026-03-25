package com.transporttycoon.model.road;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the Road class.
 *
 * <p>Tests verify that:
 * <ul>
 *   <li>Road objects store position and cost correctly</li>
 *   <li>Road objects properly validate input parameters</li>
 *   <li>Road equality and hashing work based on position</li>
 *   <li>Invalid parameters throw appropriate exceptions</li>
 * </ul>
 *
 * @author Member 2
 * @since Milestone 2
 */
class RoadTest {

    @Test
    void constructorShouldStorePositionAndCost() {
        Road road = new Road(3, 4, 150.0);

        assertEquals(3, road.getX());
        assertEquals(4, road.getY());
        assertEquals(150.0, road.getConstructionCost());
    }

    @Test
    void constructorShouldAcceptZeroCost() {
        Road road = new Road(0, 0, 0.0);

        assertEquals(0, road.getX());
        assertEquals(0, road.getY());
        assertEquals(0.0, road.getConstructionCost());
    }

    @Test
    void constructorShouldRejectNegativeX() {
        assertThrows(IllegalArgumentException.class, () -> new Road(-1, 5, 100.0));
    }

    @Test
    void constructorShouldRejectNegativeY() {
        assertThrows(IllegalArgumentException.class, () -> new Road(5, -1, 100.0));
    }

    @Test
    void constructorShouldRejectNegativeCost() {
        assertThrows(IllegalArgumentException.class, () -> new Road(5, 5, -10.0));
    }

    @Test
    void roadsShouldBeEqualIfAtSamePosition() {
        Road road1 = new Road(2, 3, 100.0);
        Road road2 = new Road(2, 3, 150.0);

        assertEquals(road1, road2); // Same position means equal
    }

    @Test
    void roadsShouldNotBeEqualIfAtDifferentPositions() {
        Road road1 = new Road(2, 3, 100.0);
        Road road2 = new Road(2, 4, 100.0);

        assertNotEquals(road1, road2);
    }

    @Test
    void roadsShouldHaveSameHashCodeIfAtSamePosition() {
        Road road1 = new Road(5, 7, 100.0);
        Road road2 = new Road(5, 7, 200.0);

        assertEquals(road1.hashCode(), road2.hashCode());
    }

    @Test
    void toStringShouldIncludePositionAndCost() {
        Road road = new Road(3, 4, 125.5);
        String str = road.toString();

        assertTrue(str.contains("3"));
        assertTrue(str.contains("4"));
        assertTrue(str.contains("125.5"));
    }

    @Test
    void roadShouldNotBeEqualToNull() {
        Road road = new Road(0, 0, 0.0);
        assertNotEquals(road, null);
    }

    @Test
    void roadShouldNotBeEqualToOtherTypes() {
        Road road = new Road(2, 3, 100.0);
        Object other = "2,3";

        assertNotEquals(road, other);
    }

    @Test
    void baseCostConstantShouldBeSet() {
        assertEquals(100.0, Road.BASE_COST);
    }
}
