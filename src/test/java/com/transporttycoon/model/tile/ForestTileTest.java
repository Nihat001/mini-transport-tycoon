package com.transporttycoon.model.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for ForestTile terrain modifiers.
 *
 * <p>Tests verify that:
 * <ul>
 *   <li>Forest tiles are buildable (but at higher cost)</li>
 *   <li>Forest tiles are traversable (but at reduced speed)</li>
 *   <li>Forest tiles have increased cost modifier (1.5x = 50% more expensive)</li>
 *   <li>Forest tiles have reduced speed modifier (0.7x = 30% slower)</li>
 * </ul>
 *
 * <p>Forest speed modifiers implement FR-01 (different terrain types with gameplay impacts).
 *
 * @author Member 2
 * @since Milestone 2
 * @see ForestTile
 * @see FR-01 Different terrain types with gameplay impacts
 */
class ForestTileTest {

    @Test
    void constructorShouldCreateTileAtGivenCoordinates() {
        ForestTile tile = new ForestTile(5, 7);

        assertEquals(5, tile.getX());
        assertEquals(7, tile.getY());
        assertEquals(TileType.FOREST, tile.getTileType());
    }

    @Test
    void forestTilesShouldBeBuildable() {
        ForestTile tile = new ForestTile(0, 0);
        assertTrue(tile.isBuildable());
    }

    @Test
    void forestTilesShouldBeTraversable() {
        ForestTile tile = new ForestTile(0, 0);
        assertTrue(tile.isTraversable());
    }

    // === Forest Cost Modifier Tests ===

    @Test
    void forestTilesShouldHaveCostModifierOfOnePointFive() {
        ForestTile tile = new ForestTile(0, 0);
        assertEquals(1.5, tile.getConstructionCostModifier());
    }

    @Test
    void constructionCostOnForestShouldBeFiftyPercentHigher() {
        ForestTile tile = new ForestTile(0, 0);
        double baseCost = 100.0;
        double actualCost = baseCost * tile.getConstructionCostModifier();

        assertEquals(150.0, actualCost, 0.001);
    }

    @Test
    void forestCostModifierShouldApplyToRoadConstruction() {
        ForestTile tile = new ForestTile(10, 15);
        double baseRoadCost = 100.0;
        double forestRoadCost = baseRoadCost * tile.getConstructionCostModifier();

        assertEquals(150.0, forestRoadCost, 0.001);
    }

    @Test
    void forestCostModifierShouldApplyToGarageConstruction() {
        ForestTile tile = new ForestTile(5, 5);
        double baseGarageCost = 200.0;
        double forestGarageCost = baseGarageCost * tile.getConstructionCostModifier();

        assertEquals(300.0, forestGarageCost, 0.001);
    }

    // === Forest Speed Modifier Tests ===

    @Test
    void forestTilesShouldHaveSpeedModifierOfZeroPointSeven() {
        ForestTile tile = new ForestTile(0, 0);
        assertEquals(0.7, tile.getSpeedModifier());
    }

    @Test
    void vehicleSpeedOnForestShouldBeThirtyPercentSlower() {
        ForestTile tile = new ForestTile(0, 0);
        double baseSpeed = 100.0;
        double actualSpeed = baseSpeed * tile.getSpeedModifier();

        // 100 * 0.7 = 70, which is 30% of 100 slower
        assertEquals(70.0, actualSpeed, 0.001);
    }

    @Test
    void slowerSpeedOnForestMakesTraversalLonger() {
        ForestTile tile = new ForestTile(3, 3);
        double baseSpeed = 50.0;
        double forestSpeed = baseSpeed * tile.getSpeedModifier();

        // Route through forest takes longer
        double distance = 1.0; // 1 tile
        double timeOnPlain = distance / baseSpeed;
        double timeOnForest = distance / forestSpeed;

        assertTrue(timeOnForest > timeOnPlain);
        assertEquals(timeOnForest / timeOnPlain, 1.0 / 0.7, 0.001);
    }

    @Test
    void fastVehicleOnForestStillSlowedDown() {
        ForestTile tile = new ForestTile(0, 0);
        double fastVehicleSpeed = 200.0;
        double speedOnForest = fastVehicleSpeed * tile.getSpeedModifier();

        assertEquals(140.0, speedOnForest, 0.001);
    }

    // === Multiple Modifiers Test ===

    @Test
    void forestTilesShouldApplyBothCostAndSpeedModifiers() {
        ForestTile tile = new ForestTile(5, 10);

        double baseCost = 100.0;
        double baseSpeed = 50.0;

        double actualCost = baseCost * tile.getConstructionCostModifier();
        double actualSpeed = baseSpeed * tile.getSpeedModifier();

        assertEquals(150.0, actualCost, 0.001);
        assertEquals(35.0, actualSpeed, 0.001);
    }

    @Test
    void allForestTilesAtDifferentCoordinatesShouldHaveSameModifiers() {
        ForestTile tile1 = new ForestTile(0, 0);
        ForestTile tile2 = new ForestTile(100, 100);
        ForestTile tile3 = new ForestTile(5, 7);

        assertEquals(tile1.getConstructionCostModifier(), tile2.getConstructionCostModifier());
        assertEquals(tile1.getConstructionCostModifier(), tile3.getConstructionCostModifier());
        assertEquals(tile1.getSpeedModifier(), tile2.getSpeedModifier());
        assertEquals(tile1.getSpeedModifier(), tile3.getSpeedModifier());
    }

    @Test
    void toStringShouldIncludeCoordinatesAndType() {
        ForestTile tile = new ForestTile(5, 10);
        String str = tile.toString();

        assertTrue(str.contains("FOREST"));
        assertTrue(str.contains("5"));
        assertTrue(str.contains("10"));
    }

    @Test
    void forestTilesShouldEqualOtherTilesAtSameCoordinates() {
        ForestTile tile1 = new ForestTile(3, 4);
        ForestTile tile2 = new ForestTile(3, 4);

        assertEquals(tile1, tile2);
    }

    @Test
    void forestTilesShouldNotEqualTilesAtDifferentCoordinates() {
        ForestTile tile1 = new ForestTile(3, 4);
        ForestTile tile2 = new ForestTile(3, 5);

        assertNotEquals(tile1, tile2);
    }

    // === Comparison with Plain Terrain ===

    @Test
    void forestTerrainShouldBeMostExpensiveThanPlain() {
        PlainTile plain = new PlainTile(0, 0);
        ForestTile forest = new ForestTile(1, 1);

        double baseCost = 100.0;
        double plainCost = baseCost * plain.getConstructionCostModifier();
        double forestCost = baseCost * forest.getConstructionCostModifier();

        assertTrue(forestCost > plainCost);
    }

    @Test
    void forestTerrainShouldSlowVehiclesMoreThanPlain() {
        PlainTile plain = new PlainTile(0, 0);
        ForestTile forest = new ForestTile(1, 1);

        double baseSpeed = 100.0;
        double plainSpeed = baseSpeed * plain.getSpeedModifier();
        double forestSpeed = baseSpeed * forest.getSpeedModifier();

        assertTrue(forestSpeed < plainSpeed);
    }
}
