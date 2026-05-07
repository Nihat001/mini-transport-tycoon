package com.transporttycoon.model.road;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.tile.BridgeTile;
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.model.tile.WaterTile;
import com.transporttycoon.service.BridgeCostCalculator;

/**
 * Manager for bridge building and placement logic on water tiles.
 *
 * <p>This class handles all aspects of bridge construction, including:
 * <ul>
 *   <li>Validating placement locations (tile must be water, not already have a bridge)</li>
 *   <li>Calculating construction costs for bridges (varies by bridge type)</li>
 *   <li>Supporting multiple bridge types (Wood, Stone, Steel)</li>
 *   <li>Handling player payment for bridge construction</li>
 *   <li>Replacing water tiles with bridge tiles on the map</li>
 * </ul>
 *
 * <p>Bridge types available:
 * <ul>
 *   <li>WOOD - 150 coins base, 0.9x speed, max 3 tiles</li>
 *   <li>STONE - 200 coins base, 1.0x speed, max 5 tiles</li>
 *   <li>STEEL - 300 coins base, 1.1x speed, max 10 tiles</li>
 * </ul>
 *
 * <p>Bridge placement follows these rules (FR-03):
 * <ul>
 *   <li>Bridges can ONLY be built on water tiles (rivers)</li>
 *   <li>Bridges cannot be built where a bridge already exists</li>
 *   <li>Player must have sufficient funds to pay the construction cost</li>
 *   <li>Once a bridge is placed, a road can be built on top of it</li>
 * </ul>
 *
 * <p>Bridge tiles become both buildable and traversable, allowing roads and vehicles
 * to use them just like plain terrain.</p>
 *
 * @author Member 2
 * @since Milestone 2
 * @see BridgeTile The bridge tile model class
 * @see BridgeType The different bridge types
 * @see WaterTile Water tiles where bridges are placed
 * @see GameMap The map where bridges are placed
 * @see FR-03 Special structures may allow roads over forbidden terrain (bridges)
 * @see Issue #5 Implement Bridge logic for water tiles
 */
public class BridgeManager {
    /** Base construction cost for a bridge (used for default stone bridge). */
    public static final double BASE_COST = 100.0;

    /** Construction cost multiplier for bridges (2.0x = expensive engineering). */
    public static final double CONSTRUCTION_MODIFIER = 2.0;

    /** Actual cost to build a single stone bridge tile (default). */
    public static final double BRIDGE_COST = BASE_COST * CONSTRUCTION_MODIFIER; // 200.0

    private final GameMap map;

    /**
     * Creates a BridgeManager for the given game map.
     *
     * @param map the game map where bridges will be placed
     * @throws IllegalArgumentException if map is null
     */
    public BridgeManager(GameMap map) {
        if (map == null) {
            throw new IllegalArgumentException("GameMap cannot be null");
        }
        this.map = map;
    }

    /**
     * Gets the cost of building a single bridge of the default type (WOOD).
     *
     * <p>Bridge construction cost is fixed at 300 coins (base 150 * modifier 2.0),
     * since bridges are only built on water tiles which have no cost modifier.</p>
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return the construction cost for a wood bridge (always 300.0)
     * @throws IllegalArgumentException if coordinates are out of bounds
     * @throws IllegalArgumentException if there is no tile at the position
     */
    public double calculateBridgeCost(int x, int y) {
        return calculateBridgeCost(x, y, BridgeType.WOOD);
    }

    /**
     * Gets the cost of building a single bridge of a specific type.
     *
     * <p>Bridge construction cost varies by bridge type:
     * <ul>
     *   <li>WOOD: 150 * 2.0 = 300 coins</li>
     *   <li>STONE: 200 * 2.0 = 400 coins</li>
     *   <li>STEEL: 300 * 2.0 = 600 coins</li>
     * </ul>
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @param bridgeType the bridge type to calculate cost for
     * @return the construction cost for the specified bridge type
     * @throws IllegalArgumentException if coordinates are out of bounds
     * @throws IllegalArgumentException if there is no tile at the position
     * @throws IllegalArgumentException if bridgeType is null
     */
    public double calculateBridgeCost(int x, int y, BridgeType bridgeType) {
        if (bridgeType == null) {
            throw new IllegalArgumentException("BridgeType cannot be null");
        }
        if (!map.isInsideBounds(x, y)) {
            throw new IllegalArgumentException("Coordinates out of bounds: (" + x + ", " + y + ")");
        }
        Tile tile = map.getTile(x, y);
        if (tile == null) {
            throw new IllegalArgumentException("No tile exists at coordinates: (" + x + ", " + y + ")");
        }
        return bridgeType.getConstructionCost();
    }

