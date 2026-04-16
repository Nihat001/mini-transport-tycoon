package com.transporttycoon.service;

import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.tile.ForestTile;
import com.transporttycoon.model.tile.PlainTile;
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.model.tile.WaterTile;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

/**
 * Generates realistic terrain maps with procedural rivers and lakes.
 * 
 * <p>The generator uses a multi-stage approach:
 * <ul>
 *   <li>Generates base terrain (plains and forests)</li>
 *   <li>Creates lakes as connected water regions</li>
 *   <li>Generates rivers that flow from high to low elevation</li>
 *   <li>Ensures water features are realistic and connected</li>
 * </ul>
 */
public class MapGenerationService {
    private static final float BASE_WATER_THRESHOLD = 0.45f;
    private static final float LAKE_EXPANSION_THRESHOLD = 0.35f;
    private static final int NOISE_SCALE = 8;
    private static final int OCTAVES = 2;
    
    // City generation constants
    private static final int MIN_CITY_SIZE = 1;
    private static final int MAX_CITY_SIZE = 3;
    private static final int TARGET_CITY_COUNT = 30;
    private static final int SPACING_BUFFER = 1; // Minimum tiles between facilities/cities (1 prevents adjacent)
    
    // Facility generation constants
    private static final int MIN_FACILITY_SIZE = 1;
    private static final int MAX_FACILITY_SIZE = 3;
    private static final int TARGET_FACILITY_COUNT = 40; // More facilities per type
    
    private final Random random;
    private int mapWidth;
    private int mapHeight;
    private float[][] elevationMap;
    private boolean[][] isWater;
    private boolean[][] isForest;
    private List<City> generatedCities;
    private List<IndustrialFacility> generatedFacilities;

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
     * Generates a map with terrain, lakes, and rivers.
     *
     * @param width map width in tiles
     * @param height map height in tiles
     * @return generated game map with realistic water features
     */
    public GameMap generateMap(int width, int height) {
        this.mapWidth = width;
        this.mapHeight = height;
        this.isWater = new boolean[height][width];
        this.isForest = new boolean[height][width];
        this.generatedCities = new ArrayList<>();
        this.generatedFacilities = new ArrayList<>();
        
        // Generate elevation map using noise
        this.elevationMap = generateElevationMap(width, height);
        
        // Carve out lakes and rivers
        generateWaterFeatures();
        
        // Generate forest clusters at appropriate elevations
        generateForests();
        
        // Place cities on suitable terrain
        generateCities();
        
        // Place industrial facilities on suitable terrain
        generateFacilities();
        
        // Create tiles based on elevation and features
        GameMap map = new GameMap(width, height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                map.setTile(x, y, createTerrainTile(x, y));
            }
        }
        
        // Add cities to map
        for (City city : generatedCities) {
            map.addCity(city);
        }
        
        // Add facilities to map
        for (IndustrialFacility facility : generatedFacilities) {
            map.addFacility(facility);
        }
        
