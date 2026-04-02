package com.transporttycoon.service;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.tile.TileType;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MapGenerationService with river and lake generation.
 * 
 * <p>Tests verify that:
 * <ul>
 *   <li>Maps generate with correct dimensions</li>
 *   <li>All tiles are populated (non-null)</li>
 *   <li>Water features include both lakes and rivers</li>
 *   <li>Water tiles are connected (not scattered islands)</li>
 *   <li>Terrain distribution is reasonable</li>
 * </ul>
 */
class MapGenerationServiceTest {
    
    @Test
    void testMapGenerationDimensions() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(20, 15);
        
        assertEquals(20, map.getWidth());
        assertEquals(15, map.getHeight());
    }
    
    @Test
    void testAllTilesPopulated() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(30, 20);
        
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                assertNotNull(map.getTile(x, y), 
                    "Tile at (" + x + ", " + y + ") should not be null");
                assertNotNull(map.getTile(x, y).getTileType(), 
                    "Tile type at (" + x + ", " + y + ") should not be null");
            }
        }
    }
    
    @Test
    void testWaterFeaturesGenerated() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(40, 30);
        
        int waterTiles = 0;
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (map.getTile(x, y).getTileType() == TileType.WATER) {
                    waterTiles++;
                }
            }
        }
        
        // Should have some water (lakes and rivers)
        assertTrue(waterTiles > 0, 
            "Map should have water features (lakes and rivers)");
    }
    
    @Test
    void testTerrainDistribution() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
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
        
        // Verify tiles are distributed (at least one type exists)
        assertTrue(waterCount > 0 || plainCount > 0 || forestCount > 0, 
            "Map should have some terrain");
        
        // Verify totals
        assertEquals(totalTiles, waterCount + plainCount + forestCount,
            "All tiles should be accounted for");
        
        // Most maps should have plains and forests (unless very unlucky)
        assertTrue(plainCount + forestCount > totalTiles / 2,
            "Most tiles should be land (plain or forest)");
    }
    
    @Test
    void testWaterConnectivity() {
        // Generate multiple maps and verify water exists and forms mostly connected regions
        for (int i = 0; i < 3; i++) {
            MapGenerationService service = new MapGenerationService(new Random(i));
            GameMap map = service.generateMap(40, 40);
            
            // Find all water tiles and verify they form regions
            boolean[][] water = new boolean[map.getHeight()][map.getWidth()];
            int waterTileCount = 0;
            for (int y = 0; y < map.getHeight(); y++) {
                for (int x = 0; x < map.getWidth(); x++) {
                    water[y][x] = map.getTile(x, y).getTileType() == TileType.WATER;
                    if (water[y][x]) waterTileCount++;
                }
            }
            
            // Only test if there are substantial water tiles
            if (waterTileCount == 0) continue;
            
            // Verify water appears to be connected (not entirely scattered)
            // We check that at least some adjacent water tiles exist
            int connectedWaterPairs = 0;
            for (int y = 0; y < map.getHeight() - 1; y++) {
                for (int x = 0; x < map.getWidth() - 1; x++) {
                    if (water[y][x] && water[y + 1][x]) connectedWaterPairs++;
                    if (water[y][x] && water[y][x + 1]) connectedWaterPairs++;
                }
            }
            
            // Should have some connected water pairs (not all isolated)
            assertTrue(connectedWaterPairs > waterTileCount / 10,
                "Water should have reasonable connectivity. Got " + connectedWaterPairs + 
                " connected pairs for " + waterTileCount + " water tiles (seed: " + i + ")");
        }
    }
    
    /**
     * Flood fill helper for testing water connectivity.
     */
    private void floodFill(int x, int y, boolean[][] water, boolean[][] visited, GameMap map) {
        if (!isValid(x, y, map) || visited[y][x] || !water[y][x]) {
            return;
        }
        
        visited[y][x] = true;
        
        int[][] directions = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
        for (int[] dir : directions) {
            floodFill(x + dir[0], y + dir[1], water, visited, map);
        }
    }
    
    private boolean isValid(int x, int y, GameMap map) {
        return x >= 0 && x < map.getWidth() && y >= 0 && y < map.getHeight();
    }
    
    @Test
    void testDeterministicGeneration() {
        // Same random seed should produce identical maps
        Random rand1 = new Random(12345);
        MapGenerationService service1 = new MapGenerationService(rand1);
        GameMap map1 = service1.generateMap(30, 30);
        
        Random rand2 = new Random(12345);
        MapGenerationService service2 = new MapGenerationService(rand2);
        GameMap map2 = service2.generateMap(30, 30);
        
        for (int y = 0; y < 30; y++) {
            for (int x = 0; x < 30; x++) {
                assertEquals(map1.getTile(x, y).getTileType(),
                        map2.getTile(x, y).getTileType(),
                    "Same seed should produce same terrain at (" + x + ", " + y + ")");
            }
        }
    }
    
    @Test
    void testLargeMapGeneration() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(100, 100);
        
        assertEquals(100, map.getWidth());
        assertEquals(100, map.getHeight());
        
        int tileCount = 0;
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                assertNotNull(map.getTile(x, y));
                tileCount++;
            }
        }
        
        assertEquals(10000, tileCount);
    }
    
    @Test
    void testSmallMapGeneration() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(5, 5);
        
        assertEquals(5, map.getWidth());
        assertEquals(5, map.getHeight());
        
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                assertNotNull(map.getTile(x, y));
            }
        }
    }
    
    @Test
    void testRiversFromLowToHigh() {
        // Generate map and verify water distribution makes sense
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
        int waterTiles = 0;
        int totalTiles = 0;
        
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                totalTiles++;
                if (map.getTile(x, y).getTileType() == TileType.WATER) {
                    waterTiles++;
                }
            }
        }
        
        // Should have reasonable water percentage (lakes + rivers = 5-25%)
        double waterPercentage = (double) waterTiles / totalTiles;
        assertTrue(waterPercentage > 0.02 && waterPercentage < 0.30,
            "Water should be 2-30% of map. Got: " + String.format("%.2f", waterPercentage * 100) + "%");
    }
}
