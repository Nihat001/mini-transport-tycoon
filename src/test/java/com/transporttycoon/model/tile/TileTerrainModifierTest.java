package com.transporttycoon.model.tile;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Tile base class and terrain modifier integration.
 *
 * <p>Tests verify that:
 * <ul>
 *   <li>All tile types properly implement the Tile interface</li>
 *   <li>Terrain modifiers are correctly applied across different terrain types</li>
 *   <li>Cost and speed calculations work as expected</li>
 *   <li>Tile equality and hashing are consistent</li>
 * </ul>
 *
 * <p>This test covers Issue #10 (terrain modifiers) requirements:
 * - Forest speed modifier (0.7x = 30% slower)
 * - Water blocking (non-buildable, non-traversable)
 * - Plain terrain baseline (1.0x modifiers)
 *
 * @author Member 2
 * @since Milestone 2
 * @see Tile
 * @see PlainTile
 * @see ForestTile
 * @see WaterTile
 * @see FR-01 Different terrain types with gameplay impacts
 * @see FR-03 Prevention of road building on forbidden terrain
 */
class TileTerrainModifierTest {

    // === Terrain Type Tests ===

    @Test
    void plainTileShouldHavePlainType() {
        PlainTile tile = new PlainTile(0, 0);
        assertEquals(TileType.PLAIN, tile.getTileType());
    }

    @Test
    void forestTileShouldHaveForestType() {
        ForestTile tile = new ForestTile(0, 0);
        assertEquals(TileType.FOREST, tile.getTileType());
    }

    @Test
    void waterTileShouldHaveWaterType() {
        WaterTile tile = new WaterTile(0, 0);
        assertEquals(TileType.WATER, tile.getTileType());
    }

    // === Cost Modifier Tests ===

    @Test
    void costModifierShouldMultiplyBaseCost() {
        double baseCost = 100.0;
        PlainTile plain = new PlainTile(0, 0);
        ForestTile forest = new ForestTile(1, 1);

        assertEquals(baseCost * plain.getConstructionCostModifier(), 100.0, 0.001);
        assertEquals(baseCost * forest.getConstructionCostModifier(), 150.0, 0.001);
    }

    @Test
    void costModifiersOrderedFromCheapestToMostExpensive() {
        PlainTile plain = new PlainTile(0, 0);
        ForestTile forest = new ForestTile(1, 1);
        WaterTile water = new WaterTile(2, 2);

        double baseCost = 100.0;
        double plainCost = baseCost * plain.getConstructionCostModifier();
        double forestCost = baseCost * forest.getConstructionCostModifier();
        double waterCost = baseCost * water.getConstructionCostModifier();

        // Plain < Forest, Water cannot be built
        assertTrue(plainCost < forestCost);
        assertEquals(0.0, waterCost);
    }

    @Test
    void waterTerrainMakesBuildingImpossible() {
        WaterTile water = new WaterTile(0, 0);
        assertEquals(0.0, water.getConstructionCostModifier());
        assertFalse(water.isBuildable());
    }

    // === Speed Modifier Tests ===

    @Test
    void speedModifierShouldMultiplyBaseSpeed() {
        double baseSpeed = 50.0;
        PlainTile plain = new PlainTile(0, 0);
        ForestTile forest = new ForestTile(1, 1);

        assertEquals(baseSpeed * plain.getSpeedModifier(), 50.0, 0.001);
        assertEquals(baseSpeed * forest.getSpeedModifier(), 35.0, 0.001);
    }

    @Test
    void speedModifiersOrderedFromFastestToSlowest() {
        PlainTile plain = new PlainTile(0, 0);
        ForestTile forest = new ForestTile(1, 1);
        WaterTile water = new WaterTile(2, 2);

        double baseSpeed = 100.0;
        double plainSpeed = baseSpeed * plain.getSpeedModifier();
        double forestSpeed = baseSpeed * forest.getSpeedModifier();
        double waterSpeed = baseSpeed * water.getSpeedModifier();

        // Plain (100) > Forest (70) > Water (0)
        assertTrue(plainSpeed > forestSpeed);
        assertTrue(forestSpeed > waterSpeed);
        assertEquals(0.0, waterSpeed);
    }