    /**
     * Checks whether a bridge can be built at the given coordinates.
     *
     * <p>A bridge can be built if ALL of the following conditions are met:
     * <ul>
     *   <li>The coordinates are within map bounds</li>
     *   <li>A river tile exists at that position (not a lake)</li>
     *   <li>At least one adjacent tile is land (non-water) to connect to</li>
     *   <li>No bridge already exists there</li>
     * </ul>
     *
     * <p>Bridges can ONLY be built on rivers, NOT on lakes. Lakes are too large
     * (4x4+) to reasonably cross with bridges, while rivers (4+ tiles in a row)
     * represent navigable water bodies that can be bridged.</p>
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} if a bridge can be built, {@code false} otherwise
     */
    public boolean canBuildBridge(int x, int y) {
        if (!map.isInsideBounds(x, y)) {
            return false;
        }
        Tile tile = map.getTile(x, y);
        if (tile == null) {
            return false;
        }
        // Bridge can only be built on river water tiles (not lakes)
        if (!(tile instanceof WaterTile)) {
            return false;
        }
        
        WaterTile waterTile = (WaterTile) tile;
        
        // Bridge can ONLY be built on rivers, NOT on lakes
        if (!waterTile.isRiver()) {
            return false;
        }
        
        // Must have at least one adjacent land tile to connect to (valid crossing)
        return hasAdjacentLandTile(x, y);
    }

