package com.transporttycoon.model.tile;

/**
 * Abstract base class for terrain tiles.
 *
 * <p>TerrainTile provides a foundation for concrete terrain implementations like plain,
 * forest, and water tiles. It handles common terrain-related properties that are
 * shared across different terrain types.</p>
 *
 * <p>This class is part of the tile hierarchy:
 * <pre>
 * Tile (abstract)
 *  ├── TerrainTile (abstract)
 *  │    ├── PlainTile (concrete)
 *  │    ├── ForestTile (concrete)
 *  │    └── WaterTile (concrete)
 *  └── [Future: StructureTile, RoadTile, etc.]
 * </pre>
 *
 * @author Member 2
 * @since Milestone 2
 * @see Tile
 * @see TileType
 */
public abstract class TerrainTile extends Tile {
    private final TileType tileType;

    /**
     * Creates a terrain tile at the given coordinates with the specified terrain type.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @param tileType the terrain type of this tile
     * @throws IllegalArgumentException if tileType is null
     */
    protected TerrainTile(int x, int y, TileType tileType) {
        super(x, y);
        if (tileType == null) {
            throw new IllegalArgumentException("Tile type cannot be null");
        }
        this.tileType = tileType;
    }

    /**
     * Returns the terrain type of this tile.
     *
     * @return the terrain type
     */
    @Override
    public TileType getTileType() {
        return tileType;
    }
}
