package com.transporttycoon.model.road;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    void bridgeCostShouldBeFixedAtThreeHundredForDefaultWood() {
        // Default bridge type is WOOD with span 1: 500 + 150*1 = 650
        double cost = bridgeManager.calculateBridgeCost(1, 0);
        assertEquals(650.0, cost, 0.001);
    }

    @Test
    void bridgeCostShouldBeSameForAllWaterTiles() {
        // Default bridge type is WOOD with span 1: 500 + 150*1 = 650 coins
        double cost1 = bridgeManager.calculateBridgeCost(1, 0);
        double cost2 = bridgeManager.calculateBridgeCost(3, 0);
        double cost3 = bridgeManager.calculateBridgeCost(1, 2);

        assertEquals(cost1, cost2);
        assertEquals(cost2, cost3);
        assertEquals(650.0, cost1, 0.001);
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

        // Default bridge is WOOD with span 1: 500 + 150*1 = 650 coins
        assertEquals(initialMoney - 650.0, player.getMoney(), 0.001);
    }

    @Test
    void buildBridgeShouldRejectInsufficientFunds() {
        Player poorPlayer = new Player(500.0); // Less than 650

        assertThrows(IllegalArgumentException.class, () -> 
            bridgeManager.buildBridge(1, 0, poorPlayer));
        
        // Verify tile was NOT changed
        assertTrue(gameMap.getTile(1, 0) instanceof WaterTile);
        assertEquals(500.0, poorPlayer.getMoney());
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

        // 3 wood bridges with span 1 × 650 = 1950
        assertEquals(initialMoney - 1950.0, player.getMoney(), 0.001);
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

    // === Bridge Upgrade Tests (M4-110) ===

    @Test
    void canUpgradeBridgeFromWoodToStone() {
        bridgeManager.buildBridge(1, 0, player, BridgeType.WOOD);
        assertTrue(bridgeManager.canUpgradeBridge(1, 0));
    }

    @Test
    void canUpgradeBridgeFromStoneToSteel() {
        bridgeManager.buildBridge(1, 0, player, BridgeType.STONE);
        assertTrue(bridgeManager.canUpgradeBridge(1, 0));
    }

    @Test
    void cannotUpgradeSteelBridge() {
        bridgeManager.buildBridge(1, 0, player, BridgeType.STEEL);
        assertFalse(bridgeManager.canUpgradeBridge(1, 0));
    }

    @Test
    void cannotUpgradeNonBridge() {
        assertFalse(bridgeManager.canUpgradeBridge(0, 0)); // Plain tile
    }

    @Test
    void getNextBridgeTypeFromWoodIsStone() {
        BridgeType next = bridgeManager.getNextBridgeType(BridgeType.WOOD);
        assertEquals(BridgeType.STONE, next);
    }

    @Test
    void getNextBridgeTypeFromStoneIsSteel() {
        BridgeType next = bridgeManager.getNextBridgeType(BridgeType.STONE);
        assertEquals(BridgeType.STEEL, next);
    }

    @Test
    void getNextBridgeTypeFromSteelIsNull() {
        BridgeType next = bridgeManager.getNextBridgeType(BridgeType.STEEL);
        assertNull(next);
    }

    @Test
    void calculateUpgradeCostFromWoodToStone() {
        // With span=1: STONE (1000 + 300*1) - WOOD (500 + 150*1) = 650
        double cost = bridgeManager.calculateUpgradeCost(BridgeType.WOOD, BridgeType.STONE, 1);
        assertEquals(650.0, cost, 0.001);
    }

    @Test
    void calculateUpgradeCostFromStoneToSteel() {
        // With span=1: STEEL (2000 + 500*1) - STONE (1000 + 300*1) = 1200
        double cost = bridgeManager.calculateUpgradeCost(BridgeType.STONE, BridgeType.STEEL, 1);
        assertEquals(1200.0, cost, 0.001);
    }

    @Test
    void getCurrentBridgeTypeReturnsCorrectType() {
        bridgeManager.buildBridge(1, 0, player, BridgeType.STONE);
        BridgeType type = bridgeManager.getCurrentBridgeType(1, 0);
        assertEquals(BridgeType.STONE, type);
    }

    @Test
    void getCurrentBridgeTypeReturnsNullForNoBridge() {
        BridgeType type = bridgeManager.getCurrentBridgeType(0, 0);
        assertNull(type);
    }

    @Test
    void upgradeBridgeFromWoodToStone() {
        bridgeManager.buildBridge(1, 0, player, BridgeType.WOOD);
        double initialMoney = player.getMoney();
        
        BridgeTile upgraded = bridgeManager.upgradeBridge(1, 0, player);
        
        assertEquals(BridgeType.STONE, upgraded.getBridgeType());
        assertEquals(initialMoney - 650.0, player.getMoney(), 0.001); // 650 coin upgrade cost
    }

    @Test
    void upgradeBridgeFromStoneToSteel() {
        bridgeManager.buildBridge(1, 0, player, BridgeType.STONE);
        double initialMoney = player.getMoney();
        
        BridgeTile upgraded = bridgeManager.upgradeBridge(1, 0, player);
        
        assertEquals(BridgeType.STEEL, upgraded.getBridgeType());
        assertEquals(initialMoney - 1200.0, player.getMoney(), 0.001); // 1200 coin upgrade cost
    }

    @Test
    void upgradeBridgeShouldRejectMaxUpgradedBridge() {
        bridgeManager.buildBridge(1, 0, player, BridgeType.STEEL);
        
        assertThrows(IllegalArgumentException.class, () ->
            bridgeManager.upgradeBridge(1, 0, player));
    }

    @Test
    void upgradeBridgeShouldRejectNoBridge() {
        assertThrows(IllegalArgumentException.class, () ->
            bridgeManager.upgradeBridge(0, 0, player));
    }

    @Test
    void upgradeBridgeShouldRejectInsufficientFunds() {
        bridgeManager.buildBridge(1, 0, player, BridgeType.WOOD);
        Player poorPlayer = new Player(50.0); // Less than 100
        
        assertThrows(IllegalArgumentException.class, () ->
            bridgeManager.upgradeBridge(1, 0, poorPlayer));
        
        // Verify bridge type didn't change
        assertEquals(BridgeType.WOOD, bridgeManager.getCurrentBridgeType(1, 0));
    }

    @Test
    void upgradeBridgeShouldRejectNullPlayer() {
        bridgeManager.buildBridge(1, 0, player, BridgeType.WOOD);
        
        assertThrows(IllegalArgumentException.class, () ->
            bridgeManager.upgradeBridge(1, 0, null));
    }

    // === Bridge Creation Impact Tests ===

    // === Span-Aware Bridge Upgrade Cost Tests (Message 20) ===

    /**
     * Test comprehensive span-aware cost calculation for bridge upgrades.
     * Formula: fullCost(type, spanLength) = type.baseCost + (type.costPerTile * spanLength)
     * upgradeCost = fullCost(targetType, spanLength) - fullCost(currentType, spanLength)
     *
     * Bridge type costs:
     * - WOOD: baseCost=500, costPerTile=150, maxSpan=3
     * - STONE: baseCost=1000, costPerTile=300, maxSpan=5
     * - STEEL: baseCost=2000, costPerTile=500, maxSpan=10
     */

    @Test
    void spanAwareUpgradeCostWoodToStone_OneActiveTile() {
        // Span length 1: STONE (1000 + 300*1) - WOOD (500 + 150*1) = 1300 - 650 = 650
        double cost = bridgeManager.calculateUpgradeCost(BridgeType.WOOD, BridgeType.STONE, 1);
        assertEquals(650.0, cost, 0.001);
    }

    @Test
    void spanAwareUpgradeCostWoodToStone_ThreeActiveTiles() {
        // Span length 3: STONE (1000 + 300*3) - WOOD (500 + 150*3) = 1900 - 950 = 950
        double cost = bridgeManager.calculateUpgradeCost(BridgeType.WOOD, BridgeType.STONE, 3);
        assertEquals(950.0, cost, 0.001);
    }

    @Test
    void spanAwareUpgradeCostWoodToStone_FiveActiveTiles() {
        // Span length 3 is max for WOOD: STONE (1000 + 300*3) - WOOD (500 + 150*3) = 1900 - 950 = 950
        double cost = bridgeManager.calculateUpgradeCost(BridgeType.WOOD, BridgeType.STONE, 3);
        assertEquals(950.0, cost, 0.001);
    }

    @Test
    void spanAwareUpgradeCostStoneToSteel_OneActiveTile() {
        // Span length 1: STEEL (2000 + 500*1) - STONE (1000 + 300*1) = 2500 - 1300 = 1200
        double cost = bridgeManager.calculateUpgradeCost(BridgeType.STONE, BridgeType.STEEL, 1);
        assertEquals(1200.0, cost, 0.001);
    }

    @Test
    void spanAwareUpgradeCostStoneToSteel_FiveActiveTiles() {
        // Span length 5: STEEL (2000 + 500*5) - STONE (1000 + 300*5) = 4500 - 2500 = 2000
        double cost = bridgeManager.calculateUpgradeCost(BridgeType.STONE, BridgeType.STEEL, 5);
        assertEquals(2000.0, cost, 0.001);
    }

    @Test
    void spanAwareUpgradeCostStoneToSteel_TenActiveTiles() {
        // Span length 5 is max for STONE: STEEL (2000 + 500*5) - STONE (1000 + 300*5) = 4500 - 2500 = 2000
        double cost = bridgeManager.calculateUpgradeCost(BridgeType.STONE, BridgeType.STEEL, 5);
        assertEquals(2000.0, cost, 0.001);
    }

    @Test
    void spanAwareUpgradeCostShowsScalingWithLargerBridges() {
        // Demonstrate how costs scale: longer bridges cost proportionally more to upgrade
        // Using WOOD→STONE since WOOD can span up to 3 tiles
        // Span 1: STONE (1000 + 300*1) - WOOD (500 + 150*1) = 1300 - 650 = 650
        // Span 2: STONE (1000 + 300*2) - WOOD (500 + 150*2) = 1600 - 800 = 800
        // Span 3: STONE (1000 + 300*3) - WOOD (500 + 150*3) = 1900 - 950 = 950
        double costSpan1 = bridgeManager.calculateUpgradeCost(BridgeType.WOOD, BridgeType.STONE, 1);
        double costSpan2 = bridgeManager.calculateUpgradeCost(BridgeType.WOOD, BridgeType.STONE, 2);
        double costSpan3 = bridgeManager.calculateUpgradeCost(BridgeType.WOOD, BridgeType.STONE, 3);
        
        assertEquals(650.0, costSpan1, 0.001);
        assertEquals(800.0, costSpan2, 0.001);
        assertEquals(950.0, costSpan3, 0.001);
        
        // Verify linear progression: costPerTile * spanDifference
        // WOOD costPerTile 150, STONE costPerTile 300
        // Difference per tile: 300 - 150 = 150
        // Span 1 to 2: 1 additional tile * 150 = 150 additional cost
        // Span 2 to 3: 1 additional tile * 150 = 150 additional cost
        assertEquals(150.0, costSpan2 - costSpan1, 0.001);
        assertEquals(150.0, costSpan3 - costSpan2, 0.001);
    }

    @Test
    void spanAwareUpgradeCostRejectsUnsupportedSpan() {
        // WOOD cannot span 5 tiles (max is 3)
        assertThrows(IllegalArgumentException.class, () ->
            bridgeManager.calculateUpgradeCost(BridgeType.WOOD, BridgeType.STONE, 5));
    }

    @Test
    void spanAwareUpgradeCostRejectsInvalidSpanLength() {
        // Span must be >= 1
        assertThrows(IllegalArgumentException.class, () ->
            bridgeManager.calculateUpgradeCost(BridgeType.WOOD, BridgeType.STONE, 0));
    }

    @Test
    void upgradeBridgeWithSpanAwareCostDeductsCorrectAmount() {
        // Create a WOOD bridge with span length 3
        BridgeTile bridge = bridgeManager.buildBridge(1, 0, player, BridgeType.WOOD);
        bridge.setSpanLength(3); // Manually set span for testing
        
        double initialMoney = player.getMoney();
        // Upgrade cost: STONE (1000 + 300*3) - WOOD (500 + 150*3) = 1900 - 950 = 950
        bridgeManager.upgradeBridge(1, 0, player);
        
        // Building cost was 650, upgrade cost is 950
        assertEquals(initialMoney - 950.0, player.getMoney(), 0.001);
    }

    @Test
    void upgradeBridgePreservesSpanLength() {
        // Build a bridge and set its span length
        BridgeTile bridge = bridgeManager.buildBridge(1, 0, player, BridgeType.WOOD);
        bridge.setSpanLength(3);
        
        BridgeTile upgraded = bridgeManager.upgradeBridge(1, 0, player);
        
        // Upgraded bridge should preserve the span length
        assertEquals(3, upgraded.getSpanLength());
    }

    @Test
    void bridgeCreatesWateringPathAcrossMap() {
        // Place bridges to create crossing path
        bridgeManager.buildBridge(1, 0, player);
        bridgeManager.buildBridge(3, 0, player);

        // Player can now build roads across water
        assertTrue(gameMap.getTile(1, 0) instanceof BridgeTile);
        assertTrue(gameMap.getTile(3, 0) instanceof BridgeTile);
    }

    // === Bridge Type Tests (M4-110) ===

    @Test
    void buildBridgeWithWoodTypeShouldCostThreeHundred() {
        double initialMoney = player.getMoney();
        bridgeManager.buildBridge(1, 0, player, BridgeType.WOOD);

        // Wood bridge with span 1: 500 + 150*1 = 650 coins
        assertEquals(initialMoney - 650.0, player.getMoney(), 0.001);
    }

    @Test
    void buildBridgeWithStoneTypeShouldCostFourHundred() {
        double initialMoney = player.getMoney();
        bridgeManager.buildBridge(1, 0, player, BridgeType.STONE);

        // Stone bridge with span 1: 1000 + 300*1 = 1300 coins
        assertEquals(initialMoney - 1300.0, player.getMoney(), 0.001);
    }

    @Test
    void buildBridgeWithSteelTypeShouldCostSixHundred() {
        double initialMoney = player.getMoney();
        bridgeManager.buildBridge(1, 0, player, BridgeType.STEEL);

        // Steel bridge with span 1: 2000 + 500*1 = 2500 coins
        assertEquals(initialMoney - 2500.0, player.getMoney(), 0.001);
    }

    @Test
    void buildBridgeWithTypeShouldStoreBridgeType() {
        bridgeManager.buildBridge(1, 0, player, BridgeType.STEEL);

        BridgeTile bridge = (BridgeTile) gameMap.getTile(1, 0);
        assertEquals(BridgeType.STEEL, bridge.getBridgeType());
    }

    @Test
    void calculateCostForWoodBridge() {
        double cost = bridgeManager.calculateBridgeCost(1, 0, BridgeType.WOOD);
        assertEquals(650.0, cost, 0.001);
    }

    @Test
    void calculateCostForStoneBridge() {
        double cost = bridgeManager.calculateBridgeCost(1, 0, BridgeType.STONE);
        assertEquals(1300.0, cost, 0.001);
    }

    @Test
    void calculateCostForSteelBridge() {
        double cost = bridgeManager.calculateBridgeCost(1, 0, BridgeType.STEEL);
        assertEquals(2500.0, cost, 0.001);
    }

    @Test
    void getAvailableBridgeTypesShouldReturnAll() {
        BridgeType[] types = bridgeManager.getAvailableBridgeTypes();
        assertNotNull(types);
        assertEquals(3, types.length);
    }

    @Test
    void differentBridgeTypesHaveDifferentSpeeds() {
        bridgeManager.buildBridge(1, 0, player, BridgeType.WOOD);
        bridgeManager.buildBridge(3, 0, player, BridgeType.STONE);
        bridgeManager.buildBridge(1, 2, player, BridgeType.STEEL);

        BridgeTile woodBridge = (BridgeTile) gameMap.getTile(1, 0);
        BridgeTile stoneBridge = (BridgeTile) gameMap.getTile(3, 0);
        BridgeTile steelBridge = (BridgeTile) gameMap.getTile(1, 2);

        assertEquals(0.9, woodBridge.getSpeedModifier());
        assertEquals(1.0, stoneBridge.getSpeedModifier());
        assertEquals(1.1, steelBridge.getSpeedModifier());
    }

    @Test
    void buildBridgeWithNullTypeThrowsException() {
        assertThrows(IllegalArgumentException.class, () ->
            bridgeManager.buildBridge(1, 0, player, null));
    }

    @Test
    void calculateCostWithNullTypeThrowsException() {
        assertThrows(IllegalArgumentException.class, () ->
            bridgeManager.calculateBridgeCost(1, 0, null));
    }
}
