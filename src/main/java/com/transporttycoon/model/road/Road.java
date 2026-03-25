package com.transporttycoon.model.road;

/**
 * Represents a road segment on a single tile on the game map.
 *
 * <p>A road is a piece of infrastructure that:
 * <ul>
 *   <li>Occupies a single tile position on the map</li>
 *   <li>Allows vehicle movement along defined routes</li>
 *   <li>Has a construction cost that depends on the terrain type (plain, forest, etc.)</li>
 *   <li>Cannot be built on water tiles (unless there is a bridge - Issue #5)</li>
 *   <li>Enables connectivity between cities, facilities, garages, and stops</li>
 * </ul>
 *
 * <p>Roads are fundamental to the transport network (FR-02, FR-03). The player builds
 * roads to establish routes for vehicles to follow. Each road segment corresponds to
 * one tile and must be placed on buildable terrain.</p>
 *
 * <p>The cost to build a road is calculated as:
 * <code>actualCost = BASE_COST * terrainCostModifier</code>
 * where terrainCostModifier is provided by the terrain tile (e.g., 1.5 for forests).</p>
 *
 * <p>Roads are immutable after creation - once built on a tile, they remain there.
 * Road removal/destruction is not implemented in Milestone 2.</p>
 *
 * @author Member 2
 * @since Milestone 2
 * @see com.transporttycoon.model.map.GameMap GameMap (stores roads in a 2D array)
 * @see com.transporttycoon.model.tile.Tile Tile (defines buildability and cost modifiers)
 * @see FR-02 Player shall be able to build roads to connect cities and facilities
 * @see FR-03 Game shall prevent building roads on forbidden terrain (e.g. lakes)
 */
public class Road {
    /** Base construction cost for a road on plain terrain. */
    public static final double BASE_COST = 100.0;

    private final int x;
    private final int y;
    private final double constructionCost;

    /**
     * Creates a road at the given coordinates with the specified construction cost.
     *
     * <p>The construction cost should be pre-calculated as BASE_COST multiplied by
     * the terrain's construction cost modifier. This class stores the actual cost paid.</p>
     *
     * @param x the tile x-coordinate where the road is built
     * @param y the tile y-coordinate where the road is built
     * @param constructionCost the actual cost paid to build this road (after terrain modifiers)
     * @throws IllegalArgumentException if x or y is negative, or if constructionCost is negative
     */
    public Road(int x, int y, double constructionCost) {
        if (x < 0 || y < 0) {
            throw new IllegalArgumentException("Road coordinates must be non-negative");
        }
        if (constructionCost < 0) {
            throw new IllegalArgumentException("Construction cost cannot be negative");
        }
        this.x = x;
        this.y = y;
        this.constructionCost = constructionCost;
    }

    /**
     * Returns the x-coordinate of this road on the map.
     *
     * @return the x-coordinate (column)
     */
    public int getX() {
        return x;
    }

    /**
     * Returns the y-coordinate of this road on the map.
     *
     * @return the y-coordinate (row)
     */
    public int getY() {
        return y;
    }

    /**
     * Returns the construction cost that was paid to build this road.
     *
     * <p>This is the actual cost after applying the terrain's construction cost modifier:</p>
     * <code>constructionCost = BASE_COST * terrainModifier</code>
     *
     * @return the construction cost
     */
    public double getConstructionCost() {
        return constructionCost;
    }

    @Override
    public String toString() {
        return String.format("Road(x=%d, y=%d, cost=%.2f)", x, y, constructionCost);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        Road other = (Road) obj;
        return x == other.x && y == other.y;
    }

    @Override
    public int hashCode() {
        return 31 * x + y;
    }
}
