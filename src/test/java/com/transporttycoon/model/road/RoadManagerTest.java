package com.transporttycoon.model.road;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.tile.ForestTile;
import com.transporttycoon.model.tile.PlainTile;
import com.transporttycoon.model.tile.WaterTile;

/**
 * Unit tests for the RoadManager class.
 *
 * <p>Tests verify that:
 * <ul>
 *   <li>Road placement validation works correctly</li>
 *   <li>Construction costs are calculated properly based on terrain</li>
 *   <li>Player funds are deducted when roads are built</li>
 *   <li>Roads cannot be built on water or invalid locations</li>
 *   <li>Roads are created and returned with correct information</li>
 *   <li>Error conditions throw appropriate exceptions</li>
 * </ul>
 *
 * @author Member 2
 * @since Milestone 2
 */
class RoadManagerTest {
    private GameMap gameMap;
    private RoadManager roadManager;
    private Player player;

    @BeforeEach
    void setUp() {
        // Create a 5x5 map
        gameMap = new GameMap(5, 5);
        roadManager = new RoadManager(gameMap);

        // Initialize with plain tiles
        for (int y = 0; y < 5; y++) {
            for (int x = 0; x < 5; x++) {
                gameMap.setTile(x, y, new PlainTile(x, y));
            }
        }

        // Create a player with sufficient starting funds
        player = new Player(10000.0);
    }

    @Test
    void constructorShouldThrowIfMapIsNull() {
        assertThrows(IllegalArgumentException.class, () -> new RoadManager(null));
    }

    @Test
    void canBuildRoadShouldReturnTrueOnBuildableTile() {
        assertTrue(roadManager.canBuildRoad(2, 2));
    }

    @Test
    void canBuildRoadShouldReturnFalseOutOfBounds() {
        assertFalse(roadManager.canBuildRoad(-1, 2));
        assertFalse(roadManager.canBuildRoad(5, 2));
        assertFalse(roadManager.canBuildRoad(2, 5));
    }

    @Test
    void canBuildRoadShouldReturnFalseOnWater() {
        gameMap.setTile(1, 1, new WaterTile(1, 1));
        assertFalse(roadManager.canBuildRoad(1, 1));
    }

    @Test
    void canBuildRoadShouldReturnFalseWhenRoadExists() {
        roadManager.buildRoad(2, 2, player);
        assertFalse(roadManager.canBuildRoad(2, 2));
    }

    @Test
    void calculateRoadCostShouldReturnBaseCostOnPlain() {
        double cost = roadManager.calculateRoadCost(2, 2);
        assertEquals(100.0, cost); // Plain tile has 1.0 modifier
    }

    @Test
    void calculateRoadCostShouldApplyForestModifier() {
        gameMap.setTile(1, 1, new ForestTile(1, 1));
        double cost = roadManager.calculateRoadCost(1, 1);
        assertEquals(150.0, cost); // Forest tile has 1.5 modifier
    }

    @Test
    void calculateRoadCostShouldThrowOnOutOfBounds() {
        assertThrows(IllegalArgumentException.class, () -> roadManager.calculateRoadCost(-1, 2));
    }

    @Test
    void calculateRoadCostShouldThrowWhenNoTileExists() {
        GameMap emptyMap = new GameMap(3, 3);
        RoadManager emptyManager = new RoadManager(emptyMap);
        assertThrows(IllegalArgumentException.class, () -> emptyManager.calculateRoadCost(0, 0));
    }

    @Test
    void buildRoadShouldCreateAndPlaceRoad() {
        Road road = roadManager.buildRoad(2, 2, player);

        assertNotNull(road);
        assertEquals(2, road.getX());
        assertEquals(2, road.getY());
        assertEquals(100.0, road.getConstructionCost());
    }

    @Test
    void buildRoadShouldDeductCostFromPlayer() {
        double initialMoney = player.getMoney();
        roadManager.buildRoad(2, 2, player);

        assertEquals(initialMoney - 100.0, player.getMoney());
    }

    @Test
    void buildRoadShouldApplyTerrainModifier() {
        gameMap.setTile(3, 3, new ForestTile(3, 3));
        double initialMoney = player.getMoney();

        Road road = roadManager.buildRoad(3, 3, player);

        assertEquals(150.0, road.getConstructionCost());
        assertEquals(initialMoney - 150.0, player.getMoney());
    }

    @Test
    void buildRoadShouldThrowIfPlayerNull() {
        assertThrows(IllegalArgumentException.class, () -> roadManager.buildRoad(2, 2, null));
    }

    @Test
    void buildRoadShouldThrowIfCannotBuild() {
        gameMap.setTile(0, 0, new WaterTile(0, 0));
        assertThrows(IllegalArgumentException.class, () -> roadManager.buildRoad(0, 0, player));
    }

    @Test
    void buildRoadShouldThrowIfPlayerLacksFoundsAndNotDeductMoney() {
        Player poorPlayer = new Player(50.0);
        double initialMoney = poorPlayer.getMoney();

        assertThrows(
                IllegalArgumentException.class,
                () -> roadManager.buildRoad(2, 2, poorPlayer));

        // Verify money was not deducted (transactional)
        assertEquals(initialMoney, poorPlayer.getMoney());
    }

    @Test
    void buildRoadShouldMarkTileAsHavingRoad() {
        roadManager.buildRoad(2, 2, player);
        assertTrue(roadManager.hasRoad(2, 2));
    }

    @Test
    void hasRoadShouldReturnFalseInitially() {
        assertFalse(roadManager.hasRoad(2, 2));
    }

    @Test
    void hasRoadShouldThrowOutOfBounds() {
        assertThrows(IndexOutOfBoundsException.class, () -> roadManager.hasRoad(-1, 2));
    }

    @Test
    void buildMultipleRoadsShouldWork() {
        Road road1 = roadManager.buildRoad(1, 1, player);
        Road road2 = roadManager.buildRoad(2, 2, player);
        Road road3 = roadManager.buildRoad(3, 3, player);

        assertEquals(1, road1.getX());
        assertEquals(2, road2.getX());
        assertEquals(3, road3.getX());
        assertTrue(roadManager.hasRoad(1, 1));
        assertTrue(roadManager.hasRoad(2, 2));
        assertTrue(roadManager.hasRoad(3, 3));
    }

    @Test
    void buildRoadOnSameTileTwiceShouldThrow() {
        roadManager.buildRoad(2, 2, player);
        assertThrows(IllegalArgumentException.class, () -> roadManager.buildRoad(2, 2, player));
    }

    @Test
    void buildRoadWithExactRemainingFundsShouldWork() {
        Player limitedPlayer = new Player(100.0);
        Road road = roadManager.buildRoad(2, 2, limitedPlayer);

        assertEquals(100.0, road.getConstructionCost());
        assertEquals(0.0, limitedPlayer.getMoney());
    }

    @Test
    void buildRoadOnForestWithLimitedFundsShouldThrow() {
        gameMap.setTile(0, 0, new ForestTile(0, 0));
        Player limitedPlayer = new Player(100.0); // Not enough for forest (150)

        assertThrows(
                IllegalArgumentException.class,
                () -> roadManager.buildRoad(0, 0, limitedPlayer));
        
        assertEquals(100.0, limitedPlayer.getMoney()); // Money not deducted
    }
}
