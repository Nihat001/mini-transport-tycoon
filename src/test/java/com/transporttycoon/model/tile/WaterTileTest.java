package com.transporttycoon.model.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for WaterTile terrain blocking.
 *
 * <p>Tests verify that:
 * <ul>
 *   <li>Water tiles are not buildable (roads and structures cannot be placed)</li>
 *   <li>Water tiles are not traversable (vehicles cannot cross)</li>
 *   <li>Water tiles have zero cost modifier (0.0 = construction not allowed)</li>
 *   <li>Water tiles have zero speed modifier (0.0 = traversal not allowed)</li>
 * </ul>
 *
 * <p>Water blocking implements FR-01 (different terrain types) and FR-03 (prevention
 * of road building on forbidden terrain).
 *
 * @author Member 2
 * @since Milestone 2
 * @see WaterTile
 * @see FR-01 Different terrain types
 * @see FR-03 Prevention of building on forbidden terrain
 */
class WaterTileTest {

    @Test
    void constructorShouldCreateTileAtGivenCoordinates() {
        WaterTile tile = new WaterTile(5, 7);

        assertEquals(5, tile.getX());
        assertEquals(7, tile.getY());
        assertEquals(TileType.WATER, tile.getTileType());
    }

    // === Water Blocking (Not Buildable) Tests ===

    @Test
    void waterTilesShouldNotBeBuildable() {
        WaterTile tile = new WaterTile(0, 0);
        assertFalse(tile.isBuildable());
    }

    @Test
    void cannotBuildRoadsOnWaterTiles() {
        WaterTile tile = new WaterTile(5, 5);
        assertFalse(tile.isBuildable());
    }

    @Test
    void cannotBuildGarageOnWaterTiles() {
        WaterTile tile = new WaterTile(10, 15);
        assertFalse(tile.isBuildable());
    }

    @Test
    void waterTileConstructionCostModifierShouldBeZero() {
        WaterTile tile = new WaterTile(0, 0);
        assertEquals(0.0, tile.getConstructionCostModifier());
    }

    @Test
    void cannotAffordConstructionOnWaterBecauseBlocked() {
        WaterTile tile = new WaterTile(3, 3);
        double baseCost = 100.0;
        double waterCost = baseCost * tile.getConstructionCostModifier();

        assertEquals(0.0, waterCost);
        assertFalse(tile.isBuildable());
    }

    // === Water Blocking (Not Traversable) Tests ===

    @Test
    void waterTilesShouldNotBeTraversable() {
        WaterTile tile = new WaterTile(0, 0);
        assertFalse(tile.isTraversable());
    }

    @Test
    void vehiclesCannotCrossWaterTiles() {
        WaterTile tile = new WaterTile(5, 5);
        assertFalse(tile.isTraversable());
    }

    @Test
    void waterTileSpeedModifierShouldBeZero() {
        WaterTile tile = new WaterTile(0, 0);
        assertEquals(0.0, tile.getSpeedModifier());
    }

    @Test
    void vehiclesCannotMoveOnWaterBecauseZeroSpeed() {
        WaterTile tile = new WaterTile(3, 3);
        double baseSpeed = 50.0;
        double waterSpeed = baseSpeed * tile.getSpeedModifier();

        assertEquals(0.0, waterSpeed);
        assertFalse(tile.isTraversable());
    }

    // === Both Blocking Properties Together ===

    @Test
    void waterTilesShouldBlockBothBuildingAndTraversal() {
        WaterTile tile = new WaterTile(7, 11);

        assertFalse(tile.isBuildable());
        assertFalse(tile.isTraversable());
    }

    @Test
    void waterCreatesImpassableBarriersOnMap() {
        WaterTile water1 = new WaterTile(5, 5);
        WaterTile water2 = new WaterTile(6, 5);
        WaterTile water3 = new WaterTile(7, 5);

        // All water tiles block construction and traversal
        assertFalse(water1.isBuildable());
        assertFalse(water1.isTraversable());
        assertFalse(water2.isBuildable());
        assertFalse(water2.isTraversable());
        assertFalse(water3.isBuildable());
        assertFalse(water3.isTraversable());
    }

    // === All Water Tiles Have Same Properties ===

    @Test
    void allWaterTilesAtDifferentCoordinatesShouldHaveSameModifiers() {
        WaterTile tile1 = new WaterTile(0, 0);
        WaterTile tile2 = new WaterTile(100, 100);
        WaterTile tile3 = new WaterTile(5, 7);

        assertEquals(tile1.getConstructionCostModifier(), tile2.getConstructionCostModifier());
        assertEquals(tile1.getConstructionCostModifier(), tile3.getConstructionCostModifier());
        assertEquals(tile1.getSpeedModifier(), tile2.getSpeedModifier());
        assertEquals(tile1.getSpeedModifier(), tile3.getSpeedModifier());
    }

    @Test
    void toStringShouldIncludeCoordinatesAndType() {
        WaterTile tile = new WaterTile(5, 10);
        String str = tile.toString();

        assertTrue(str.contains("WATER"));
        assertTrue(str.contains("5"));
        assertTrue(str.contains("10"));
    }

    // === Comparison with Buildable Terrain ===

    @Test
    void waterTilesShouldBlockConstructionUnlikePlain() {
        PlainTile plain = new PlainTile(0, 0);
        WaterTile water = new WaterTile(1, 1);

        assertTrue(plain.isBuildable());
        assertFalse(water.isBuildable());
    }

    @Test
    void waterTilesShouldBlockConstructionUnlikeForest() {
        ForestTile forest = new ForestTile(0, 0);
        WaterTile water = new WaterTile(1, 1);

        assertTrue(forest.isBuildable());
        assertFalse(water.isBuildable());
    }

    @Test
    void waterTilesShouldBlockTraversalUnlikePlain() {
        PlainTile plain = new PlainTile(0, 0);
        WaterTile water = new WaterTile(1, 1);

        assertTrue(plain.isTraversable());
        assertFalse(water.isTraversable());
    }

    @Test
    void waterTilesShouldBlockTraversalUnlikeForest() {
        ForestTile forest = new ForestTile(0, 0);
        WaterTile water = new WaterTile(1, 1);

        assertTrue(forest.isTraversable());
        assertFalse(water.isTraversable());
    }

    // === Equality Tests ===

    @Test
    void waterTilesShouldEqualOtherTilesAtSameCoordinates() {
        WaterTile tile1 = new WaterTile(3, 4);
        WaterTile tile2 = new WaterTile(3, 4);

        assertEquals(tile1, tile2);
    }

    @Test
    void waterTilesShouldNotEqualTilesAtDifferentCoordinates() {
        WaterTile tile1 = new WaterTile(3, 4);
        WaterTile tile2 = new WaterTile(3, 5);

        assertNotEquals(tile1, tile2);
    }

    @Test
    void waterTilesShouldBlockFutureConstructionOfBridges() {
        WaterTile tile = new WaterTile(5, 5);
        
        // Water tiles are not buildable (as per current rules)
        // Bridges would require special handling (Issue #5)
        assertFalse(tile.isBuildable());
        assertFalse(tile.isTraversable());
    }
}