    @Test
    void waterTerrainMakesTraversalImpossible() {
        WaterTile water = new WaterTile(0, 0);
        assertEquals(0.0, water.getSpeedModifier());
        assertFalse(water.isTraversable());
    }

    // === Buildability Tests ===

    @Test
    void plainAndForestShouldBeBuildable() {
        PlainTile plain = new PlainTile(0, 0);
        ForestTile forest = new ForestTile(1, 1);

        assertTrue(plain.isBuildable());
        assertTrue(forest.isBuildable());
    }

    @Test
    void waterShouldNotBeBuildable() {
        WaterTile water = new WaterTile(0, 0);
        assertFalse(water.isBuildable());
    }

    @Test
    void onlyBuildableTerrainCanHaveRoads() {
        PlainTile plain = new PlainTile(0, 0);
        ForestTile forest = new ForestTile(1, 1);
        WaterTile water = new WaterTile(2, 2);

        // Only buildable tiles can have roads
        assertTrue(plain.isBuildable());
        assertTrue(forest.isBuildable());
        assertFalse(water.isBuildable());
    }

    // === Traversability Tests ===

    @Test
    void plainAndForestShouldBeTraversable() {
        PlainTile plain = new PlainTile(0, 0);
        ForestTile forest = new ForestTile(1, 1);

        assertTrue(plain.isTraversable());
        assertTrue(forest.isTraversable());
    }

    @Test
    void waterShouldNotBeTraversable() {
        WaterTile water = new WaterTile(0, 0);
        assertFalse(water.isTraversable());
    }

    @Test
    void onlyTraversableTerrainCanHaveVehicles() {
        PlainTile plain = new PlainTile(0, 0);
        ForestTile forest = new ForestTile(1, 1);
        WaterTile water = new WaterTile(2, 2);

        // Only traversable tiles can have vehicles
        assertTrue(plain.isTraversable());
        assertTrue(forest.isTraversable());
        assertFalse(water.isTraversable());
    }

    // === Modifier Application in Gameplay Scenarios ===

    @Test
    void buildingRoadThroughForestCost() {
        // Scenario: Build road from plain terrain into forest
        PlainTile plain = new PlainTile(0, 0);
        ForestTile forest = new ForestTile(1, 0);

        double baseRoadCost = 100.0;
        double plainRoadCost = baseRoadCost * plain.getConstructionCostModifier();
        double forestRoadCost = baseRoadCost * forest.getConstructionCostModifier();

        assertEquals(100.0, plainRoadCost, 0.001);
        assertEquals(150.0, forestRoadCost, 0.001);

        // Total cost to build road through both = 250
        assertEquals(250.0, plainRoadCost + forestRoadCost, 0.001);
    }

    @Test
    void vehicleMovementThroughDifferentTerrains() {
        // Scenario: Vehicle moves through plain, then forest, then blocked by water
        PlainTile plain = new PlainTile(0, 0);
        ForestTile forest = new ForestTile(1, 0);
        WaterTile water = new WaterTile(2, 0);

        double vehicleBaseSpeed = 100.0;
        double plainSpeed = vehicleBaseSpeed * plain.getSpeedModifier(); // 100
        double forestSpeed = vehicleBaseSpeed * forest.getSpeedModifier(); // 70
        double waterSpeed = vehicleBaseSpeed * water.getSpeedModifier(); // 0

        assertEquals(100.0, plainSpeed, 0.001);
        assertEquals(70.0, forestSpeed, 0.001);
        assertEquals(0.0, waterSpeed);

        assertTrue(plainSpeed > forestSpeed);
        assertTrue(forestSpeed > waterSpeed);
    }

