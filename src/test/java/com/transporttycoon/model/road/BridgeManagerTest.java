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
import com.transporttycoon.model.tile.BridgeTile;
import com.transporttycoon.model.tile.PlainTile;
import com.transporttycoon.model.tile.WaterTile;

/**
 * Unit tests for BridgeManager bridge placement logic.
 *
 * <p>Tests verify that:
 * <ul>
 *   <li>Bridges can only be built on water tiles</li>
 *   <li>Bridges cost 200 coins (fixed cost)</li>
 *   <li>Player must have sufficient funds</li>
 *   <li>Bridge placement replaces water tiles with bridge tiles</li>
 *   <li>Bridges enable vehicle crossing of water obstacles</li>
 *   <li>Multiple bridges can be placed across water</li>
 * </ul>
 *
 * @author Member 2
 * @since Milestone 2
 * @see BridgeManager
 * @see BridgeTile
 * @see FR-03 Special structures allow crossing of forbidden terrain
 * @see Issue #5 Implement Bridge logic for water tiles
 */
class BridgeManagerTest {

    private GameMap gameMap;
    private BridgeManager bridgeManager;
    private Player player;

    @BeforeEach
    void setUp() {
        gameMap = new GameMap(5, 5);
        bridgeManager = new BridgeManager(gameMap);
        player = new Player(10000.0); // Player with sufficient funds
        fillMapWithTiles();
    }

    private void fillMapWithTiles() {
        for (int y = 0; y < 5; y++) {
            for (int x = 0; x < 5; x++) {
                if ((x + y) % 2 == 0) {
                    gameMap.setTile(x, y, new PlainTile(x, y));
                } else {
                    // Water tiles must be marked as rivers to allow bridge building
                    WaterTile waterTile = new WaterTile(x, y);
                    waterTile.setIsRiver(true);
                    gameMap.setTile(x, y, waterTile);
                }
            }
        }
    }

    // === Constructor Tests ===

    @Test
    void constructorShouldRejectNullMap() {
        assertThrows(IllegalArgumentException.class, () -> new BridgeManager(null));
    }

    @Test
    void constructorShouldAcceptValidMap() {
        GameMap map = new GameMap(10, 10);
        BridgeManager manager = new BridgeManager(map);
        assertNotNull(manager);
    }

    // === Cost Calculation Tests ===

    @Test
    void bridgeCostShouldBeFixedAtTwoHundred() {
        double cost = bridgeManager.calculateBridgeCost(1, 0);
        assertEquals(200.0, cost, 0.001);
    }

    @Test
    void bridgeCostShouldBeSameForAllWaterTiles() {
        double cost1 = bridgeManager.calculateBridgeCost(1, 0);
        double cost2 = bridgeManager.calculateBridgeCost(3, 0);
        double cost3 = bridgeManager.calculateBridgeCost(1, 2);

        assertEquals(cost1, cost2);
        assertEquals(cost2, cost3);
        assertEquals(200.0, cost1, 0.001);
    }

