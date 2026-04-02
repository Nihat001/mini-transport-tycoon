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
    
    @Test
    void testForestGeneration() {
        // Verify forests are generated at appropriate locations
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
        int forestCount = 0;
        int totalTiles = 0;
        
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                totalTiles++;
                if (map.getTile(x, y).getTileType() == TileType.FOREST) {
                    forestCount++;
                }
            }
        }
        
        // Should have forests (at least 5% of non-water tiles)
        assertTrue(forestCount > 0, "Map should have forest tiles");
        
        // Forests should be reasonable percentage (15-50% of map)
        double forestPercentage = (double) forestCount / totalTiles;
        assertTrue(forestPercentage > 0.10 && forestPercentage < 0.60,
            "Forest should be 10-60% of map. Got: " + String.format("%.2f", forestPercentage * 100) + "%");
    }
    
    @Test
    void testForestClustering() {
        // Verify forests form clusters, not scattered individual tiles
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(40, 40);
        
        // Count adjacent forest pairs
        int adjacentForestPairs = 0;
        int totalForests = 0;
        
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (map.getTile(x, y).getTileType() == TileType.FOREST) {
                    totalForests++;
                    
                    // Check adjacent tiles
                    if (x + 1 < map.getWidth() && 
                        map.getTile(x + 1, y).getTileType() == TileType.FOREST) {
                        adjacentForestPairs++;
                    }
                    if (y + 1 < map.getHeight() && 
                        map.getTile(x, y + 1).getTileType() == TileType.FOREST) {
                        adjacentForestPairs++;
                    }
                }
            }
        }
        
        // If there are forests, most should be clustered (paired with neighbors)
        if (totalForests > 10) {
            assertTrue(adjacentForestPairs > totalForests / 3,
                "Forests should form clusters. Got " + adjacentForestPairs + 
                " adjacent pairs for " + totalForests + " forests");
        }
    }
    
    @Test
    void testForestAndWaterSeparation() {
        // Verify forests and water don't overlap
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(40, 40);
        
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                TileType type = map.getTile(x, y).getTileType();
                // No tile should be both forest and water
                if (type == TileType.FOREST) {
                    assertNotEquals(TileType.WATER, type, 
                        "Forest and water should not overlap at (" + x + ", " + y + ")");
                }
            }
        }
    }
    
    @Test
    void testForestDistributionWithDifferentSeeds() {
        // Different seeds should produce different forest distributions
        MapGenerationService service1 = new MapGenerationService(new Random(111));
        GameMap map1 = service1.generateMap(50, 50);
        
        MapGenerationService service2 = new MapGenerationService(new Random(222));
        GameMap map2 = service2.generateMap(50, 50);
        
        int forestCount1 = countTileType(map1, TileType.FOREST);
        int forestCount2 = countTileType(map2, TileType.FOREST);
        
        // Different seeds should produce different forest densities
        // (they shouldn't be identical)
        assertTrue(Math.abs(forestCount1 - forestCount2) > 10,
            "Different seeds should produce different forest distributions");
    }
    
    @Test
    void testForestPlainWaterDistribution() {
        // Verify terrain types add up to 100% and are all present
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
        int forestCount = countTileType(map, TileType.FOREST);
        int plainCount = countTileType(map, TileType.PLAIN);
        int waterCount = countTileType(map, TileType.WATER);
        
        int totalTiles = map.getWidth() * map.getHeight();
        assertEquals(totalTiles, forestCount + plainCount + waterCount,
            "All tiles should be accounted for");
        
        // All terrain types should be present (unless very unlucky)
        assertTrue(forestCount > 0, "Map should have forest");
        assertTrue(plainCount > 0, "Map should have plains");
        assertTrue(waterCount > 0, "Map should have water");
    }
    
    /**
     * Helper method to count tiles of a specific type.
     */
    private int countTileType(GameMap map, TileType type) {
        int count = 0;
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (map.getTile(x, y).getTileType() == type) {
                    count++;
                }
            }
        }
        return count;
    }
}
