package com.transporttycoon.engine;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.model.tile.TileType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the MapGenerator class.
 * 
 * <p>Tests verify that:
 * <ul>
 *   <li>Maps generate with correct dimensions</li>
 *   <li>All tiles are populated (non-null)</li>
 *   <li>Terrain types are distributed correctly</li>
 *   <li>Deterministic generation works with seeds</li>
 * </ul>
 */
class MapGeneratorTest {
    
    @Test
    void testMapGenerationDimensions() {
        MapGenerator generator = new MapGenerator(42);
        GameMap map = generator.generateMap(20, 15);
        
        assertEquals(20, map.getWidth());
        assertEquals(15, map.getHeight());
    }
    
    @Test
    void testAllTilesPopulated() {
        MapGenerator generator = new MapGenerator(42);
        GameMap map = generator.generateMap(20, 15);
        
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Tile tile = map.getTile(x, y);
                assertNotNull(tile, "Tile at (" + x + ", " + y + ") should not be null");
                assertNotNull(tile.getTileType(), "Tile type should not be null");
            }
        }
    }
    
    @Test
    void testTerrainTypeDistribution() {
        MapGenerator generator = new MapGenerator(42);
        GameMap map = generator.generateMap(20, 15);
        
        int waterCount = 0;
        int plainCount = 0;
        int forestCount = 0;
        
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                TileType type = map.getTile(x, y).getTileType();
                
                switch (type) {
                    case WATER -> waterCount++;
                    case PLAIN -> plainCount++;
                    case FOREST -> forestCount++;
                    default -> {}
                }
            }
        }
        
        int totalTiles = map.getWidth() * map.getHeight();
        
        // Verify that we have a reasonable mix of terrain types
        // (not all one type, but distributed according to thresholds)
        assertTrue(waterCount > 0, "Map should have some water tiles");
        assertTrue(plainCount > 0, "Map should have some plain tiles");
        assertTrue(forestCount > 0, "Map should have some forest tiles");
        
        // Verify totals match
        assertEquals(totalTiles, waterCount + plainCount + forestCount);
    }
    
    @Test
    void testDeterministicGeneration() {
        // Two generators with same seed should produce identical maps
        MapGenerator generator1 = new MapGenerator(12345);
        GameMap map1 = generator1.generateMap(10, 10);
        
        MapGenerator generator2 = new MapGenerator(12345);
        GameMap map2 = generator2.generateMap(10, 10);
        
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                TileType type1 = map1.getTile(x, y).getTileType();
                TileType type2 = map2.getTile(x, y).getTileType();
                assertEquals(type1, type2, 
                    "Same seed should produce same tile at (" + x + ", " + y + ")");
            }
        }
    }
    
    @Test
    void testDifferentSeedsProduceDifferentMaps() {
        // Test with larger map to ensure different seeds produce different results
        MapGenerator generator1 = new MapGenerator(111);
        GameMap map1 = generator1.generateMap(50, 50);
        
        MapGenerator generator2 = new MapGenerator(222);
        GameMap map2 = generator2.generateMap(50, 50);
        
        // Count different tiles between the two maps
        int differences = 0;
        for (int y = 0; y < map1.getHeight(); y++) {
            for (int x = 0; x < map1.getWidth(); x++) {
                if (!map1.getTile(x, y).getTileType()
                        .equals(map2.getTile(x, y).getTileType())) {
                    differences++;
                }
            }
        }
        
        // With different seeds on a 50x50 map, we should have many differences
        // (at least 1% of tiles different, i.e., 25 tiles)
        assertTrue(differences > 100, 
            "Different seeds should produce significantly different maps. Only " + 
            differences + " differences found.");
    }
    
    @Test
    void testLargeMapGeneration() {
        // Test with larger dimensions
        MapGenerator generator = new MapGenerator(999);
        GameMap map = generator.generateMap(100, 100);
        
        assertEquals(100, map.getWidth());
        assertEquals(100, map.getHeight());
        
        // Verify all tiles are populated
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                assertNotNull(map.getTile(x, y));
            }
        }
    }
    
    @Test
    void testSmallMapGeneration() {
        // Test with small dimensions
        MapGenerator generator = new MapGenerator(555);
        GameMap map = generator.generateMap(5, 5);
        
        assertEquals(5, map.getWidth());
        assertEquals(5, map.getHeight());
        
        // Verify all tiles are populated
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                assertNotNull(map.getTile(x, y));
            }
        }
    }
}