    @Test
    void bridgeCostShouldRejectOutOfBoundsCoordinates() {
        assertThrows(IllegalArgumentException.class, () -> bridgeManager.calculateBridgeCost(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> bridgeManager.calculateBridgeCost(10, 0));
    }

    @Test
    void bridgeCostShouldRejectCoordinatesWithoutTile() {
        GameMap emptyMap = new GameMap(5, 5);
        BridgeManager manager = new BridgeManager(emptyMap);
        assertThrows(IllegalArgumentException.class, () -> manager.calculateBridgeCost(0, 0));
    }

    // === Canability Tests ===

    @Test
    void canBuildBridgeOnWaterTile() {
        // Position (1,0) is water (from fillMapWithTiles)
        assertTrue(bridgeManager.canBuildBridge(1, 0));
    }

    @Test
    void cannotBuildBridgeOnPlainTile() {
        // Position (0,0) is plain (from fillMapWithTiles)
        assertFalse(bridgeManager.canBuildBridge(0, 0));
    }

    @Test
    void cannotBuildBridgeOnLakeWaterTile() {
        // Place a lake water tile (isRiver = false) and verify bridge cannot be built
        WaterTile lakeTile = new WaterTile(0, 0);
        lakeTile.setIsRiver(false);
        gameMap.setTile(0, 0, lakeTile);
        assertFalse(bridgeManager.canBuildBridge(0, 0));
    }

    @Test
    void cannotBuildBridgeOutOfBounds() {
        assertFalse(bridgeManager.canBuildBridge(-1, 0));
        assertFalse(bridgeManager.canBuildBridge(10, 0));
    }

    @Test
    void cannotBuildBridgeOnNonexistentTile() {
        GameMap emptyMap = new GameMap(5, 5);
        BridgeManager manager = new BridgeManager(emptyMap);
        assertFalse(manager.canBuildBridge(0, 0));
    }

    @Test
    void cannotBuildBridgeWhereBridgeExists() {
        // Build first bridge
        bridgeManager.buildBridge(1, 0, player);
        
        // Try to build another on same spot
        assertFalse(bridgeManager.canBuildBridge(1, 0));
    }

    // === Valid Bridge Placement Tests (M3-20) ===

    @Test
    void canBuildBridgeOnRiverAdjacentToLand() {
        // Setup: Create a river crossing with water and adjacent land
        gameMap.setTile(0, 0, new PlainTile(0, 0));  // Land
        WaterTile riverTile = new WaterTile(1, 0);
        riverTile.setIsRiver(true);  // Mark as river, not lake
        gameMap.setTile(1, 0, riverTile);
        
        // Bridge can be built on river tile adjacent to land
        assertTrue(bridgeManager.canBuildBridge(1, 0));
    }

    @Test
    void cannotBuildBridgeOnLakeTile() {
        // Setup: Create a lake tile (connected water body)
        PlainTile landTile = new PlainTile(0, 0);
        gameMap.setTile(0, 0, landTile);  // Land next to water
        
        WaterTile lakeTile = new WaterTile(1, 0);
        lakeTile.setIsRiver(false);  // Mark as lake, not river
        gameMap.setTile(1, 0, lakeTile);
        
        // Bridge CANNOT be built on lake tile
        assertFalse(bridgeManager.canBuildBridge(1, 0));
    }

    @Test
    void cannotBuildBridgeInOpenWaterWithNoAdjacentLand() {
        // Setup: Create open water (all surrounding tiles are water)
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                WaterTile tile = new WaterTile(x, y);
                tile.setIsRiver(true);  // Mark as river
                gameMap.setTile(x, y, tile);
            }
        }
        
