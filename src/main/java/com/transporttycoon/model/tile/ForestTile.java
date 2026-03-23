package com.transporttycoon.model.tile;

/**
 * Represents forest terrain on the map.
 *
 * <p>Forest tiles are natural terrain with gameplay implications. They have:
 * <ul>
 *   <li>Buildable - roads and structures can be built, but at higher cost</li>
 *   <li>Traversable - vehicles can move through, but at reduced speed</li>
 *   <li>Increased construction cost (1.5x multiplier) due to clearing trees</li>
 *   <li>Reduced vehicle speed (0.7x multiplier) due to rougher terrain</li>
 * </ul>
 *
 * <p>Forests add strategic depth to the game by creating cost trade-offs.
 * Building through forests is more expensive and slower, encouraging players to
 * plan routes that balance efficiency with cost-effectiveness.
 *
 * <p>In the game world, forests represent dense woodland areas that can be
 * traversed but are more challenging to develop and navigate compared to plains.</p>
 *
 * @author Member 2
 * @since Milestone 2
 * @see Tile
 * @see TerrainTile
 * @see TileType
 * @see FR-01 Different terrain types with gameplay impacts
 */
public class ForestTile extends TerrainTile {
    /** Construction cost multiplier for forest (1.5x = 50% more expensive). */
    private static final double CONSTRUCTION_MODIFIER = 1.5;

    /** Vehicle speed multiplier for forest (0.7x = 30% slower). */
    private static final double SPEED_MODIFIER = 0.7;

    /**
     * Creates a forest tile at the given coordinates.
     *
     * @param x the tile x-coordinate on the map
     * @param y the tile y-coordinate on the map
     */
    public ForestTile(int x, int y) {
        super(x, y, TileType.FOREST);
    }

    /**
     * Forest tiles are buildable.
     *
     * <p>While roads and structures can be built on forest terrain, the player must
     * pay the increased construction cost to clear the trees and establish
     * infrastructure.</p>
     *
     * @return always {@code true}
     */
    @Override
    public boolean isBuildable() {
        return true;
    }

    /**
     * Forest tiles are traversable.
     *
     * <p>Vehicles can move through forest terrain, but travel more slowly due to
     * the rougher ground conditions and potential obstacles. The speed is reduced
     * to 70% of normal.</p>
     *
     * @return always {@code true}
     */
    @Override
    public boolean isTraversable() {
        return true;
    }

    /**
     * Forest terrain incurs increased construction costs.
     *
     * <p>Building roads, stops, garages, and other structures on forest terrain
     * is 50% more expensive than on plains due to the need to clear trees and
     * handle the difficult terrain.</p>
     *
     * @return always {@code 1.5} (50% more expensive than base cost)
     */
    @Override
    public double getConstructionCostModifier() {
        return CONSTRUCTION_MODIFIER;
    }

    /**
     * Forest terrain reduces vehicle speed.
     *
     * <p>Vehicles move slower through forest terrain, traveling at 70% of their
     * normal speed. This reflects the challenging conditions of moving through
     * woodlands and the need to navigate carefully.</p>
     *
     * @return always {@code 0.7} (vehicles travel 30% slower)
     */
    @Override
    public double getSpeedModifier() {
        return SPEED_MODIFIER;
    }
}
