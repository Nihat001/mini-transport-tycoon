package com.transporttycoon.model.tile;

/**
 * Represents water terrain (rivers and lakes) on the map.
 *
 * <p>Water tiles represent bodies of water that are obstacles to normal movement
 * and construction. They have:
 * <ul>
 *   <li>Not buildable - roads and most structures cannot be built without special
 *       structures like bridges (see Issue #5)</li>
 *   <li>Not traversable - vehicles cannot cross without infrastructure</li>
 *   <li>Zero construction cost modifier (construction is not allowed)</li>
 *   <li>Zero speed modifier (traversal is not allowed)</li>
 * </ul>
 *
 * <p>Water tiles create natural barriers on the map, encouraging strategic
 * infrastructure planning. Bridges (Issue #5) or other crossing methods (FR-03)
 * may allow construction and traversal on water tiles in future implementations.
 *
 * <p>In the game world, water tiles represent rivers, lakes, and other bodies
 * of water that must be navigated around or, with special infrastructure, crossed.</p>
 *
 * @author Member 2
 * @since Milestone 2
 * @see Tile
 * @see TerrainTile
 * @see TileType
 * @see FR-01 Different terrain types
 * @see FR-03 Prevention of road building on forbidden terrain
 */
public class WaterTile extends TerrainTile {
    /** Construction cost modifier for water (0.0 = not buildable). */
    private static final double CONSTRUCTION_MODIFIER = 0.0;

    /** Vehicle speed modifier for water (0.0 = not traversable). */
    private static final double SPEED_MODIFIER = 0.0;

    /** Whether this water tile is part of a river (true) or lake (false). */
    private boolean isRiver = false;

    /**
     * Creates a water tile at the given coordinates.
     *
     * @param x the tile x-coordinate on the map
     * @param y the tile y-coordinate on the map
     */
    public WaterTile(int x, int y) {
        super(x, y, TileType.WATER);
        this.isRiver = false;
    }

    /**
     * Returns whether this water tile is a river.
     *
     * @return {@code true} if river, {@code false} if lake
     */
    public boolean isRiver() {
        return isRiver;
    }

    /**
     * Sets whether this water tile is a river.
     *
     * @param isRiver {@code true} for river, {@code false} for lake
     */
    public void setIsRiver(boolean isRiver) {
        this.isRiver = isRiver;
    }

    /**
     * Sets whether this water tile is part of a river.
     * 
     * @param isRiver true if this is a river tile, false if it's a lake tile
     */
    public void setIsRiver(boolean isRiver) {
        this.isRiver = isRiver;
    }

    /**
     * Gets whether this water tile is part of a river.
     * 
     * @return true if this is a river tile, false if it's a lake tile
     */
    public boolean isRiver() {
        return isRiver;
    }

    /**
     * Water tiles are not buildable.
     *
     * <p>Roads, stops, garages, and other normal structures cannot be built on
     * water terrain. Special structures like bridges (Issue #5) may allow
     * construction on top of water in future releases.</p>
     *
     * @return always {@code false}
     * @see FR-03
     */
    @Override
    public boolean isBuildable() {
        return false;
    }

    /**
     * Water tiles are not traversable.
     *
     * <p>Vehicles cannot move through water terrain without special crossing
     * infrastructure such as bridges. Water tiles act as natural barriers that
     * split the map into distinct regions requiring strategic planning to
     * overcome.</p>
     *
     * @return always {@code false}
     * @see FR-03
     */
    @Override
    public boolean isTraversable() {
        return false;
    }

    /**
     * Water terrain does not allow construction.
     *
     * <p>The construction cost modifier is 0.0, indicating that construction is
     * not permitted on water tiles under normal circumstances. If bridges or
     * other special structures are implemented, they would override this behavior.</p>
     *
     * @return always {@code 0.0} (construction not allowed)
     */
    @Override
    public double getConstructionCostModifier() {
        return CONSTRUCTION_MODIFIER;
    }

    /**
     * Water terrain does not allow traversal.
     *
     * <p>The speed modifier is 0.0, indicating that vehicles cannot move through
     * water tiles. This acts as an impassable barrier until crossing infrastructure
     * is built.</p>
     *
     * @return always {@code 0.0} (traversal not allowed)
     */
    @Override
    public double getSpeedModifier() {
        return SPEED_MODIFIER;
    }
}