        return map;
    }

    /**
     * Generates an elevation map using multi-octave noise.
     */
    private float[][] generateElevationMap(int width, int height) {
        float[][] elevation = new float[height][width];
        float maxElevation = 0;
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float value = 0;
                float amplitude = 1;
                float frequency = 1;
                float maxAmplitude = 0;
                
                for (int octave = 0; octave < OCTAVES; octave++) {
                    value += amplitude * sampleNoise(
                        (x * frequency) / NOISE_SCALE,
                        (y * frequency) / NOISE_SCALE
                    );
                    maxAmplitude += amplitude;
                    amplitude *= 0.5f;
                    frequency *= 2;
                }
                
                elevation[y][x] = Math.abs(value / maxAmplitude);
                maxElevation = Math.max(maxElevation, elevation[y][x]);
            }
        }
        
        // Normalize to [0, 1]
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                elevation[y][x] = elevation[y][x] / Math.max(1, maxElevation);
            }
        }
        
        return elevation;
    }

    /**
     * Samples Perlin-like noise at the given coordinates.
     */
    private float sampleNoise(float x, float y) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        
        float xf = x - xi;
        float yf = y - yi;
        
        float n00 = hashNoise(xi, yi);
        float n10 = hashNoise(xi + 1, yi);
        float n01 = hashNoise(xi, yi + 1);
        float n11 = hashNoise(xi + 1, yi + 1);
        
        float u = smoothstep(xf);
        float v = smoothstep(yf);
        
        float nx0 = lerp(n00, n10, u);
        float nx1 = lerp(n01, n11, u);
        return lerp(nx0, nx1, v);
    }

    /**
     * Hash-based noise function.
     */
    private float hashNoise(int x, int y) {
        long hash = 0x9E3779B97F4A7C15L;
        hash ^= (long) x * 73856093L;
        hash ^= (long) y * 19349663L;
        hash ^= hash >>> 33;
        hash *= 0xff51afd7ed558ccdL;
        hash ^= hash >>> 33;
        
        Random temp = new Random(hash);
        return temp.nextFloat();
    }

    /**
     * Generates lakes as connected water regions and rivers.
     */
    private void generateWaterFeatures() {
        // Create lakes at low elevation points only
        for (int y = 0; y < mapHeight; y++) {
            for (int x = 0; x < mapWidth; x++) {
                if (elevationMap[y][x] < BASE_WATER_THRESHOLD - 0.25f) {
                    isWater[y][x] = true;
                }
            }
        }
        
        // Expand lakes slightly for connectivity
        expandLakes();
        
        // Generate rivers connecting high elevation to water
        generateRivers();
    }

    /**
     * Expands water regions to create larger, connected lakes.
     */
    private void expandLakes() {
        boolean[][] visited = new boolean[mapHeight][mapWidth];
        
        for (int y = 0; y < mapHeight; y++) {
            for (int x = 0; x < mapWidth; x++) {
                if (isWater[y][x] && !visited[y][x]) {
                    expandLakeRegion(x, y, visited);
                }
            }
        }
    }

    /**
     * Expands a single lake region using BFS.
     */
    private void expandLakeRegion(int startX, int startY, boolean[][] visited) {
        Queue<int[]> queue = new LinkedList<>();
        queue.add(new int[]{startX, startY});
        visited[startY][startX] = true;
        
        while (!queue.isEmpty()) {
            int[] pos = queue.poll();
            int x = pos[0];
            int y = pos[1];
            
            // Check all 4 adjacent tiles (not diagonals to avoid over-expansion)
            int[][] directions = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
            for (int[] dir : directions) {
                int nx = x + dir[0];
                int ny = y + dir[1];
                
                if (isValid(nx, ny) && !visited[ny][nx]) {
                    visited[ny][nx] = true;
                    // Only expand into adjacent water or very low elevation
                    if (isWater[ny][nx] || elevationMap[ny][nx] < LAKE_EXPANSION_THRESHOLD - 0.20f) {
                        queue.add(new int[]{nx, ny});
                        isWater[ny][nx] = true;
                    }
                }
            }
        }
    }

    /**
     * Generates rivers that flow from high elevation to water bodies.
     */
    private void generateRivers() {
        // Find high elevation starting points for rivers (3% chance per eligible tile)
        for (int y = 0; y < mapHeight; y++) {
            for (int x = 0; x < mapWidth; x++) {
                if (!isWater[y][x] && elevationMap[y][x] > 0.65f && random.nextDouble() < 0.03) {
                    flowRiver(x, y);
                }
            }
        }
    }

    /**
     * Flows a river from a starting point downhill using gradient descent.
     */
    private void flowRiver(int startX, int startY) {
        int x = startX;
        int y = startY;
        boolean[][] visited = new boolean[mapHeight][mapWidth];
        int length = 0;
        int maxLength = mapWidth + mapHeight; // Prevent infinite loops
        
        while (length < maxLength && !isWater[y][x]) {
            visited[y][x] = true;
            isWater[y][x] = true;
            
            // Find the lowest adjacent tile
            int lowestX = x;
            int lowestY = y;
            float lowestElevation = elevationMap[y][x];
            
            int[][] directions = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
            for (int[] dir : directions) {
                int nx = x + dir[0];
                int ny = y + dir[1];
                
                if (isValid(nx, ny) && (!visited[ny][nx] || isWater[ny][nx])) {
                    if (elevationMap[ny][nx] < lowestElevation) {
                        lowestX = nx;
                        lowestY = ny;
                        lowestElevation = elevationMap[ny][nx];
                    }
                }
            }
            
            // If we found a lower tile, move there
            if (lowestX != x || lowestY != y) {
                x = lowestX;
                y = lowestY;
            } else {
                break; // Reached local minimum
            }
            
            length++;
        }
    }

    /**
     * Generates forest clusters in suitable locations.
     * 
     * <p>Forests are generated at mid-to-high elevations using clustering to create
     * natural-looking forest regions rather than scattered individual trees. This
     * implements M3-13: Generate forest tiles on the map with proper distribution.</p>
     */
    private void generateForests() {
        // Create forest seed points at suitable elevations using a grid-based approach
        // This ensures forests are distributed across the map
        int gridSize = Math.max(3, Math.min(mapWidth, mapHeight) / 10);
        
        for (int gridY = 0; gridY < mapHeight; gridY += gridSize) {
            for (int gridX = 0; gridX < mapWidth; gridX += gridSize) {
                // Random variation within grid cells
                int offsetX = gridX + random.nextInt(Math.min(gridSize, mapWidth - gridX));
                int offsetY = gridY + random.nextInt(Math.min(gridSize, mapHeight - gridY));
                
                if (isValid(offsetX, offsetY) && !isWater[offsetY][offsetX]) {
                    // Check if elevation is suitable for forests (0.45 - 0.85)
                    if (elevationMap[offsetY][offsetX] > 0.45f && elevationMap[offsetY][offsetX] < 0.85f) {
                        // 65% chance to start a forest cluster
                        if (random.nextDouble() < 0.65) {
                            expandForestCluster(offsetX, offsetY);
                        }
                    }
                }
            }
        }
        
        // Also add secondary forests at high elevations for variety
        for (int y = 0; y < mapHeight; y++) {
            for (int x = 0; x < mapWidth; x++) {
                if (!isWater[y][x] && !isForest[y][x] && elevationMap[y][x] > 0.70f) {
                    // 8% chance for high-elevation scattered forests
                    if (random.nextDouble() < 0.08) {
                        expandForestCluster(x, y);
                    }
                }
            }
        }
    }

    /**
     * Expands a forest cluster from a starting point using flood-fill with density control.
     */
    private void expandForestCluster(int startX, int startY) {
        if (isForest[startY][startX] || isWater[startY][startX]) {
            return;
        }
        
        Queue<int[]> queue = new LinkedList<>();
        boolean[][] visited = new boolean[mapHeight][mapWidth];
        
        queue.add(new int[]{startX, startY});
        visited[startY][startX] = true;
        isForest[startY][startX] = true;
        
        int clusterSize = 0;
        int maxClusterSize = (mapWidth + mapHeight) / 3; // Limit cluster spread
        
        while (!queue.isEmpty() && clusterSize < maxClusterSize) {
            int[] pos = queue.poll();
            int x = pos[0];
            int y = pos[1];
            clusterSize++;
            
            // Check all 8 adjacent tiles for forest expansion
            int[][] directions = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
            for (int[] dir : directions) {
                int nx = x + dir[0];
                int ny = y + dir[1];
                
                if (isValid(nx, ny) && !visited[ny][nx] && !isWater[ny][nx]) {
                    visited[ny][nx] = true;
                    
                    // Expand forest into adjacent tiles with decreasing probability
                    // High elevation: 70% chance, Mid: 50% chance, Low: 20% chance
                    float elevation = elevationMap[ny][nx];
                    float expandChance = elevation > 0.65f ? 0.70f : 
                                       elevation > 0.50f ? 0.50f : 0.20f;
                    
                    if (random.nextDouble() < expandChance) {
                        queue.add(new int[]{nx, ny});
                        isForest[ny][nx] = true;
                    }
                }
            }
        }
    }

    /**
     * Generates cities with multi-tile footprints on plains terrain.
     * Cities are placed on suitable plain tiles away from water and forests.
     */
    private void generateCities() {
        // Skip city generation on very small maps
        if (mapWidth < MIN_CITY_SIZE + 2 || mapHeight < MIN_CITY_SIZE + 2) {
            return;
        }
        
        int citiesPlaced = 0;
        int targetCities = Math.max(3, Math.min(TARGET_CITY_COUNT, (mapWidth * mapHeight) / 400));
        
        while (citiesPlaced < targetCities) {
            // Attempt to place a city at a random location
            int attempts = 0;
            while (attempts < 10 && citiesPlaced < targetCities) {
                int startX = random.nextInt(Math.max(1, mapWidth - MAX_CITY_SIZE + 1));
                int startY = random.nextInt(Math.max(1, mapHeight - MAX_CITY_SIZE + 1));
                
                // Random city dimensions (constrained by map size)
                int maxWidth = Math.min(MAX_CITY_SIZE, mapWidth - startX);
                int maxHeight = Math.min(MAX_CITY_SIZE, mapHeight - startY);
                int cityWidth = Math.max(MIN_CITY_SIZE, MIN_CITY_SIZE + random.nextInt(Math.max(1, maxWidth - MIN_CITY_SIZE + 1)));
                int cityHeight = Math.max(MIN_CITY_SIZE, MIN_CITY_SIZE + random.nextInt(Math.max(1, maxHeight - MIN_CITY_SIZE + 1)));
                
                // Ensure cities are at least 2x1 or 1x2 (not 1x1)
                if (cityWidth == 1 && cityHeight == 1) {
                    if (maxWidth > 1) {
                        cityWidth = 2;
                    } else if (maxHeight > 1) {
                        cityHeight = 2;
                    }
                }
                
                if (canPlaceCity(startX, startY, cityWidth, cityHeight)) {
                    City city = new City(startX, startY, cityWidth, cityHeight, "City " + (citiesPlaced + 1));
                    generatedCities.add(city);
                    markCityArea(startX, startY, cityWidth, cityHeight);
                    citiesPlaced++;
                    break;
                }
                attempts++;
            }
            
            // If we couldn't place this city after 10 attempts, stop trying
            if (attempts >= 10) {
                break;
            }
        }

        // Ensure at least one city on normal maps when random attempts fail.
        if (generatedCities.isEmpty()) {
            placeFallbackCity();
        }
    }

    private void placeFallbackCity() {
        int maxWidth = Math.min(MAX_CITY_SIZE, mapWidth);
        int maxHeight = Math.min(MAX_CITY_SIZE, mapHeight);

        for (int height = maxHeight; height >= MIN_CITY_SIZE; height--) {
            for (int width = maxWidth; width >= MIN_CITY_SIZE; width--) {
                for (int y = 0; y <= mapHeight - height; y++) {
                    for (int x = 0; x <= mapWidth - width; x++) {
                        if (canPlaceCity(x, y, width, height)) {
                            City city = new City(x, y, width, height, "City 1");
                            generatedCities.add(city);
                            markCityArea(x, y, width, height);
                            return;
                        }
                    }
                }
            }
        }
    }
    
    /**
     * Checks if a city can be placed at the given location with specified dimensions.
     * A valid location must:
     * - Be entirely on plain terrain (not water, not forest)
     * - Not overlap with existing cities
     * - Maintain spacing buffer from other cities and facilities
     */
    private boolean canPlaceCity(int startX, int startY, int width, int height) {
        if (startX + width > mapWidth || startY + height > mapHeight) {
            return false;
        }
        
        // Check all tiles within the city footprint and buffer zone
        int bufferStartX = Math.max(0, startX - SPACING_BUFFER);
        int bufferStartY = Math.max(0, startY - SPACING_BUFFER);
        int bufferEndX = Math.min(mapWidth, startX + width + SPACING_BUFFER);
        int bufferEndY = Math.min(mapHeight, startY + height + SPACING_BUFFER);
        
        for (int y = bufferStartY; y < bufferEndY; y++) {
            for (int x = bufferStartX; x < bufferEndX; x++) {
                // Tiles outside footprint but in buffer zone just need checking against other structures
                if (x >= startX && x < startX + width && y >= startY && y < startY + height) {
                    // Must be plain terrain (not water, not forest)
                    if (isWater[y][x] || isForest[y][x]) {
                        return false;
                    }
                }
                
                // Check if overlaps or too close to existing cities
                for (City existing : generatedCities) {
                    if (existing.contains(x, y)) {
                        return false;
                    }
                }
                
                // Check if too close to existing facilities
                for (IndustrialFacility existing : generatedFacilities) {
                    if (existing.contains(x, y)) {
                        return false;
                    }
                }
            }
        }
        
        return true;
    }
    
    /**
     * Marks the area occupied by a city in the terrain maps.
     * This prevents future cities from overlapping with this city.
     */
    private void markCityArea(int startX, int startY, int width, int height) {
        // We don't use isCity array, instead we use the City objects themselves
        // and check overlaps when placing new cities
        // This allows cities to exist on the terrain without modifying the underlying tile type
    }

    /**
     * Generates industrial facilities with multi-tile footprints on plains terrain.
     * Facilities are placed on suitable plain tiles away from water, forests, and cities.
     * Different facility types have specific sizes for visual distinction.
     * 
     * <p>This implements M3-15: Place industrial facilities with multi-tile footprint on generated map.
     * Facilities include:
     * <ul>
     *   <li>Coal Mine - Produces coal (2 facilities, size 3x3)</li>
     *   <li>Food Farm - Produces food (2 facilities, size 4x3)</li>
     *   <li>Steel Mill - Consumes coal, produces steel (2 facilities, size 3x4)</li>
     *   <li>Food Market - Produces food (2 facilities, size 2x2)</li>
     * </ul>
     * </p>
     */
    private void generateFacilities() {
        // Skip facility generation on very small maps
        if (mapWidth < MIN_FACILITY_SIZE + 2 || mapHeight < MIN_FACILITY_SIZE + 2) {
            return;
        }
        
        int targetFacilities = Math.max(6, Math.min(TARGET_FACILITY_COUNT, (mapWidth * mapHeight) / 300));
        
        // Define facility types with their names, sizes, produced goods, and consumed goods
        // Format: {facilityName, width, height, producedGood, consumedGood}
        Object[][] facilityConfigs = {
            {"Coal Mine", 2, 2, GoodsType.COAL, null},
            {"Food Farm", 2, 2, GoodsType.FOOD, null},
            {"Steel Mill", 2, 2, GoodsType.STEEL, GoodsType.COAL},
            {"Food Market", 2, 2, GoodsType.FOOD, null}
        };
        
        int facilitiesPlaced = 0;
        
        for (Object[] config : facilityConfigs) {
            String facilityName = (String) config[0];
            int facilityWidth = (int) config[1];
            int facilityHeight = (int) config[2];
            GoodsType producedGood = (GoodsType) config[3];
            GoodsType consumedGood = (GoodsType) config[4];
            
            for (int instanceCount = 0; instanceCount < 3 && facilitiesPlaced < targetFacilities; instanceCount++) {
                int attempts = 0;
                while (attempts < 20 && facilitiesPlaced < targetFacilities) {
                    int startX = random.nextInt(Math.max(1, mapWidth - facilityWidth + 1));
                    int startY = random.nextInt(Math.max(1, mapHeight - facilityHeight + 1));
                    
                    if (canPlaceFacility(startX, startY, facilityWidth, facilityHeight)) {
                        Set<GoodsType> produced = EnumSet.noneOf(GoodsType.class);
                        if (producedGood != null) {
                            produced.add(producedGood);
                        }
                        
                        Set<GoodsType> consumed = EnumSet.noneOf(GoodsType.class);
                        if (consumedGood != null) {
                            consumed.add(consumedGood);
                        }
                        
                        IndustrialFacility facility = new IndustrialFacility(
                            startX, startY, facilityWidth, facilityHeight,
                            facilityName + " " + (facilitiesPlaced + 1),
                            produced, consumed
                        );
                        
                        generatedFacilities.add(facility);
                        facilitiesPlaced++;
                        break;
                    }
                    attempts++;
                }
            }
        }
    }
    
    /**
     * Checks if a facility can be placed at the given location with specified dimensions.
     * A valid location must:
     * - Be entirely on plain terrain (not water, not forest)
     * - Not overlap with existing facilities or cities
     * - Maintain spacing buffer from other structures
     */
    private boolean canPlaceFacility(int startX, int startY, int width, int height) {
        if (startX + width > mapWidth || startY + height > mapHeight) {
            return false;
        }
        
        // Check all tiles within the facility footprint and buffer zone
        int bufferStartX = Math.max(0, startX - SPACING_BUFFER);
        int bufferStartY = Math.max(0, startY - SPACING_BUFFER);
        int bufferEndX = Math.min(mapWidth, startX + width + SPACING_BUFFER);
        int bufferEndY = Math.min(mapHeight, startY + height + SPACING_BUFFER);
        
        for (int y = bufferStartY; y < bufferEndY; y++) {
            for (int x = bufferStartX; x < bufferEndX; x++) {
                // Tiles within footprint must be plain terrain (not water, not forest)
                if (x >= startX && x < startX + width && y >= startY && y < startY + height) {
                    if (isWater[y][x] || isForest[y][x]) {
                        return false;
                    }
                }
                
                // Check if overlaps or too close to existing facilities
                for (IndustrialFacility existing : generatedFacilities) {
                    if (existing.contains(x, y)) {
                        return false;
                    }
                }
                
                // Check if overlaps or too close to existing cities
                for (City existing : generatedCities) {
                    if (existing.contains(x, y)) {
                        return false;
                    }
                }
            }
        }
        
        return true;
    }

    /**
     * Creates a terrain tile at the given position.
     */
    private Tile createTerrainTile(int x, int y) {
        if (isWater[y][x]) {
            return new WaterTile(x, y);
        }
        
        // Forest if marked during forest generation
        if (isForest[y][x]) {
            return new ForestTile(x, y);
        }
        
        // Plain otherwise
        return new PlainTile(x, y);
    }

    /**
     * Checks if coordinates are within map bounds.
     */
    private boolean isValid(int x, int y) {
        return x >= 0 && x < mapWidth && y >= 0 && y < mapHeight;
    }

    /**
     * Linear interpolation.
     */
    private float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /**
     * Smoothstep interpolation function.
     */
    private float smoothstep(float t) {
        return t * t * (3 - 2 * t);
    }
}