    @Test
    void routePlanningAvoidsWaterButAcceptsForest() {
        // Scenario: Route planner chooses between two paths
        PlainTile path1Tile = new PlainTile(0, 0);
        ForestTile path2Tile = new ForestTile(1, 0);
        WaterTile blockedTile = new WaterTile(2, 0);

        // Path 1 (plain): traversable, buildable
        assertTrue(path1Tile.isTraversable());
        assertTrue(path1Tile.isBuildable());

        // Path 2 (forest): traversable, buildable (but slower and more expensive)
        assertTrue(path2Tile.isTraversable());
        assertTrue(path2Tile.isBuildable());

        // Blocked path (water): not traversable, not buildable
        assertFalse(blockedTile.isTraversable());
        assertFalse(blockedTile.isBuildable());
    }

    // === Equality and Hashing with Modifiers ===

    @Test
    void tilesAtSameCoordinateShouldBeEqual() {
        Tile plain1 = new PlainTile(5, 10);
        Tile plain2 = new PlainTile(5, 10);

        assertEquals(plain1, plain2);
        assertEquals(plain1.hashCode(), plain2.hashCode());
    }

    @Test
    void tilesAtDifferentCoordinatesShouldNotBeEqual() {
        Tile plain1 = new PlainTile(5, 10);
        Tile plain2 = new PlainTile(5, 11);

        assertNotEquals(plain1, plain2);
    }

    @Test
    void differentTerrainTypesAtSameCoordinateShouldNotBeEqual() {
        Tile plain = new PlainTile(5, 10);
        Tile forest = new ForestTile(5, 10);
        Tile water = new WaterTile(5, 10);

        assertNotEquals(plain, forest);
        assertNotEquals(forest, water);
        assertNotEquals(plain, water);
    }

    // === Modifier Consistency Tests ===

    @Test
    void allPlainTilesHaveIdenticalModifiers() {
        PlainTile p1 = new PlainTile(0, 0);
        PlainTile p2 = new PlainTile(100, 100);

        assertEquals(p1.getConstructionCostModifier(), p2.getConstructionCostModifier());
        assertEquals(p1.getSpeedModifier(), p2.getSpeedModifier());
    }

    @Test
    void allForestTilesHaveIdenticalModifiers() {
        ForestTile f1 = new ForestTile(0, 0);
        ForestTile f2 = new ForestTile(100, 100);

        assertEquals(f1.getConstructionCostModifier(), f2.getConstructionCostModifier());
        assertEquals(f1.getSpeedModifier(), f2.getSpeedModifier());
    }

    @Test
    void allWaterTilesHaveIdenticalModifiers() {
        WaterTile w1 = new WaterTile(0, 0);
        WaterTile w2 = new WaterTile(100, 100);

        assertEquals(w1.getConstructionCostModifier(), w2.getConstructionCostModifier());
        assertEquals(w1.getSpeedModifier(), w2.getSpeedModifier());
    }

    // === Issue #10 Requirements Summary ===

    @Test
    void issue10RequirementForestSpeedModifier() {
        // Issue #10: Forests may affect vehicle speed
        ForestTile forest = new ForestTile(0, 0);

        assertEqual(0.7, forest.getSpeedModifier(), "Forest speed modifier should be 0.7 (30% slower)");
        assertTrue(forest.isTraversable(), "Forests should be traversable");
    }

    @Test
    void issue10RequirementWaterBlocking() {
        // Issue #10: Water tiles are not buildable and not traversable
        WaterTile water = new WaterTile(0, 0);

        assertFalse(water.isBuildable(), "Water should block construction");
        assertFalse(water.isTraversable(), "Water should block traversal");
    }

    // Helper method for better test messages
    private void assertEqual(double expected, double actual, String message) {
        assertEquals(expected, actual, 0.001, message);
    }
}
