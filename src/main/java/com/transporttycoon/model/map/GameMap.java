package com.transporttycoon.model.map;

import com.transporttycoon.model.tile.Tile;

/**
 * Represents the game's tile-based map.
 *
 * <p>The map stores tile references in a two-dimensional array and provides
 * basic accessors for reading and updating map contents.</p>
 */
public class GameMap {
    private final int width;
    private final int height;
    private final Tile[][] tiles;

    /**
     * Creates a new empty map with the given dimensions.
     *
     * @param width the number of columns in the map
     * @param height the number of rows in the map
     * @throws IllegalArgumentException if width or height is not positive
     */
    public GameMap(int width, int height) {
        if (width <= 0) {
            throw new IllegalArgumentException("Width must be positive");
        }
        if (height <= 0) {
            throw new IllegalArgumentException("Height must be positive");
        }
        this.width = width;
        this.height = height;
        this.tiles = new Tile[height][width];
    }

    /**
     * Returns the map width in tiles.
     *
     * @return the map width
     */
    public int getWidth() {
        return width;
    }

    /**
     * Returns the map height in tiles.
     *
     * @return the map height
     */
    public int getHeight() {
        return height;
    }

    /**
     * Returns the tile stored at the given coordinates.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return the tile at the requested position, or {@code null} if none is set
     * @throws IndexOutOfBoundsException if the coordinates are outside the map
     */
    public Tile getTile(int x, int y) {
        validateCoordinates(x, y);
        return tiles[y][x];
    }

    /**
     * Stores a tile at the given coordinates.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @param tile the tile to store
     * @throws IndexOutOfBoundsException if the coordinates are outside the map
     * @throws IllegalArgumentException if the tile is not {@code null} and its
     *         coordinates do not match the target position
     */
    public void setTile(int x, int y, Tile tile) {
        validateCoordinates(x, y);
        if (tile != null && (tile.getX() != x || tile.getY() != y)) {
            throw new IllegalArgumentException("Tile coordinates must match the map position");
        }
        tiles[y][x] = tile;
    }

    /**
     * Checks whether the given coordinates are inside the map bounds.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} when the coordinates are inside the map, otherwise {@code false}
     */
    public boolean isInsideBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    private void validateCoordinates(int x, int y) {
        if (!isInsideBounds(x, y)) {
            throw new IndexOutOfBoundsException(
                    "Coordinates out of bounds: (" + x + ", " + y + ")");
        }
    }
}