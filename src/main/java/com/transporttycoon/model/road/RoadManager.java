package com.transporttycoon.model.road;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.tile.Tile;

/**
 * Manager for road building and placement logic on the game map.
 *
 * <p>This class handles all aspects of road construction, including:
 * <ul>
 *   <li>Validating placement locations (tile must be buildable, not already have a road)</li>
 *   <li>Calculating construction costs based on terrain type</li>
 *   <li>Handling player payment for road construction</li>
 *   <li>Actually placing roads on the map</li>
 * </ul>
 *
 * <p>Road placement follows these rules (FR-02, FR-03):
 * <ul>
 *   <li>Roads can only be built on buildable terrain (plains, forests)</li>
 *   <li>Roads cannot be built on water tiles (lakes, rivers) without bridges (Issue #5)</li>
 *   <li>Roads cannot be built where a road or garage already exists</li>
 *   <li>Player must have sufficient funds to pay the construction cost</li>
 * </ul>
 *
 * <p>The construction cost is calculated as:
 * <code>actualCost = Road.BASE_COST * tile.getConstructionCostModifier()</code>
 *
 * <p>For example:
 * <ul>
 *   <li>Plain tile: 100 * 1.0 = 100 coins</li>
 *   <li>Forest tile: 100 * 1.5 = 150 coins (30% more expensive due to forest clearing)</li>
 * </ul>
 *
 * @author Member 2
 * @since Milestone 2
 * @see Road The road model class
 * @see GameMap The map where roads are placed
 * @see com.transporttycoon.model.tile.Tile Tile provides buildability and cost modifiers
 * @see FR-02 Player shall be able to build roads
 * @see FR-03 Game shall prevent building on forbidden terrain
 */
public class RoadManager {
    private final GameMap map;

    /**
     * Creates a RoadManager for the given game map.
     *
     * @param map the game map where roads will be placed
     * @throws IllegalArgumentException if map is null
     */
    public RoadManager(GameMap map) {
        if (map == null) {
            throw new IllegalArgumentException("GameMap cannot be null");
        }
        this.map = map;
    }

    /**
     * Calculates the construction cost for a road at the given tile.
     *
     * <p>The cost depends on the terrain type. The formula is:
     * <code>cost = Road.BASE_COST * tile.getConstructionCostModifier()</code>
     *
     * <p>Examples:
     * <ul>
     *   <li>Plain tile (modifier 1.0): 100 * 1.0 = 100</li>
     *   <li>Forest tile (modifier 1.5): 100 * 1.5 = 150</li>
     *   <li>Water tile (modifier 0.0): 100 * 0.0 = 0 (but cannot build there)</li>
     * </ul>
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return the construction cost for a road at that position
     * @throws IllegalArgumentException if coordinates are out of bounds
     * @throws IllegalArgumentException if there is no tile at the position
     */
    public double calculateRoadCost(int x, int y) {
        if (!map.isInsideBounds(x, y)) {
            throw new IllegalArgumentException("Coordinates out of bounds: (" + x + ", " + y + ")");
        }
        Tile tile = map.getTile(x, y);
        if (tile == null) {
            throw new IllegalArgumentException("No tile exists at coordinates: (" + x + ", " + y + ")");
        }
        return Road.BASE_COST * tile.getConstructionCostModifier();
    }

    /**
     * Checks whether a road can be built at the given coordinates.
     *
     * <p>A road can be built if ALL of the following conditions are met:
     * <ul>
     *   <li>The coordinates are within map bounds</li>
     *   <li>A tile exists at that position</li>
     *   <li>The tile is buildable (not water)</li>
     *   <li>No road already exists at that position</li>
     *   <li>No garage already exists at that position</li>
     * </ul>
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} if a road can be built, {@code false} otherwise
     */
    public boolean canBuildRoad(int x, int y) {
        if (!map.isInsideBounds(x, y)) {
            return false;
        }
        // Use the existing method in GameMap
        return map.canBuildRoad(x, y);
    }

    /**
     * Attempts to build a road at the given position, deducting cost from the player.
     *
     * <p>This method:
     * <ol>
     *   <li>Validates that a road can be built at the position</li>
     *   <li>Calculates the construction cost based on terrain</li>
     *   <li>Checks that the player has sufficient funds</li>
     *   <li>Deducts the cost from the player</li>
     *   <li>Places the road on the map</li>
     *   <li>Returns the created Road object</li>
     * </ol>
     *
     * <p>If any step fails, an exception is thrown and NO changes are made
     * (player is not charged, road is not placed).</p>
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @param player the player who is paying for the road
     * @return the Road object that was created and placed
     * @throws IllegalArgumentException if road cannot be built there
     * @throws IllegalArgumentException if player is null
     * @throws IllegalArgumentException if player doesn't have enough money
     * @see #canBuildRoad(int, int)
     * @see #calculateRoadCost(int, int)
     */
    public Road buildRoad(int x, int y, Player player) {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
        if (!canBuildRoad(x, y)) {
            throw new IllegalArgumentException(
                    "Cannot build road at coordinates: (" + x + ", " + y + ")");
        }

        // Calculate the cost
        double cost = calculateRoadCost(x, y);

        // Check if player has enough money (this will throw if not)
        if (cost > player.getMoney()) {
            throw new IllegalArgumentException(
                    "Not enough money to build road. Required: " + cost + ", Available: " + player.getMoney());
        }

        // Deduct the cost from the player
        player.spendMoney(cost);

        // Create the road with the calculated cost
        Road road = new Road(x, y, cost);

        // Place the road on the map
        map.buildRoad(x, y);

        return road;
    }

    /**
     * Checks whether a road exists at the given coordinates.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} if a road exists there, {@code false} otherwise
     * @throws IllegalArgumentException if coordinates are out of bounds
     */
    public boolean hasRoad(int x, int y) {
        return map.hasRoad(x, y);
    }
}
