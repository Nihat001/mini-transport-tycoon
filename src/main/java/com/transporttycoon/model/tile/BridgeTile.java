package com.transporttycoon.model.tile;

/**
 * Represents a bridge crossing over water terrain on the map.
 *
 * <p>Bridges are special infrastructure built on water tiles to allow passage. They have:
 * <ul>
 *   <li>Buildable - bridges CAN be constructed on water tiles (unlike plain water)</li>
 *   <li>Traversable - vehicles CAN cross bridges (unlike plain water)</li>
 *   <li>Increased construction cost (2.0x multiplier) due to complexity of bridge engineering</li>
 *   <li>Normal vehicle speed (1.0x multiplier) - bridges are stable and efficient crossings</li>
 * </ul>
 *
 * <p>Bridges are the primary solution to water obstacles, allowing players to create
 * transportation networks across rivers and lakes. They are more expensive than regular
 * roads due to their engineering complexity, but they provide the only way to traverse
 * water terrain in the game.
 *
 * <p>Bridges are created by placing them on WaterTile locations. Once a bridge is built,
 * the water tile becomes a bridge tile and is treated as buildable and traversable terrain.
 *
 * <p>In the game world, bridges represent physical structures like wooden bridges, stone
 * bridges, or modern engineering crossings that span water obstacles.</p>
 *
 * @author Member 2
 * @since Milestone 2
 * @see Tile
 * @see TerrainTile
 * @see WaterTile
 * @see TileType
 * @see FR-03 Special structures may allow roads over forbidden terrain (e.g. bridges over water)
 */
public class BridgeTile extends TerrainTile {
    /** Construction cost multiplier for bridges (2.0x = 100% more expensive than plain roads). */
    private static final double CONSTRUCTION_MODIFIER = 2.0;

    /** Vehicle speed multiplier for bridges (1.0x = normal speed). */
    private static final double SPEED_MODIFIER = 1.0;

    /**
     * Creates a bridge tile at the given coordinates.
     *
     * <p>A bridge tile represents a completed bridge crossing over water. The bridge is
     * built on a water tile location, making that location both buildable and traversable.</p>
     *
     * @param x the tile x-coordinate on the map
     * @param y the tile y-coordinate on the map
     */
    public BridgeTile(int x, int y) {
        super(x, y, TileType.BRIDGE);
    }

    /**
     * Bridge tiles are buildable.
     *
     * <p>Roads and other structures can be built on bridges, allowing players to place
     * roads on top of or adjacent to bridges to integrate them into the transportation
     * network.</p>
     *
     * @return always {@code true}
     */
    @Override
    public boolean isBuildable() {
        return true;
    }

    /**
     * Bridge tiles are traversable.
     *
     * <p>Vehicles can move across bridges, enabling passage over water obstacles. This is
     * the primary purpose of bridges - to provide a safe, stable crossing for vehicles.</p>
     *
     * @return always {@code true}
     */
    @Override
    public boolean isTraversable() {
        return true;
    }

    /**
     * Bridge terrain incurs significant construction costs.
     *
     * <p>Building bridges is complex and expensive work, costing twice as much as building
     * roads on plain terrain. This reflects the engineering challenge and resources required
     * to span water obstacles while maintaining structural integrity for vehicle passage.</p>
     *
     * @return always {@code 2.0} (100% more expensive than base cost)
     */
    @Override
    public double getConstructionCostModifier() {
        return CONSTRUCTION_MODIFIER;
    }

    /**
     * Bridge terrain allows normal vehicle speed.
     *
     * <p>Bridges are engineered to provide safe, stable crossing at normal speeds. Vehicles
     * do not need to slow down when crossing a bridge, unlike terrain with obstacles or
     * difficult conditions.</p>
     *
     * @return always {@code 1.0} (vehicles travel at normal speed)
     */
    @Override
    public double getSpeedModifier() {
        return SPEED_MODIFIER;
    }
}
