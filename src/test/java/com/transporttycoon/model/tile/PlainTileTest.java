package com.transporttycoon.model.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for PlainTile terrain.
 *
 * <p>Tests verify that:
 * <ul>
 *   <li>Plain tiles are buildable</li>
 *   <li>Plain tiles are traversable</li>
 *   <li>Plain tiles have normal cost modifier (1.0x)</li>
 *   <li>Plain tiles have normal speed modifier (1.0x)</li>
 * </ul>
 *
 * @author Member 2
 * @since Milestone 2
 * @see PlainTile
 * @see FR-01 Different terrain types
 */
class PlainTileTest {

    @Test
    void constructorShouldCreateTileAtGivenCoordinates() {
        PlainTile tile = new PlainTile(5, 7);

        assertEquals(5, tile.getX());
        assertEquals(7, tile.getY());
        assertEquals(TileType.PLAIN, tile.getTileType());
    }

    @Test
    void plainTilesShouldBeBuildable() {
        PlainTile tile = new PlainTile(0, 0);
        assertTrue(tile.isBuildable());
    }

    @Test
    void plainTilesShouldBeTraversable() {
        PlainTile tile = new PlainTile(0, 0);
        assertTrue(tile.isTraversable());
    }

    @Test
    void plainTilesShouldHaveCostModifierOfOne() {
        PlainTile tile = new PlainTile(3, 4);
        assertEquals(1.0, tile.getConstructionCostModifier());
    }

    @Test
    void plainTilesShouldHaveSpeedModifierOfOne() {
        PlainTile tile = new PlainTile(3, 4);
        assertEquals(1.0, tile.getSpeedModifier());
    }

    @Test
    void baseConstructionCostOnPlainTerrainShouldBeUnmodified() {
        PlainTile tile = new PlainTile(0, 0);
        double baseCost = 100.0;
        double actualCost = baseCost * tile.getConstructionCostModifier();

        assertEquals(100.0, actualCost);
    }

    @Test
    void vehicleSpeedOnPlainTerrainShouldBeUnmodified() {
        PlainTile tile = new PlainTile(0, 0);
        double baseSpeed = 50.0;
        double actualSpeed = baseSpeed * tile.getSpeedModifier();

        assertEquals(50.0, actualSpeed);
    }

    @Test
    void allPlainTilesAtDifferentCoordinatesShouldHaveSameModifiers() {
        PlainTile tile1 = new PlainTile(0, 0);
        PlainTile tile2 = new PlainTile(100, 100);
        PlainTile tile3 = new PlainTile(5, 7);

        assertEquals(tile1.getConstructionCostModifier(), tile2.getConstructionCostModifier());
        assertEquals(tile1.getConstructionCostModifier(), tile3.getConstructionCostModifier());
        assertEquals(tile1.getSpeedModifier(), tile2.getSpeedModifier());
        assertEquals(tile1.getSpeedModifier(), tile3.getSpeedModifier());
    }

    @Test
    void toStringShouldIncludeCoordinatesAndType() {
        PlainTile tile = new PlainTile(5, 10);
        String str = tile.toString();

        assertTrue(str.contains("PLAIN"));
        assertTrue(str.contains("5"));
        assertTrue(str.contains("10"));
    }

    @Test
    void plainTilesShouldEqualOtherTilesAtSameCoordinates() {
        PlainTile tile1 = new PlainTile(3, 4);
        PlainTile tile2 = new PlainTile(3, 4);

        assertEquals(tile1, tile2);
    }

    @Test
    void plainTilesShouldNotEqualTilesAtDifferentCoordinates() {
        PlainTile tile1 = new PlainTile(3, 4);
        PlainTile tile2 = new PlainTile(3, 5);

        assertNotEquals(tile1, tile2);
    }
}
