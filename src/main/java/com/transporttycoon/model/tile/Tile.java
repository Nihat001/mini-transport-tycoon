package com.transporttycoon.model.tile;

/**
 * Base type for all map tiles.
 *
 * <p>This class currently only captures the tile position. Specific terrain and
 * infrastructure tiles can extend it in later tasks.</p>
 */
public abstract class Tile {
    private final int x;
    private final int y;

    /**
     * Creates a tile at the given map coordinates.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     */
    protected Tile(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Returns the tile x-coordinate.
     *
     * @return the x-coordinate
     */
    public int getX() {
        return x;
    }

    /**
     * Returns the tile y-coordinate.
     *
     * @return the y-coordinate
     */
    public int getY() {
        return y;
    }
}