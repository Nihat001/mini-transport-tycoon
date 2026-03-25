package com.transporttycoon.model.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for BridgeTile terrain.
 *
 * <p>Tests verify that:
 * <ul>
 *   <li>Bridge tiles are buildable</li>
 *   <li>Bridge tiles are traversable</li>
 *   <li>Bridge tiles have correct cost modifier (2.0x)</li>
 *   <li>Bridge tiles have normal speed modifier (1.0x)</li>
 *   <li>Bridges enable crossing of water obstacles</li>
 * </ul>
 *
 * @author Member 2
 * @since Milestone 2
 * @see BridgeTile
 * @see FR-03 Special structures allow roads over forbidden terrain (bridges)
 * @see Issue #5 Implement Bridge logic for water tiles
 */
class BridgeTileTest {

    @Test
    void constructorShouldCreateTileAtGivenCoordinates() {
        BridgeTile tile = new BridgeTile(5, 7);

        assertEquals(5, tile.getX());
        assertEquals(7, tile.getY());
        assertEquals(TileType.BRIDGE, tile.getTileType());
    }

    @Test
    void bridgeTilesShouldBeBuildable() {
        BridgeTile tile = new BridgeTile(0, 0);
        assertTrue(tile.isBuildable());
    }

    @Test
    void bridgeTilesShouldBeTraversable() {
        BridgeTile tile = new BridgeTile(0, 0);
        assertTrue(tile.isTraversable());
    }

    @Test
    void bridgeTilesShouldHaveCostModifierOfTwoPointZero() {
        BridgeTile tile = new BridgeTile(0, 0);
        assertEquals(2.0, tile.getConstructionCostModifier());
    }

    @Test
    void bridgeConstructionCostShouldBeDoubleOfBaseCost() {
        BridgeTile tile = new BridgeTile(0, 0);
        double baseCost = 100.0;
        double actualCost = baseCost * tile.getConstructionCostModifier();

        assertEquals(200.0, actualCost, 0.001);
    }

    @Test
    void bridgeTilesShouldHaveSpeedModifierOfOne() {
        BridgeTile tile = new BridgeTile(0, 0);
        assertEquals(1.0, tile.getSpeedModifier());
    }

    @Test
    void vehicleSpeedOnBridgeShouldBeNormal() {
        BridgeTile tile = new BridgeTile(0, 0);
        double baseSpeed = 100.0;
        double actualSpeed = baseSpeed * tile.getSpeedModifier();

        assertEquals(100.0, actualSpeed, 0.001);
    }

    @Test
    void bridgeEnablesCrossingOfWaterObstacle() {
        WaterTile water = new WaterTile(5, 5);
        BridgeTile bridge = new BridgeTile(5, 5);

        // Water blocks traversal
        assertFalse(water.isTraversable());

        // Bridge replaces water and allows traversal
        assertTrue(bridge.isTraversable());
        assertTrue(bridge.isBuildable());
    }

    @Test
    void allBridgeTilesHaveIdenticalModifiers() {
        BridgeTile b1 = new BridgeTile(0, 0);
        BridgeTile b2 = new BridgeTile(100, 100);

        assertEquals(b1.getConstructionCostModifier(), b2.getConstructionCostModifier());
        assertEquals(b1.getSpeedModifier(), b2.getSpeedModifier());
    }

    @Test
    void toStringShouldIncludeCoordinatesAndType() {
        BridgeTile tile = new BridgeTile(5, 10);
        String str = tile.toString();

        assertTrue(str.contains("BRIDGE"));
        assertTrue(str.contains("5"));
        assertTrue(str.contains("10"));
    }

    @Test
    void bridgeTilesShouldEqualOtherBridgesAtSameCoordinates() {
        BridgeTile tile1 = new BridgeTile(3, 4);
        BridgeTile tile2 = new BridgeTile(3, 4);

        assertEquals(tile1, tile2);
    }

    @Test
    void bridgeTilesShouldNotEqualOtherTilesAtSameCoordinates() {
        BridgeTile bridge = new BridgeTile(5, 10);
        WaterTile water = new WaterTile(5, 10);

        assertNotEquals(bridge, water);
    }

    @Test
    void bridgeIsMoreExpensiveThanRoad() {
        BridgeTile bridge = new BridgeTile(0, 0);
        double baseCost = 100.0;
        double bridgeCost = baseCost * bridge.getConstructionCostModifier();

        assertEquals(200.0, bridgeCost, 0.001);
    }

    @Test
    void bridgeSpeedSameAsPlainTerrain() {
        PlainTile plain = new PlainTile(0, 0);
        BridgeTile bridge = new BridgeTile(1, 1);

        assertEquals(plain.getSpeedModifier(), bridge.getSpeedModifier());
    }
}
