package com.transporttycoon.model.tile;

/**
 * Represents plain terrain on the map.
 *
 * <p>Plain tiles are the most basic and versatile terrain type. They have:
 * <ul>
 *   <li>Fully buildable - roads and structures can be built without restrictions</li>
 *   <li>Fully traversable - vehicles can move through at normal speed</li>
 *   <li>Normal construction cost (1.0x multiplier)</li>
 *   <li>Normal vehicle speed (1.0x multiplier)</li>
 * </ul>
 *
 * <p>Plain tiles serve as the baseline for gameplay mechanics and cost calculations.
 * All cost and speed modifiers are 1.0, making this the reference terrain type.
 *
 * <p>In the game world, plains represent open grasslands, fields, or cleared areas
 * suitable for building infrastructure and transportation networks.</p>
 *
 * @author Member 2
 * @since Milestone 2
 * @see Tile
 * @see TerrainTile
 * @see TileType
 */
public class PlainTile extends TerrainTile {
    /** Construction cost multiplier for plain terrain (no penalty). */
    private static final double CONSTRUCTION_MODIFIER = 1.0;

    /** Vehicle speed multiplier for plain terrain (no penalty). */
    private static final double SPEED_MODIFIER = 1.0;

    /**
     * Creates a plain tile at the given coordinates.
     *
     * @param x the tile x-coordinate on the map
     * @param y the tile y-coordinate on the map
     */
    public PlainTile(int x, int y) {
        super(x, y, TileType.PLAIN);
    }

    /**
     * Plain tiles are always buildable.
     *
     * <p>Roads, stops, garages, and other structures can be freely built on plain
     * terrain without restrictions.</p>
     *
     * @return always {@code true}
     */
    @Override
    public boolean isBuildable() {
        return true;
    }

    /**
     * Plain tiles are always traversable.
     *
     * <p>Vehicles can move through plain terrain without obstruction, at normal
     * velocity.</p>
     *
     * @return always {@code true}
     */
    @Override
    public boolean isTraversable() {
        return true;
    }

    /**
     * Plain terrain has no construction cost modifier.
     *
     * <p>Building roads, stops, garages, and other structures on plain terrain
     * costs the base price without any penalty or discount.</p>
     *
     * @return always {@code 1.0} (normal cost)
     */
    @Override
    public double getConstructionCostModifier() {
        return CONSTRUCTION_MODIFIER;
    }

    /**
     * Plain terrain has no vehicle speed penalty.
     *
     * <p>Vehicles move at their full speed capability through plain terrain,
     * making it the most efficient terrain for transportation networks.</p>
     *
     * @return always {@code 1.0} (normal speed)
     */
    @Override
    public double getSpeedModifier() {
        return SPEED_MODIFIER;
    }
}
