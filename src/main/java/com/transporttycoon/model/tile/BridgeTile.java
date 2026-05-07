package com.transporttycoon.model.tile;

import com.transporttycoon.model.road.BridgeType;

/**
 * Represents a bridge crossing over water terrain on the map.
 *
 * <p>Bridges are special infrastructure built on water tiles to allow passage. They have:
 * <ul>
 *   <li>Buildable - bridges CAN be constructed on water tiles (unlike plain water)</li>
 *   <li>Traversable - vehicles CAN cross bridges (unlike plain water)</li>
 *   <li>Increased construction cost (2.0x multiplier) due to complexity of bridge engineering</li>
 *   <li>Variable vehicle speed depending on bridge type</li>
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

    /** The type of bridge (affects speed and cost). */
    private BridgeType bridgeType;

    /** The original water tile this bridge was built on (for restoration when demolished). */
    private WaterTile originalWaterTile;

    /** The span length of the bridge segment this tile belongs to (in tiles). */
    private int spanLength;

    /**
     * Creates a bridge tile at the given coordinates with default stone bridge type.
     *
     * <p>A bridge tile represents a completed bridge crossing over water. The bridge is
     * built on a water tile location, making that location both buildable and traversable.</p>
     *
     * @param x the tile x-coordinate on the map
     * @param y the tile y-coordinate on the map
     */
    public BridgeTile(int x, int y) {
        this(x, y, BridgeType.STONE, null, 1);
    }

    /**
     * Creates a bridge tile at the given coordinates with a specific bridge type.
     *
     * <p>A bridge tile represents a completed bridge crossing over water. The bridge type
     * determines the speed multiplier and cost for the bridge.</p>
     *
     * @param x the tile x-coordinate on the map
     * @param y the tile y-coordinate on the map
     * @param bridgeType the type of bridge (affects speed and cost)
     */
    public BridgeTile(int x, int y, BridgeType bridgeType) {
        this(x, y, bridgeType, null, 1);
    }

    /**
     * Creates a bridge tile at the given coordinates with a specific bridge type and original water tile.
     *
     * <p>A bridge tile represents a completed bridge crossing over water. The original water tile
     * is stored to allow restoration if the bridge is demolished.</p>
     *
     * @param x the tile x-coordinate on the map
     * @param y the tile y-coordinate on the map
     * @param bridgeType the type of bridge (affects speed and cost)
     * @param originalWaterTile the original water tile this bridge was built on (can be null)
     */
    public BridgeTile(int x, int y, BridgeType bridgeType, WaterTile originalWaterTile) {
        this(x, y, bridgeType, originalWaterTile, 1);
    }

    /**
     * Creates a bridge tile at the given coordinates with a specific bridge type, original water tile, and span length.
     *
     * <p>A bridge tile represents a completed bridge crossing over water. The span length indicates
     * how many consecutive tiles this bridge segment spans.</p>
     *
     * @param x the tile x-coordinate on the map
     * @param y the tile y-coordinate on the map
     * @param bridgeType the type of bridge (affects speed and cost)
     * @param originalWaterTile the original water tile this bridge was built on (can be null)
     * @param spanLength the number of tiles this bridge segment spans (must be >= 1)
     * @throws IllegalArgumentException if spanLength is less than 1
     */
    public BridgeTile(int x, int y, BridgeType bridgeType, WaterTile originalWaterTile, int spanLength) {
        super(x, y, TileType.BRIDGE);
        if (bridgeType == null) {
            throw new IllegalArgumentException("BridgeType cannot be null");
        }
        if (spanLength < 1) {
            throw new IllegalArgumentException("spanLength must be >= 1");
        }
        this.bridgeType = bridgeType;
        this.originalWaterTile = originalWaterTile;
        this.spanLength = spanLength;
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
     * Bridge terrain allows speed determined by the bridge type.
     *
     * <p>Different bridge types have different speed characteristics:
     * <ul>
     *   <li>Wooden bridges (0.9x) - slower due to material fragility</li>
     *   <li>Stone bridges (1.0x) - normal speed, stable construction</li>
     *   <li>Steel bridges (1.1x) - faster, engineered for efficiency</li>
     * </ul>
     *
     * @return speed multiplier based on bridge type
     */
    @Override
    public double getSpeedModifier() {
        return bridgeType.getSpeedMultiplier();
    }

    /**
     * Get the bridge type of this bridge.
     *
     * @return the bridge type
     */
    public BridgeType getBridgeType() {
        return bridgeType;
    }

    /**
     * Get the original water tile this bridge was built on.
     *
     * <p>Used for restoring the original water tile when the bridge is demolished.</p>
     *
     * @return the original water tile, or null if not stored
     */
    public WaterTile getOriginalWaterTile() {
        return originalWaterTile;
    }

    /**
     * Set the original water tile for this bridge.
     *
     * <p>Called when building a bridge to preserve the water tile for later restoration.</p>
     *
     * @param waterTile the original water tile (can be null)
     */
    public void setOriginalWaterTile(WaterTile waterTile) {
        this.originalWaterTile = waterTile;
    }

    /**
     * Get the span length of this bridge segment.
     *
     * <p>The span length represents the number of consecutive tiles this bridge segment spans.
     * For example, a bridge crossing a 3-tile wide river would have a span length of 3.</p>
     *
     * @return the span length in tiles (>= 1)
     */
    public int getSpanLength() {
        return spanLength;
    }

    /**
     * Set the span length of this bridge segment.
     *
     * <p>This should be called when creating or upgrading bridges to track the total segment length.</p>
     *
     * @param spanLength the new span length (must be >= 1)
     * @throws IllegalArgumentException if spanLength is less than 1
     */
    public void setSpanLength(int spanLength) {
        if (spanLength < 1) {
            throw new IllegalArgumentException("spanLength must be >= 1");
        }
        this.spanLength = spanLength;
    }
}
