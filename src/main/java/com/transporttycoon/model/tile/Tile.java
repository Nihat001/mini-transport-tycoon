package com.transporttycoon.model.tile;

/**
 * Abstract base class for all map tiles in the game world.
 *
 * <p>Every tile in the game map is represented by a Tile instance. A tile has:
 * <ul>
 *   <li>A position (x, y) on the game map</li>
 *   <li>A terrain type (plain, forest, water, etc.)</li>
 *   <li>Properties affecting gameplay mechanics (buildability, traversability, modifiers)</li>
 * </ul>
 *
 * <p>Subclasses must implement terrain-specific behavior by providing terrain type
 * information and terrain-specific modifiers for cost and speed.</p>
 *
 * <p>This class follows the Template Method pattern, allowing subclasses to define
 * terrain-specific properties while the base class handles coordinate management.</p>
 *
 * @author Member 2
 * @since Milestone 2
 */
public abstract class Tile {
    private final int x;
    private final int y;

    /**
     * Creates a tile at the given map coordinates.
     *
     * @param x the tile x-coordinate (column on the map)
     * @param y the tile y-coordinate (row on the map)
     * @throws IllegalArgumentException if x or y is negative
     */
    protected Tile(int x, int y) {
        if (x < 0 || y < 0) {
            throw new IllegalArgumentException("Tile coordinates must be non-negative");
        }
        this.x = x;
        this.y = y;
    }

    /**
     * Returns the tile x-coordinate.
     *
     * @return the x-coordinate (column on the map)
     */
    public int getX() {
        return x;
    }

    /**
     * Returns the tile y-coordinate.
     *
     * @return the y-coordinate (row on the map)
     */
    public int getY() {
        return y;
    }

    /**
     * Returns the terrain type of this tile.
     *
     * <p>The terrain type determines the visual representation and gameplay properties
     * of the tile (e.g., buildability, traversability, cost/speed modifiers).</p>
     *
     * @return the {@link TileType} of this tile
     */
    public abstract TileType getTileType();

    /**
     * Determines whether roads and other structures can be built on this tile.
     *
     * <p>Water tiles are typically not buildable (as per FR-03), while plain and
     * forest tiles are usually buildable.</p>
     *
     * @return {@code true} if structures can be built on this tile, {@code false} otherwise
     */
    public abstract boolean isBuildable();

    /**
     * Determines whether vehicles can traverse through this tile.
     *
     * <p>Most terrain tiles are traversable. Water tiles without bridges (FR-03) are
     * not traversable.</p>
     *
     * @return {@code true} if vehicles can move through this tile, {@code false} otherwise
     */
    public abstract boolean isTraversable();

    /**
     * Returns the construction cost modifier for this terrain.
     *
     * <p>The modifier is applied as a multiplier to base construction costs.
     * Examples:
     * <ul>
     *   <li>1.0 = normal cost (plain terrain)</li>
     *   <li>1.5 = 50% more expensive (forest, rocky terrain)</li>
     *   <li>0.5 = 50% cheaper</li>
     * </ul>
     *
     * @return the cost multiplier (typically {@code >= 0.5} and {@code <= 2.0})
     */
    public abstract double getConstructionCostModifier();

    /**
     * Returns the speed modifier for vehicles on this terrain.
     *
     * <p>The modifier affects how quickly vehicles can move through the tile.
     * Examples:
     * <ul>
     *   <li>1.0 = normal speed (plain terrain)</li>
     *   <li>0.7 = 30% slower (forest terrain)</li>
     *   <li>1.2 = 20% faster</li>
     * </ul>
     *
     * @return the speed multiplier (typically 0.5 to 1.0 for slower terrain)
     */
    public abstract double getSpeedModifier();

    /**
     * Returns a string representation of this tile.
     *
     * <p>The representation includes the tile position and terrain type.</p>
     *
     * @return a string like "Tile[PLAIN at (5, 10)]"
     */
    @Override
    public String toString() {
        return String.format("Tile[%s at (%d, %d)]", getTileType(), x, y);
    }

    /**
     * Checks if this tile is equal to another object.
     *
     * <p>Two tiles are equal if they have the same coordinates and terrain type.</p>
     *
     * @param obj the object to compare with
     * @return {@code true} if equal, {@code false} otherwise
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Tile other)) return false;
        return this.x == other.x && this.y == other.y && this.getTileType() == other.getTileType();
    }

    /**
     * Returns the hash code for this tile.
     *
     * @return the hash code based on coordinates and terrain type
     */
    @Override
    public int hashCode() {
        return 31 * (31 * x + y) + getTileType().hashCode();
    }
}