    /**
     * Checks if at least one adjacent tile is a land tile (non-water).
     * This ensures bridges form valid crossings connecting land to land.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} if at least one adjacent tile is land, {@code false} otherwise
     */
    private boolean hasAdjacentLandTile(int x, int y) {
        // Check all 8 adjacent tiles
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue; // Skip center tile
                
                int adjX = x + dx;
                int adjY = y + dy;
                
                if (map.isInsideBounds(adjX, adjY)) {
                    Tile adjTile = map.getTile(adjX, adjY);
                    // Check if adjacent tile is not water (is land)
                    if (adjTile != null && !(adjTile instanceof WaterTile)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Checks if a bridge already exists at the given coordinates.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} if a bridge exists, {@code false} otherwise
     */
    public boolean hasBridge(int x, int y) {
        if (!map.isInsideBounds(x, y)) {
            return false;
        }
        Tile tile = map.getTile(x, y);
        return tile instanceof BridgeTile;
    }

    /**
     * Attempts to build a bridge at the given position, deducting cost from the player.
     *
     * <p>This method builds a bridge of the default type (WOOD) and:
     * <ol>
     *   <li>Validates that a bridge can be built at the position (must be water)</li>
     *   <li>Calculates the construction cost (300 coins for wood)</li>
     *   <li>Checks that the player has sufficient funds</li>
     *   <li>Deducts the cost from the player</li>
     *   <li>Replaces the water tile with a bridge tile on the map</li>
     *   <li>Returns the created BridgeTile object</li>
     * </ol>
     *
     * <p>If any step fails, an exception is thrown and NO changes are made
     * (player is not charged, bridge is not placed).</p>
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @param player the player who is paying for the bridge
     * @return the BridgeTile object that was created and placed
     * @throws IllegalArgumentException if bridge cannot be built there
     * @throws IllegalArgumentException if player is null
     * @throws IllegalArgumentException if player doesn't have enough money
     * @see #buildBridge(int, int, Player, BridgeType)
     * @see #canBuildBridge(int, int)
     * @see #calculateBridgeCost(int, int)
     */
    public BridgeTile buildBridge(int x, int y, Player player) {
        return buildBridge(x, y, player, BridgeType.WOOD);
    }

    /**
     * Attempts to build a bridge of a specific type at the given position, deducting cost from the player.
     *
     * <p>This method:
     * <ol>
     *   <li>Validates that a bridge can be built at the position (must be water)</li>
     *   <li>Calculates the construction cost (varies by bridge type)</li>
     *   <li>Checks that the player has sufficient funds</li>
     *   <li>Deducts the cost from the player</li>
     *   <li>Replaces the water tile with a bridge tile on the map</li>
     *   <li>Returns the created BridgeTile object</li>
     * </ol>
     *
     * <p>If any step fails, an exception is thrown and NO changes are made
     * (player is not charged, bridge is not placed).</p>
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @param player the player who is paying for the bridge
     * @param bridgeType the type of bridge to build
     * @return the BridgeTile object that was created and placed
     * @throws IllegalArgumentException if bridge cannot be built there
     * @throws IllegalArgumentException if player is null
     * @throws IllegalArgumentException if bridgeType is null
     * @throws IllegalArgumentException if player doesn't have enough money
     * @see #canBuildBridge(int, int)
     * @see #calculateBridgeCost(int, int, BridgeType)
     */
    public BridgeTile buildBridge(int x, int y, Player player, BridgeType bridgeType) {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
        if (bridgeType == null) {
            throw new IllegalArgumentException("BridgeType cannot be null");
        }
        if (!canBuildBridge(x, y)) {
            throw new IllegalArgumentException(
                    "Cannot build bridge at coordinates: (" + x + ", " + y + ")");
        }

        // Calculate the cost for this bridge type
        double cost = calculateBridgeCost(x, y, bridgeType);

        // Check player has funds
        if (cost > player.getMoney()) {
            throw new IllegalArgumentException(
                    "Insufficient funds to build bridge. Cost: " + cost + " coins, Available: " + player.getMoney());
        }

        // Charge the player
        player.spendMoney(cost);

        // Get the original water tile before replacing it
        Tile originalTile = map.getTile(x, y);
        WaterTile originalWaterTile = (originalTile instanceof WaterTile) ? (WaterTile) originalTile : null;

        // Create and place the bridge, storing the original water tile for restoration
        BridgeTile bridge = new BridgeTile(x, y, bridgeType, originalWaterTile);
        map.setTile(x, y, bridge);
        map.buildRoad(x, y);

        return bridge;
    }

    /**
     * Get all available bridge types.
     *
     * @return array of all available bridge types
     */
    public BridgeType[] getAvailableBridgeTypes() {
        return BridgeType.getAllTypes();
    }

    /**
     * Checks if a bridge can be upgraded at the given position.
     *
     * <p>A bridge can be upgraded if:
     * <ul>
     *   <li>A bridge exists at that position</li>
     *   <li>The bridge is not already at the maximum type (STEEL)</li>
     * </ul>
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} if the bridge can be upgraded, {@code false} otherwise
     */
    public boolean canUpgradeBridge(int x, int y) {
        if (!hasBridge(x, y)) {
            return false;
        }
        BridgeTile bridge = (BridgeTile) map.getTile(x, y);
        BridgeType currentType = bridge.getBridgeType();
        return currentType != BridgeType.STEEL;
    }

    /**
     * Gets the next bridge type in the upgrade progression.
     *
     * <p>Upgrade progression: WOOD → STONE → STEEL
     * If already at STEEL (max), returns null.</p>
     *
     * @param currentType the current bridge type
     * @return the next bridge type, or null if already at max (STEEL)
     * @throws IllegalArgumentException if currentType is null
     */
    public BridgeType getNextBridgeType(BridgeType currentType) {
        if (currentType == null) {
            throw new IllegalArgumentException("BridgeType cannot be null");
        }
        
        return switch(currentType) {
            case WOOD -> BridgeType.STONE;
            case STONE -> BridgeType.STEEL;
            case STEEL -> null; // Already at max
        };
    }

    /**
     * Calculates the cost to upgrade from one bridge type to another.
     *
     * <p>Cost is calculated as: upgradeCost = fullCost(targetType, spanLength) - fullCost(currentType, spanLength)
     *
     * <p>Examples with default costs:
     * <ul>
     *   <li>WOOD → STONE (1-tile bridge): (1000 + 300*1) - (500 + 150*1) = 650 coins</li>
     *   <li>STONE → STEEL (1-tile bridge): (2000 + 500*1) - (1000 + 300*1) = 1200 coins</li>
     *   <li>WOOD → STONE (3-tile bridge): (1000 + 300*3) - (500 + 150*3) = 1300 coins</li>
     * </ul>
     *
     * @param currentType the current bridge type
     * @param targetType the target bridge type to upgrade to
     * @param spanLength the span length of the bridge in tiles
     * @return the upgrade cost (difference between types for the given span)
     * @throws IllegalArgumentException if either type is null
     * @throws IllegalArgumentException if targetType cannot support the span length
     * @throws IllegalArgumentException if targetType is not an upgrade (must be higher tier)
     * @throws IllegalArgumentException if spanLength is less than 1
     */
    public double calculateUpgradeCost(BridgeType currentType, BridgeType targetType, int spanLength) {
        if (currentType == null || targetType == null) {
            throw new IllegalArgumentException("BridgeTypes cannot be null");
        }
        
        if (spanLength < 1) {
            throw new IllegalArgumentException("spanLength must be >= 1");
        }

        // Use BridgeCostCalculator for span-aware calculation
        double upgradeCost = BridgeCostCalculator.calculateUpgradeCost(currentType, targetType, spanLength);
        
        // Validate that this is actually an upgrade (positive cost)
        if (upgradeCost < 0) {
            throw new IllegalArgumentException(
                    "Target type must not be cheaper than current type. "
                    + "Current: " + currentType + ", "
                    + "Target: " + targetType + " (span: " + spanLength + " tiles)");
        }
        
        return upgradeCost;
    }

    /**
     * Gets the current bridge type at a specific location.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return the bridge type, or null if no bridge exists
     */
    public BridgeType getCurrentBridgeType(int x, int y) {
        if (!hasBridge(x, y)) {
            return null;
        }
        BridgeTile bridge = (BridgeTile) map.getTile(x, y);
        return bridge.getBridgeType();
    }

    /**
     * Attempts to upgrade a bridge at the given position to the next tier.
     *
     * <p>This method:
     * <ol>
     *   <li>Validates that a bridge exists and can be upgraded</li>
     *   <li>Determines the next bridge type in progression (WOOD → STONE → STEEL)</li>
     *   <li>Gets the span length of the existing bridge</li>
     *   <li>Calculates the span-aware upgrade cost</li>
     *   <li>Checks that the player has sufficient funds</li>
     *   <li>Deducts the cost from the player</li>
     *   <li>Replaces the bridge with the upgraded version (maintaining span length)</li>
     *   <li>Returns the upgraded BridgeTile</li>
     * </ol>
     *
     * <p>If any step fails, an exception is thrown and NO changes are made.
     * The upgraded bridge maintains the same span length as the original.</p>
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @param player the player who is paying for the upgrade
     * @return the upgraded BridgeTile object
     * @throws IllegalArgumentException if no bridge exists at this location
     * @throws IllegalArgumentException if bridge is already at max type (STEEL)
     * @throws IllegalArgumentException if player is null
     * @throws IllegalArgumentException if player doesn't have enough money
     */
    public BridgeTile upgradeBridge(int x, int y, Player player) {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
        
        if (!hasBridge(x, y)) {
            throw new IllegalArgumentException(
                    "No bridge exists at coordinates: (" + x + ", " + y + ")");
        }
        
        if (!canUpgradeBridge(x, y)) {
            throw new IllegalArgumentException(
                    "Bridge at (" + x + ", " + y + ") is already fully upgraded to STEEL");
        }
        
        BridgeTile currentBridge = (BridgeTile) map.getTile(x, y);
        BridgeType currentType = currentBridge.getBridgeType();
        BridgeType nextType = getNextBridgeType(currentType);
        int spanLength = currentBridge.getSpanLength();
        
        // Calculate upgrade cost using span-aware formula
        double upgradeCost = calculateUpgradeCost(currentType, nextType, spanLength);
        
        // Check player has funds
        if (upgradeCost > player.getMoney()) {
            throw new IllegalArgumentException(
                    "Insufficient funds to upgrade bridge. Cost: " + upgradeCost 
                    + " coins, Available: " + player.getMoney());
        }
        
        // Charge the player
        player.spendMoney(upgradeCost);
        
        // Create and place the upgraded bridge, preserving the original water tile and span length
        BridgeTile upgradedBridge = new BridgeTile(x, y, nextType, currentBridge.getOriginalWaterTile(), spanLength);
        map.setTile(x, y, upgradedBridge);
        // Road already exists from original bridge build, no need to rebuild
        
        return upgradedBridge;
    }

    /**
     * Demolishes a bridge at the given position and restores the original water tile.
     *
     * <p>This method:
     * <ol>
     *   <li>Checks if a bridge exists at the position</li>
     *   <li>Restores the original water tile that the bridge was built on</li>
     *   <li>Removes any road overlay</li>
     *   <li>Returns true if successful, false if no bridge was found</li>
     * </ol>
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} if bridge was demolished, {@code false} if no bridge exists
     */
    public boolean demolishBridge(int x, int y) {
        if (!hasBridge(x, y)) {
            return false;
        }

        BridgeTile bridge = (BridgeTile) map.getTile(x, y);
        WaterTile originalWaterTile = bridge.getOriginalWaterTile();

        // Restore the original water tile if available
        if (originalWaterTile != null) {
            map.setTile(x, y, originalWaterTile);
        } else {
            // Fallback: create a default river tile if original wasn't stored
            WaterTile defaultWater = new WaterTile(x, y);
            defaultWater.setIsRiver(true);
            map.setTile(x, y, defaultWater);
        }

        // Remove any road overlay
        map.removeRoad(x, y);

        return true;
    }
}
