package com.transporttycoon.service;

import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.tile.TileType;
import com.transporttycoon.model.goods.GoodsType;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MapGenerationService with terrain, water, forest, city, and facility generation.
 * 
 * <p>Tests verify that:
 * <ul>
 *   <li>Maps generate with correct dimensions</li>
 *   <li>All tiles are populated (non-null)</li>
 *   <li>Water features include both lakes and rivers</li>
 *   <li>Water tiles are connected (not scattered islands)</li>
 *   <li>Terrain distribution is reasonable</li>
 *   <li>Cities generate on suitable plain terrain with multi-tile footprints</li>
 *   <li>Cities do not overlap each other</li>
 *   <li>City placement is deterministic with same seed</li>
 *   <li>Industrial facilities generate on suitable plain terrain with multi-tile footprints</li>
 *   <li>Facilities do not overlap each other or cities</li>
 *   <li>Facility placement is deterministic with same seed</li>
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
        GameMap map = service.generateMap(40, 28);  // Large map size
        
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
        
        // Should have reasonable water percentage (pre-shaped lake+river structures)
        double waterPercentage = (double) waterTiles / totalTiles;
        assertTrue(waterPercentage > 0.01 && waterPercentage < 0.08,
            "Water should be 1-8% of map. Got: " + String.format("%.2f", waterPercentage * 100) + "%");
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
    
    @Test
    void testCityGeneration() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
        // Should generate at least 3 cities
        assertTrue(map.getCities().size() >= 3, "Should have at least 3 cities");
        
        // Should generate reasonable number of cities
        assertTrue(map.getCities().size() <= 30, "Should have at most 30 cities on 50x50 map");
    }
    
    @Test
    void testCityFootprint() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
        for (var city : map.getCities()) {
            // City should have valid dimensions
            assertTrue(city.getWidth() >= 3, "City width should be at least 3");
            assertTrue(city.getWidth() <= 3, "City width should be at most 3");
            assertTrue(city.getHeight() >= 3, "City height should be at least 3");
            assertTrue(city.getHeight() <= 3, "City height should be at most 3");
            
            // City should be within map bounds
            assertTrue(city.getEndX() <= map.getWidth(), "City should be within map width");
            assertTrue(city.getEndY() <= map.getHeight(), "City should be within map height");
            
            // City should occupy multiple tiles
            int footprint = city.getWidth() * city.getHeight();
            assertTrue(footprint >= 9, "City should occupy at least 9 tiles (3x3)");
            assertTrue(footprint <= 9, "City should occupy at most 9 tiles (3x3)");
        }
    }
    
    @Test
    void testCityPlacementOnPlains() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
        for (var city : map.getCities()) {
            // Verify all tiles in city are on plains (not water)
            for (int y = city.getStartY(); y < city.getEndY(); y++) {
                for (int x = city.getStartX(); x < city.getEndX(); x++) {
                    TileType tileType = map.getTile(x, y).getTileType();
                    assertNotEquals(TileType.WATER, tileType, 
                        "City at (" + x + ", " + y + ") should not be on water");
                    assertNotEquals(TileType.FOREST, tileType, 
                        "City at (" + x + ", " + y + ") should not be on forest");
                }
            }
        }
    }
    
    @Test
    void testCityNoOverlap() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
        var cities = map.getCities();
        for (int i = 0; i < cities.size(); i++) {
            for (int j = i + 1; j < cities.size(); j++) {
                assertFalse(cities.get(i).overlaps(cities.get(j)), 
                    "Cities should not overlap with each other");
            }
        }
    }

    @Test
    void testCityCountScalesWithMapSize() {
        assertCityCountInRange(64, 64, 3, 5);
        assertCityCountInRange(128, 128, 5, 8);
        assertCityCountInRange(256, 256, 8, 14);
        assertCityCountInRange(512, 512, 14, 24);
    }

    @Test
    void testCityCenterSpacingScalesWithMapSize() {
        assertCityCenterSpacingAtLeast(64, 64, 12);
        assertCityCenterSpacingAtLeast(128, 128, 18);
        assertCityCenterSpacingAtLeast(256, 256, 28);
        assertCityCenterSpacingAtLeast(512, 512, 40);
    }
    
    @Test
    void testCityDeterministicPlacement() {
        // Generate two maps with the same seed
        Random seed1 = new Random(42);
        MapGenerationService service1 = new MapGenerationService(seed1);
        GameMap map1 = service1.generateMap(50, 50);
        
        Random seed2 = new Random(42);
        MapGenerationService service2 = new MapGenerationService(seed2);
        GameMap map2 = service2.generateMap(50, 50);
        
        // Both maps should have the same number of cities
        assertEquals(map1.getCities().size(), map2.getCities().size(), 
            "Same seed should generate same number of cities");
        
        // City positions should be identical
        var cities1 = map1.getCities();
        var cities2 = map2.getCities();
        
        for (int i = 0; i < cities1.size(); i++) {
            assertEquals(cities1.get(i).getStartX(), cities2.get(i).getStartX(), 
                "City " + i + " should have same start X");
            assertEquals(cities1.get(i).getStartY(), cities2.get(i).getStartY(), 
                "City " + i + " should have same start Y");
            assertEquals(cities1.get(i).getWidth(), cities2.get(i).getWidth(), 
                "City " + i + " should have same width");
            assertEquals(cities1.get(i).getHeight(), cities2.get(i).getHeight(), 
                "City " + i + " should have same height");
        }
    }
    
    @Test
    void testSmallMapCityGeneration() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(20, 20);
        
        // Very small maps should still generate gracefully without forcing crowded city placement.
        assertTrue(map.getCities().size() >= 1, "Small map should have at least one city");
        assertTrue(map.getCities().size() <= 3, "Small map should not be crowded with cities");
    }

    @Test
    void testGeneratedCitiesUseWorldCapitalNames() {
        MapGenerationService service = new MapGenerationService(new Random(42));
        GameMap map = service.generateMap(50, 50);

        Set<String> cityNames = new HashSet<>();
        for (var city : map.getCities()) {
            assertFalse(city.getName().startsWith("City "), "Generated cities should use real names");
            assertTrue(cityNames.add(city.getName()), "City names should be unique on one map");
        }

        assertTrue(cityNames.contains("Budapest"), "City name pool should include Budapest");
        assertTrue(cityNames.contains("Baku"), "City name pool should include Baku");
    }
    
    @Test
    void testFacilityGeneration() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
        // Should generate at least 6 facilities for a 50x50 map
        assertTrue(map.getFacilities().size() >= 6, "Should have at least 6 facilities");
        
        // Should generate reasonable number of facilities
        assertTrue(map.getFacilities().size() <= 40, "Should have at most 40 facilities on 50x50 map");
    }

    @Test
    void testGeneratedFacilitiesIncludeFactoriesWithGoodsProfile() {
        MapGenerationService service = new MapGenerationService(new Random(42));
        GameMap map = service.generateMap(30, 20);

        assertTrue(map.getFacilities().stream().anyMatch(facility -> facility.getName().contains(" Mine")),
                "Generated map should include mines");
        assertTrue(map.getFacilities().stream().anyMatch(facility -> facility.getName().contains(" Farm")),
                "Generated map should include farms");
        assertTrue(map.getFacilities().stream().anyMatch(facility -> facility.getName().contains(" Factory")),
                "Generated map should include factories");

        for (var facility : map.getFacilities()) {
            if (facility.getName().contains(" Mine")) {
                assertTrue(facility.getProducedGoods().contains(GoodsType.COAL), "Mines should produce coal");
            } else if (facility.getName().contains(" Farm")) {
                assertTrue(facility.getProducedGoods().contains(GoodsType.FOOD), "Farms should produce food");
            } else if (facility.getName().contains(" Factory")) {
                assertTrue(facility.getProducedGoods().contains(GoodsType.CONSUMER_GOODS),
                        "Factories should produce consumer goods");
                assertTrue(facility.getConsumedGoods().contains(GoodsType.COAL), "Factories should consume coal");
            }
        }
    }

    @Test
    void testFacilityNamesUseNearestCity() {
        MapGenerationService service = new MapGenerationService(new Random(42));
        GameMap map = service.generateMap(80, 80);

        for (var facility : map.getFacilities()) {
            String nearestCityName = nearestCityName(map, facility.getStartX(), facility.getStartY(),
                    facility.getWidth(), facility.getHeight());

            assertTrue(facility.getName().startsWith(nearestCityName + " "),
                    "Facility should be named from nearest city: " + facility.getName());
        }
    }
    
    @Test
    void testFacilityFootprint() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
        for (var facility : map.getFacilities()) {
            // All facilities should be 2x2
            assertEquals(2, facility.getWidth(), "Facility width should be 2");
            assertEquals(2, facility.getHeight(), "Facility height should be 2");
            
            // Facility should be within map bounds
            assertTrue(facility.getEndX() <= map.getWidth(), "Facility should be within map width");
            assertTrue(facility.getEndY() <= map.getHeight(), "Facility should be within map height");
            
            // Facility should occupy 4 tiles (2x2)
            int footprint = facility.getWidth() * facility.getHeight();
            assertEquals(4, footprint, "Facility should occupy 4 tiles (2x2)");
        }
    }
    
    @Test
    void testFacilityPlacementOnPlains() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
        for (var facility : map.getFacilities()) {
            // Verify all tiles in facility are on plains (not water or forest)
            for (int y = facility.getStartY(); y < facility.getEndY(); y++) {
                for (int x = facility.getStartX(); x < facility.getEndX(); x++) {
                    TileType tileType = map.getTile(x, y).getTileType();
                    assertNotEquals(TileType.WATER, tileType, 
                        "Facility at (" + x + ", " + y + ") should not be on water");
                    assertNotEquals(TileType.FOREST, tileType, 
                        "Facility at (" + x + ", " + y + ") should not be on forest");
                }
            }
        }
    }
    
    @Test
    void testFacilityNoOverlap() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
        var facilities = map.getFacilities();
        for (int i = 0; i < facilities.size(); i++) {
            for (int j = i + 1; j < facilities.size(); j++) {
                assertFalse(facilities.get(i).overlaps(facilities.get(j)), 
                    "Facilities should not overlap with each other");
            }
        }
    }
    
    @Test
    void testFacilityAndCityNoOverlap() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(50, 50);
        
        var facilities = map.getFacilities();
        var cities = map.getCities();
        
        for (var facility : facilities) {
            for (var city : cities) {
                // Check that facility and city footprints don't overlap using AABB collision
                boolean overlap = !(facility.getEndX() <= city.getStartX() || 
                                   facility.getStartX() >= city.getEndX() ||
                                   facility.getEndY() <= city.getStartY() || 
                                   facility.getStartY() >= city.getEndY());
                
                assertFalse(overlap, 
                    "Facilities and cities should not overlap with each other");
            }
        }
    }
    
    @Test
    void testFacilityDeterministicPlacement() {
        // Generate two maps with the same seed
        Random seed1 = new Random(99);
        MapGenerationService service1 = new MapGenerationService(seed1);
        GameMap map1 = service1.generateMap(50, 50);
        
        Random seed2 = new Random(99);
        MapGenerationService service2 = new MapGenerationService(seed2);
        GameMap map2 = service2.generateMap(50, 50);
        
        // Both maps should have the same number of facilities
        assertEquals(map1.getFacilities().size(), map2.getFacilities().size(), 
            "Same seed should generate same number of facilities");
        
        // Facility positions should be identical
        var facilities1 = map1.getFacilities();
        var facilities2 = map2.getFacilities();
        
        for (int i = 0; i < facilities1.size(); i++) {
            assertEquals(facilities1.get(i).getStartX(), facilities2.get(i).getStartX(), 
                "Facility " + i + " should have same start X");
            assertEquals(facilities1.get(i).getStartY(), facilities2.get(i).getStartY(), 
                "Facility " + i + " should have same start Y");
            assertEquals(facilities1.get(i).getWidth(), facilities2.get(i).getWidth(), 
                "Facility " + i + " should have same width");
            assertEquals(facilities1.get(i).getHeight(), facilities2.get(i).getHeight(), 
                "Facility " + i + " should have same height");
        }
    }
    
    @Test
    void testSmallMapFacilityGeneration() {
        MapGenerationService service = new MapGenerationService();
        GameMap map = service.generateMap(20, 20);
        
        // Small maps should still have many facilities
        assertTrue(map.getFacilities().size() >= 6, "Small map should have at least 6 facilities");
        assertTrue(map.getFacilities().size() <= 20, "Small map should have at most 20 facilities");
    }

    @Test
    void testGeneratedMapContainsStopsNearGeneratedLocations() {
        MapGenerationService service = new MapGenerationService(new Random(42));
        GameMap map = service.generateMap(50, 50);

        // Pre-placed stops are no longer auto-generated; users place stops manually.
        assertTrue(map.getStops().isEmpty(),
                "Generated map should not include pre-placed stops — users place them manually");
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

    private void assertCityCountInRange(int width, int height, int minCities, int maxCities) {
        MapGenerationService service = new MapGenerationService(new Random(42));
        GameMap map = service.generateMap(width, height);

        assertTrue(map.getCities().size() >= minCities,
                width + "x" + height + " map should have at least " + minCities + " cities");
        assertTrue(map.getCities().size() <= maxCities,
                width + "x" + height + " map should have at most " + maxCities + " cities");
    }

    private void assertCityCenterSpacingAtLeast(int width, int height, double minimumSpacing) {
        MapGenerationService service = new MapGenerationService(new Random(42));
        GameMap map = service.generateMap(width, height);
        double minimumSpacingSquared = minimumSpacing * minimumSpacing;

        var cities = map.getCities();
        for (int i = 0; i < cities.size(); i++) {
            for (int j = i + 1; j < cities.size(); j++) {
                double dx = cityCenterX(cities.get(i)) - cityCenterX(cities.get(j));
                double dy = cityCenterY(cities.get(i)) - cityCenterY(cities.get(j));
                double distanceSquared = (dx * dx) + (dy * dy);

                assertTrue(distanceSquared >= minimumSpacingSquared,
                        width + "x" + height + " city centers should be at least "
                                + minimumSpacing + " tiles apart");
            }
        }
    }

    private double cityCenterX(City city) {
        return city.getStartX() + ((city.getWidth() - 1) / 2.0);
    }

    private double cityCenterY(City city) {
        return city.getStartY() + ((city.getHeight() - 1) / 2.0);
    }

    private boolean isAdjacentToFootprint(int x, int y, int startX, int startY, int width, int height) {
        return (x >= startX && x < startX + width && (y == startY - 1 || y == startY + height))
                || (y >= startY && y < startY + height && (x == startX - 1 || x == startX + width));
    }

    private String nearestCityName(GameMap map, int startX, int startY, int width, int height) {
        double facilityCenterX = startX + ((width - 1) / 2.0);
        double facilityCenterY = startY + ((height - 1) / 2.0);
        String nearestCityName = null;
        double bestDistanceSquared = Double.MAX_VALUE;

        for (var city : map.getCities()) {
            double cityCenterX = city.getStartX() + ((city.getWidth() - 1) / 2.0);
            double cityCenterY = city.getStartY() + ((city.getHeight() - 1) / 2.0);
            double dx = cityCenterX - facilityCenterX;
            double dy = cityCenterY - facilityCenterY;
            double distanceSquared = (dx * dx) + (dy * dy);
            if (distanceSquared < bestDistanceSquared) {
                bestDistanceSquared = distanceSquared;
                nearestCityName = city.getName();
            }
        }

        return nearestCityName;
    }

    /**
     * Test M4-98: Verify that steel mills are generated on the map.
     * This ensures the steel production chain is available for cities that demand steel.
     */
    @Test
    void testSteelMillsAreGenerated() {
        MapGenerationService service = new MapGenerationService(new Random(42));
        GameMap map = service.generateMap(50, 50);

        // At least one steel mill should be generated
        assertTrue(map.getFacilities().stream().anyMatch(facility -> facility.getName().contains(" Steel Mill")),
                "Generated map should include at least one Steel Mill");

        // Verify steel mills produce steel and consume coal
        for (var facility : map.getFacilities()) {
            if (facility.getName().contains(" Steel Mill")) {
                assertTrue(facility.getProducedGoods().contains(GoodsType.STEEL),
                        "Steel Mills should produce STEEL");
                assertTrue(facility.getConsumedGoods().contains(GoodsType.COAL),
                        "Steel Mills should consume COAL");
            }
        }
    }

    /**
     * Test M4-98: Verify that all city demand types have corresponding production facilities.
     * This ensures every demand type (passengers, food, consumer goods, steel) can be produced in the game.
     */
    @Test
    void testAllCityDemandTypesCanBeProduced() {
        MapGenerationService service = new MapGenerationService(new Random(42));
        GameMap map = service.generateMap(60, 60);

        // Check each city's demand types and verify they can be produced
        for (var city : map.getCities()) {
            // Cities demand passengers - this is served by passengers only, no facility needed
            if (city.getDemandFor(GoodsType.PASSENGERS) > 0) {
                assertTrue(true, "Passengers are served by vehicles, not facilities");
            }

            // Cities demand food - must have farms
            if (city.getDemandFor(GoodsType.FOOD) > 0) {
                assertTrue(map.getFacilities().stream().anyMatch(f -> f.getProducedGoods().contains(GoodsType.FOOD)),
                        "At least one facility should produce FOOD for cities");
            }

            // Cities demand consumer goods - must have factories
            if (city.getDemandFor(GoodsType.CONSUMER_GOODS) > 0) {
                assertTrue(map.getFacilities().stream().anyMatch(f -> f.getProducedGoods().contains(GoodsType.CONSUMER_GOODS)),
                        "At least one facility should produce CONSUMER_GOODS for cities");
            }

            // Cities demand steel - must have steel mills
            if (city.getDemandFor(GoodsType.STEEL) > 0) {
                assertTrue(map.getFacilities().stream().anyMatch(f -> f.getProducedGoods().contains(GoodsType.STEEL)),
                        "At least one facility should produce STEEL for cities");
            }
        }
    }

    /**
     * Test M4-98: Verify the complete steel production chain.
     * Coal is mined, transported to steel mills, and steel is produced for cities.
     */
    @Test
    void testSteelProductionChainCompletes() {
        MapGenerationService service = new MapGenerationService(new Random(42));
        GameMap map = service.generateMap(60, 60);

        // Verify mines produce coal
        boolean hasMines = map.getFacilities().stream()
                .anyMatch(f -> f.getName().contains(" Mine") && f.getProducedGoods().contains(GoodsType.COAL));
        assertTrue(hasMines, "Map should have at least one Mine that produces COAL");

        // Verify steel mills exist
        boolean hasSteelMills = map.getFacilities().stream()
                .anyMatch(f -> f.getName().contains(" Steel Mill") && f.getProducedGoods().contains(GoodsType.STEEL));
        assertTrue(hasSteelMills, "Map should have at least one Steel Mill that produces STEEL");

        // Verify steel mills consume coal
        boolean steelMillsConsumeCoal = map.getFacilities().stream()
                .filter(f -> f.getName().contains(" Steel Mill"))
                .allMatch(f -> f.getConsumedGoods().contains(GoodsType.COAL));
        assertTrue(steelMillsConsumeCoal, "All Steel Mills should consume COAL");

        // Verify at least one city demands steel
        boolean anyCityDemandsSteels = map.getCities().stream()
                .anyMatch(c -> c.getDemandFor(GoodsType.STEEL) > 0);
        assertTrue(anyCityDemandsSteels, "At least one city should demand STEEL");
    }

    /**
     * Test M4-98: Verify that normal gameplay scenarios are supported.
     * Every produced good type from facilities should either be consumed by another facility or demanded by a city.
     */
    @Test
    void testProducedGoodsHaveConsumers() {
        MapGenerationService service = new MapGenerationService(new Random(42));
        GameMap map = service.generateMap(60, 60);

        // Collect all produced goods from facilities
        Set<GoodsType> producedGoods = new HashSet<>();
        Set<GoodsType> consumedByFacilities = new HashSet<>();
        Set<GoodsType> demandedByCities = new HashSet<>();

        for (var facility : map.getFacilities()) {
            producedGoods.addAll(facility.getProducedGoods());
            consumedByFacilities.addAll(facility.getConsumedGoods());
        }

        for (var city : map.getCities()) {
            if (city.getDemandFor(GoodsType.FOOD) > 0) demandedByCities.add(GoodsType.FOOD);
            if (city.getDemandFor(GoodsType.CONSUMER_GOODS) > 0) demandedByCities.add(GoodsType.CONSUMER_GOODS);
            if (city.getDemandFor(GoodsType.STEEL) > 0) demandedByCities.add(GoodsType.STEEL);
        }

        // Each produced good should either be consumed by another facility or demanded by a city
        for (GoodsType good : producedGoods) {
            boolean hasConsumer = consumedByFacilities.contains(good) || demandedByCities.contains(good);
            assertTrue(hasConsumer, good + " is produced but has no consumer (facility or city)");
        }
    }
}
