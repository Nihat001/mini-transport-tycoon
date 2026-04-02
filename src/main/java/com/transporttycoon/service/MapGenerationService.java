package com.transporttycoon.service;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.tile.ForestTile;
import com.transporttycoon.model.tile.PlainTile;
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.model.tile.WaterTile;

import java.util.Random;

/**
 * Generates a simple random terrain map for new games.
 */
public class MapGenerationService {
    private final Random random;

    /**
     * Creates a map generator with a random seed.
     */
    public MapGenerationService() {
        this(new Random());
    }

    /**
     * Creates a map generator with a custom random instance.
     *
     * @param random random source used for terrain generation
     */
    public MapGenerationService(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("Random cannot be null");
        }
        this.random = random;
    }

    /**
     * Generates a map with plain, forest, and water terrain distribution.
     *
     * @param width map width in tiles
     * @param height map height in tiles
     * @return generated game map
     */
    public GameMap generateMap(int width, int height) {
        GameMap map = new GameMap(width, height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                map.setTile(x, y, createTerrainTile(x, y));
            }
        }
        return map;
    }

    private Tile createTerrainTile(int x, int y) {
        double roll = random.nextDouble();
        if (roll < 0.12) {
            return new WaterTile(x, y);
        }
        if (roll < 0.32) {
            return new ForestTile(x, y);
        }
        return new PlainTile(x, y);
    }
}