        // Bridge cannot be built in middle of open water (no adjacent land)
        assertFalse(bridgeManager.canBuildBridge(1, 1));
    }

    @Test
    void bridgeCanConnectMultipleLandTilesOnRiver() {
        // Setup: River tile surrounded by land on multiple sides
        gameMap.setTile(0, 1, new PlainTile(0, 1));  // Left land
        gameMap.setTile(2, 1, new PlainTile(2, 1));  // Right land
        
        WaterTile riverTile = new WaterTile(1, 1);
        riverTile.setIsRiver(true);  // Mark as river
        gameMap.setTile(1, 1, riverTile);
        
        // Bridge can be built since river connects to land
        assertTrue(bridgeManager.canBuildBridge(1, 1));
    }

    @Test
    void riverBridgePlacementRequiresAtLeastOneLandTile() {
        // Setup: River tile with only one adjacent land tile
        gameMap.setTile(0, 0, new PlainTile(0, 0));  // Single land tile
        
        WaterTile riverTile = new WaterTile(1, 0);
        riverTile.setIsRiver(true);  // Mark as river
        gameMap.setTile(1, 0, riverTile);
        
        gameMap.setTile(1, 1, new WaterTile(1, 1));  // Water tile
        gameMap.setTile(0, 1, new WaterTile(0, 1));  // Water tile
        
        // Bridge can be built with at least one adjacent land (diagonal counts)
        assertTrue(bridgeManager.canBuildBridge(1, 0));
    }

    // === Bridge Existence Tests ===

    @Test
    void hasBridgeShouldReturnFalseOnWaterTile() {
        assertFalse(bridgeManager.hasBridge(1, 0));
    }

    @Test
    void hasBridgeShouldReturnTrueAfterBuilding() {
        bridgeManager.buildBridge(1, 0, player);
        assertTrue(bridgeManager.hasBridge(1, 0));
    }

    @Test
    void hasBridgeShouldReturnFalseOnPlainTile() {
        assertFalse(bridgeManager.hasBridge(0, 0));
    }

    // === Bridge Building Tests ===

    @Test
    void buildBridgeShouldPlaceOnWaterTile() {
        BridgeTile bridge = bridgeManager.buildBridge(1, 0, player);

        assertNotNull(bridge);
        assertEquals(1, bridge.getX());
        assertEquals(0, bridge.getY());
    }

    @Test
    void buildBridgeShouldReplaceTileOnMap() {
        // Verify water tile before
        assertTrue(gameMap.getTile(1, 0) instanceof WaterTile);

        bridgeManager.buildBridge(1, 0, player);

        // Verify bridge tile after
        assertTrue(gameMap.getTile(1, 0) instanceof BridgeTile);
    }

    @Test
    void buildBridgeShouldAlsoCreateRoadOverlay() {
        bridgeManager.buildBridge(1, 0, player);

        assertTrue(gameMap.hasRoad(1, 0));
        assertFalse(gameMap.canBuildRoad(1, 0));
    }

    @Test
    void buildBridgeShouldDeductCostFromPlayer() {
        double initialMoney = player.getMoney();
        bridgeManager.buildBridge(1, 0, player);

        assertEquals(initialMoney - 200.0, player.getMoney(), 0.001);
    }

    @Test
    void buildBridgeShouldRejectInsufficientFunds() {
        Player poorPlayer = new Player(100.0); // Less than 200

        assertThrows(IllegalArgumentException.class, () -> 
            bridgeManager.buildBridge(1, 0, poorPlayer));
        
        // Verify tile was NOT changed
        assertTrue(gameMap.getTile(1, 0) instanceof WaterTile);
        assertEquals(100.0, poorPlayer.getMoney());
    }

    @Test
    void buildBridgeShouldRejectNullPlayer() {
        assertThrows(IllegalArgumentException.class, () ->
            bridgeManager.buildBridge(1, 0, null));
    }

    @Test
    void buildBridgeShouldRejectIfNotWaterTile() {
        assertThrows(IllegalArgumentException.class, () ->
            bridgeManager.buildBridge(0, 0, player)); // Plain tile
    }

    @Test
    void buildBridgeShouldRejectIfBridgeExists() {
        bridgeManager.buildBridge(1, 0, player);

        assertThrows(IllegalArgumentException.class, () ->
            bridgeManager.buildBridge(1, 0, player));
    }

    // === Multiple Bridge Tests ===

    @Test
    void multipleBridgesCanBeBuilt() {
        bridgeManager.buildBridge(1, 0, player);
        bridgeManager.buildBridge(3, 0, player);
        bridgeManager.buildBridge(1, 2, player);

        assertTrue(bridgeManager.hasBridge(1, 0));
        assertTrue(bridgeManager.hasBridge(3, 0));
        assertTrue(bridgeManager.hasBridge(1, 2));
    }

    @Test
    void multipleBridgesCostsCombine() {
        double initialMoney = player.getMoney();

        bridgeManager.buildBridge(1, 0, player);
        bridgeManager.buildBridge(3, 0, player);
        bridgeManager.buildBridge(1, 2, player);

        // 3 bridges × 200 = 600
        assertEquals(initialMoney - 600.0, player.getMoney(), 0.001);
    }

    // === Bridge and Road Integration Tests ===

    @Test
    void roadCanBeBuiltOnBridge() {
        bridgeManager.buildBridge(1, 0, player);
        
        // Verify bridge tile is buildable
        BridgeTile bridge = (BridgeTile) gameMap.getTile(1, 0);
        assertTrue(bridge.isBuildable());
    }

    @Test
    void vehiclesCanTraverseOverBridge() {
        bridgeManager.buildBridge(1, 0, player);

        BridgeTile bridge = (BridgeTile) gameMap.getTile(1, 0);
        assertTrue(bridge.isTraversable());
    }

    // === Bridge Cost Verification ===

    @Test
    void bridgeBaseCostTimesModifierEquals200() {
        double cost = BridgeManager.BASE_COST * BridgeManager.CONSTRUCTION_MODIFIER;
        assertEquals(200.0, cost, 0.001);
    }

    @Test
    void bridgeCostConstantsAreCorrect() {
        assertEquals(100.0, BridgeManager.BASE_COST);
        assertEquals(2.0, BridgeManager.CONSTRUCTION_MODIFIER);
        assertEquals(200.0, BridgeManager.BRIDGE_COST);
    }

    // === Bridge Creation Impact Tests ===

    @Test
    void bridgeCreatesWateringPathAcrossMap() {
        // Place bridges to create crossing path
        bridgeManager.buildBridge(1, 0, player);
        bridgeManager.buildBridge(3, 0, player);

        // Player can now build roads across water
        assertTrue(gameMap.getTile(1, 0) instanceof BridgeTile);
        assertTrue(gameMap.getTile(3, 0) instanceof BridgeTile);
    }
}
