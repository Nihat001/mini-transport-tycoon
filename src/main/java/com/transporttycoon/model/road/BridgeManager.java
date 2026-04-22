package com.transporttycoon.model.road;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.tile.BridgeTile;
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.model.tile.WaterTile;

/**
 * Manager for bridge building and placement logic on water tiles.
 *
 * <p>This class handles all aspects of bridge construction, including:
 * <ul>
 *   <li>Validating placement locations (tile must be water, not already have a bridge)</li>
 *   <li>Calculating construction costs for bridges (base cost with terrain modifier)</li>
 *   <li>Handling player payment for bridge construction</li>
 *   <li>Replacing water tiles with bridge tiles on the map</li>
 * </ul>
 *
 * <p>Bridge placement follows these rules (FR-03):
 * <ul>
 *   <li>Bridges can ONLY be built on water tiles (lakes, rivers)</li>
 *   <li>Bridges cannot be built where a bridge already exists</li>
 *   <li>Player must have sufficient funds to pay the construction cost</li>
 *   <li>Once a bridge is placed, a road can be built on top of it</li>
 * </ul>
 *
 * <p>The construction cost for a bridge is calculated as:
 * <code>actualCost = Bridge.BASE_COST * Bridge.CONSTRUCTION_MODIFIER</code>
 *
 * <p>Bridge costs are fixed since they are only built on water tiles (no water modifier).
 * Base cost is 100 coins, with 2.0x multiplier = 200 coins per bridge.
 *
 * <p>Bridge tiles become both buildable and traversable, allowing roads and vehicles
 * to use them just like plain terrain.</p>
 *
 * @author Member 2
 * @since Milestone 2
 * @see BridgeTile The bridge tile model class
 * @see WaterTile Water tiles where bridges are placed
 * @see GameMap The map where bridges are placed
 * @see FR-03 Special structures may allow roads over forbidden terrain (bridges)
 * @see Issue #5 Implement Bridge logic for water tiles
 */
public class BridgeManager {
    /** Base construction cost for a bridge. */
    public static final double BASE_COST = 100.0;

    /** Construction cost multiplier for bridges (2.0x = expensive engineering). */
    public static final double CONSTRUCTION_MODIFIER = 2.0;

    /** Actual cost to build a single bridge tile. */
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
     * Gets the cost of building a single bridge.
     *
     * <p>Bridge construction cost is fixed at 200 coins (base 100 * modifier 2.0),
     * since bridges are only built on water tiles which have no cost modifier.</p>
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return the construction cost for a bridge (always 200.0)
     * @throws IllegalArgumentException if coordinates are out of bounds
     * @throws IllegalArgumentException if there is no tile at the position
     */
    public double calculateBridgeCost(int x, int y) {
        if (!map.isInsideBounds(x, y)) {
            throw new IllegalArgumentException("Coordinates out of bounds: (" + x + ", " + y + ")");
        }
        Tile tile = map.getTile(x, y);
        if (tile == null) {
            throw new IllegalArgumentException("No tile exists at coordinates: (" + x + ", " + y + ")");
        }
        return BRIDGE_COST;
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
     * <p>This method:
     * <ol>
     *   <li>Validates that a bridge can be built at the position (must be water)</li>
     *   <li>Calculates the construction cost (fixed at 200 coins)</li>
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
     * @see #canBuildBridge(int, int)
     * @see #calculateBridgeCost(int, int)
     */
    public BridgeTile buildBridge(int x, int y, Player player) {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
        if (!canBuildBridge(x, y)) {
            throw new IllegalArgumentException(
                    "Cannot build bridge at coordinates: (" + x + ", " + y + ")");
        }

        // Calculate the cost
        double cost = calculateBridgeCost(x, y);

        // Check player has funds
        if (cost > player.getMoney()) {
            throw new IllegalArgumentException(
                    "Insufficient funds to build bridge. Cost: " + cost + " coins, Available: " + player.getMoney());
        }

        // Charge the player
        player.spendMoney(cost);

        // Create and place the bridge
        BridgeTile bridge = new BridgeTile(x, y);
        map.setTile(x, y, bridge);
        map.buildRoad(x, y);

        return bridge;
    }
}
