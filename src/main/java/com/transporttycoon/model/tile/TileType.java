package com.transporttycoon.model.tile;

/**
 * Enumeration of all possible terrain types on the game map.
 *
 * <p>Each terrain type has different properties affecting buildability, traversability,
 * and vehicle movement. Terrain types include natural features (plain, forest, water)
 * that form the base landscape of the game world.</p>
 *
 * @author Member 2
 */
public enum TileType {
    /**
     * Plain terrain - basic buildable and traversable tile.
     */
    PLAIN,

    /**
     * Forest terrain - buildable with modifiers, may affect construction cost and speed.
     */
    FOREST,

    /**
     * Water terrain - rivers and lakes, generally not buildable without special structures (bridges).
     */
    WATER,

    /**
     * Bridge terrain - special crossing structure built on water tiles to allow passage.
     */
    BRIDGE
}
