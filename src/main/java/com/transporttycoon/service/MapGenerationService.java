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
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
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
    private static final int NOISE_SCALE = 8;
    private static final int OCTAVES = 2;
    
    // Water body classification constants (M3-20)
    private static final int MIN_RIVER_SIZE = 5;       // Minimum tiles for a river
    private static final int MIN_LAKE_SIZE = 15;      // Minimum tiles for a lake
    private static final float RIVER_ELONGATION_THRESHOLD = 1.0f; // Rivers are elongated (even slightly elongated water = river)
    
    // City generation constants
    private static final int MIN_CITY_SIZE = City.MIN_CITY_WIDTH;
    private static final int MAX_CITY_SIZE = 3;
    private static final int MAX_CITY_PLACEMENT_ATTEMPTS = 600;
    private static final int CITY_CANDIDATES_PER_PLACEMENT = 40;
    private static final int SPACING_BUFFER = 1; // Minimum tiles between facilities/cities (1 prevents adjacent)
    
    // Facility generation constants
    private static final int MIN_FACILITY_SIZE = IndustrialFacility.MIN_FACILITY_WIDTH;
    private static final int MAX_FACILITY_SIZE = 3;
    private static final int TARGET_FACILITY_COUNT = 40; // More facilities per type
    private static final List<String> CITY_NAME_POOL = List.of(
            "Budapest", "Baku", "Vienna", "Prague", "Warsaw", "Rome", "Berlin", "Paris",
            "Madrid", "Lisbon", "Athens", "Ankara", "Tokyo", "Seoul", "Cairo", "Rabat",
            "Oslo", "Stockholm", "Helsinki", "Copenhagen", "Dublin", "Brussels", "Amsterdam",
            "Bern", "Sofia", "Bucharest", "Belgrade", "Tbilisi", "Riga", "Vilnius", "Tallinn",
            "London", "Reykjavik", "Luxembourg", "Ljubljana", "Zagreb", "Sarajevo", "Skopje",
            "Tirana", "Podgorica", "Bratislava", "Chisinau", "Kyiv", "Yerevan", "Nicosia",
            "Valletta", "Jakarta", "Bangkok", "Hanoi", "Manila", "Singapore", "Canberra",
            "Wellington", "Ottawa", "Washington", "Mexico City", "Brasilia", "Buenos Aires",
            "Santiago", "Lima", "Bogota", "Quito", "Montevideo", "Nairobi", "Pretoria",
            "Accra", "Dakar", "Tunis", "Algiers", "Doha", "Riyadh", "Amman", "Beirut"
    );
    
    private final Random random;
    private final StopPlacementService stopPlacementService;
    private int mapWidth;
    private int mapHeight;
    private float[][] elevationMap;
    private boolean[][] isWater;
    private boolean[][] isForest;
    private boolean[][] isRiver;  // Track which water tiles are rivers (vs lakes)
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
        this.stopPlacementService = new StopPlacementService(random);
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
        this.isRiver = new boolean[height][width];  // Initialize river tracking
        this.generatedCities = new ArrayList<>();
        this.generatedFacilities = new ArrayList<>();
        
        // Generate elevation map using noise
        this.elevationMap = generateElevationMap(width, height);
        
        // Carve out lakes and rivers
        generateWaterFeatures();
        
        // Identify which water bodies are rivers vs lakes (M3-20)
        classifyWaterBodies();
        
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

        // Place route-usable stops around generated locations.
        stopPlacementService.placeStopsNearCitiesAndFacilities(map);
        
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
     * Uses COMBINED lake+river templates where rivers flow from lakes.
     */
    private void generateWaterFeatures() {
        // Place combined lake+river units (lake part is NOT river, river part IS river)
        placeCombinedLakeRiverUnits();
    }

    /**
     * Pre-shaped lake+river structures.
     * Each structure: { lakeTileCount, lakeX1,lakeY1, ..., riverX1,riverY1, ... }
     * First value = number of LAKE TILES (not coords). Lake coords come first, then river coords.
     * Lakes = compact blobs (2x2, 2x3 etc)
     * Rivers = thin 1-tile-wide lines flowing from the lake
     */
    private static final int[][][] WATER_STRUCTURES = {
        // Structure 1: 2x2 lake, river flows RIGHT (4 tiles long)
        // Lake: (0,0)(1,0)(0,1)(1,1) — compact 2x2 square
        // River: (2,0)(3,0)(4,0)(5,0) — thin line going right
        { {4}, // lakeTileCount
          {0,0, 1,0, 0,1, 1,1},           // lake coords
          {2,0, 3,0, 4,0, 5,0} },         // river coords

        // Structure 2: 2x2 lake, river flows DOWN (4 tiles long)
        { {4},
          {0,0, 1,0, 0,1, 1,1},
          {0,2, 0,3, 0,4, 0,5} },

        // Structure 3: 2x2 lake, river flows LEFT (4 tiles long)
        { {4},
          {0,0, 1,0, 0,1, 1,1},
          {-1,0, -2,0, -3,0, -4,0} },

        // Structure 4: 2x2 lake, river flows UP (4 tiles long)
        { {4},
          {0,0, 1,0, 0,1, 1,1},
          {0,-1, 0,-2, 0,-3, 0,-4} },

        // Structure 5: 2x3 lake (wider), river flows RIGHT then bends DOWN
        { {6},
          {0,0, 1,0, 2,0, 0,1, 1,1, 2,1},
          {3,1, 4,1, 5,1, 5,2, 5,3} },

        // Structure 6: 3x2 lake (tall), river flows DOWN then bends RIGHT
        { {6},
          {0,0, 1,0, 0,1, 1,1, 0,2, 1,2},
          {1,3, 1,4, 2,4, 3,4, 4,4} },
    };

    /**
     * Places pre-shaped lake+river structures at random positions on the map.
     */
    private void placeCombinedLakeRiverUnits() {
        int unitsToPlace = Math.max(2, (mapWidth * mapHeight) / 2000);
        int unitsPlaced = 0;
        int attempts = 0;
        int maxAttempts = unitsToPlace * 30;

        while (unitsPlaced < unitsToPlace && attempts < maxAttempts) {
            attempts++;

            // Pick random structure
            int[][] structure = WATER_STRUCTURES[random.nextInt(WATER_STRUCTURES.length)];
            int[] lakeCoords = structure[1];
            int[] riverCoords = structure[2];

            // Pick random position with margins
            int margin = 6;
            int centerX = margin + random.nextInt(Math.max(1, mapWidth - 2 * margin));
            int centerY = margin + random.nextInt(Math.max(1, mapHeight - 2 * margin));

            // Check if all tiles can be placed
            if (canPlaceStructure(centerX, centerY, lakeCoords, riverCoords)) {
                placeStructure(centerX, centerY, lakeCoords, riverCoords);
                unitsPlaced++;
            }
        }
    }

    private boolean canPlaceStructure(int cx, int cy, int[] lakeCoords, int[] riverCoords) {
        for (int i = 0; i < lakeCoords.length; i += 2) {
            int x = cx + lakeCoords[i];
            int y = cy + lakeCoords[i + 1];
            if (!isValid(x, y) || isWater[y][x] || isForest[y][x]) return false;
        }
        for (int i = 0; i < riverCoords.length; i += 2) {
            int x = cx + riverCoords[i];
            int y = cy + riverCoords[i + 1];
            if (!isValid(x, y) || isWater[y][x] || isForest[y][x]) return false;
        }
        return true;
    }

    private void placeStructure(int cx, int cy, int[] lakeCoords, int[] riverCoords) {
        // Place lake tiles (NOT river)
        for (int i = 0; i < lakeCoords.length; i += 2) {
            int x = cx + lakeCoords[i];
            int y = cy + lakeCoords[i + 1];
            if (isValid(x, y)) {
                isWater[y][x] = true;
                isRiver[y][x] = false;
            }
        }
        // Place river tiles (thin line, marked as river)
        for (int i = 0; i < riverCoords.length; i += 2) {
            int x = cx + riverCoords[i];
            int y = cy + riverCoords[i + 1];
            if (isValid(x, y)) {
                isWater[y][x] = true;
                isRiver[y][x] = true;
            }
        }
    }

    /**
     * Deprecated: Lakes are now placed as pre-defined templates.
     */
    private void expandLakes() {
    }

    /**
     * Deprecated: Lakes are now created with compact shapes.
     */
    private void expandLakeRegion(int startX, int startY, boolean[][] visited) {
    }

    /**
     * Deprecated: Rivers are now generated from lakes.
     */
    private void generateRivers() {
    }

    /**
     * Classifies water bodies as either rivers or lakes (M3-20).
     * With template-based generation, rivers are explicitly marked during placement.
     */
    private void classifyWaterBodies() {
    }

    /**
     * Finds all connected water tiles starting from a given position.
     */
    private List<int[]> getRiverCandidates(int startX, int startY, boolean[][] visited) {
        List<int[]> tiles = new ArrayList<>();
        Queue<int[]> queue = new LinkedList<>();
        
        queue.add(new int[]{startX, startY});
        visited[startY][startX] = true;
        
        while (!queue.isEmpty()) {
            int[] pos = queue.poll();
            int x = pos[0];
            int y = pos[1];
            tiles.add(new int[]{x, y});
            
            int[][] directions = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
            for (int[] dir : directions) {
                int nx = x + dir[0];
                int ny = y + dir[1];
                
                if (isValid(nx, ny) && isWater[ny][nx] && !visited[ny][nx]) {
                    visited[ny][nx] = true;
                    queue.add(new int[]{nx, ny});
                }
            }
        }
        
        return tiles;
    }

    /**
     * Determines if a water body is a river based on size and elongation (M3-20).
     */
    private boolean isRiverBody(List<int[]> waterTiles) {
        if (waterTiles.isEmpty()) {
            return false;
        }
        
        int size = waterTiles.size();
        
        // Too small to be river - discard
        if (size < MIN_RIVER_SIZE) {
            return false;
        }
        
        // Calculate bounding box dimensions
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        
        for (int[] tile : waterTiles) {
            int x = tile[0];
            int y = tile[1];
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }
        
        int boundWidth = maxX - minX + 1;
        int boundHeight = maxY - minY + 1;
        float elongation = Math.max(boundWidth, boundHeight) / (float) Math.min(boundWidth, boundHeight);
        
        // RIVER if elongated, LAKE if compact
        return elongation >= RIVER_ELONGATION_THRESHOLD;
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
        int targetCities = calculateTargetCityCount();
        int edgeMargin = calculateCityEdgeMargin();
        int minSpacing = calculateMinimumCityCenterSpacing();
        
        int placementRounds = 0;
        int maxPlacementRounds = Math.max(
                targetCities * 4,
                MAX_CITY_PLACEMENT_ATTEMPTS / CITY_CANDIDATES_PER_PLACEMENT
        );
        while (placementRounds < maxPlacementRounds && citiesPlaced < targetCities) {
            int cityWidth = MIN_CITY_SIZE;
            int cityHeight = MIN_CITY_SIZE;
            CityPlacementCandidate candidate = findCityPlacementCandidate(cityWidth, cityHeight, edgeMargin, minSpacing);
            placementRounds++;

            if (candidate != null) {
                City city = new City(candidate.startX(), candidate.startY(), cityWidth, cityHeight, cityNameForIndex(citiesPlaced));
                generatedCities.add(city);
                markCityArea(candidate.startX(), candidate.startY(), cityWidth, cityHeight);
                citiesPlaced++;
            }
        }

        // Ensure at least one city on normal maps when random attempts fail.
        if (generatedCities.isEmpty()) {
            placeFallbackCity();
        }
    }

    private CityPlacementCandidate findCityPlacementCandidate(
            int cityWidth,
            int cityHeight,
            int edgeMargin,
            int minSpacing
    ) {
        int maxStartX = mapWidth - cityWidth - edgeMargin;
        int maxStartY = mapHeight - cityHeight - edgeMargin;
        int minStartX = Math.min(edgeMargin, Math.max(0, mapWidth - cityWidth));
        int minStartY = Math.min(edgeMargin, Math.max(0, mapHeight - cityHeight));

        if (maxStartX < minStartX || maxStartY < minStartY) {
            minStartX = 0;
            minStartY = 0;
            maxStartX = mapWidth - cityWidth;
            maxStartY = mapHeight - cityHeight;
        }

        CityPlacementCandidate bestCandidate = null;
        double bestDistanceSquared = -1.0;
        for (int candidate = 0; candidate < CITY_CANDIDATES_PER_PLACEMENT; candidate++) {
            int startX = minStartX + random.nextInt(Math.max(1, maxStartX - minStartX + 1));
            int startY = minStartY + random.nextInt(Math.max(1, maxStartY - minStartY + 1));

            if (!canPlaceCity(startX, startY, cityWidth, cityHeight)
                    || !isFarEnoughFromExistingCities(startX, startY, cityWidth, cityHeight, minSpacing)) {
                continue;
            }

            double distanceSquared = nearestCityDistanceSquared(startX, startY, cityWidth, cityHeight);
            if (bestCandidate == null || distanceSquared > bestDistanceSquared) {
                bestCandidate = new CityPlacementCandidate(startX, startY);
                bestDistanceSquared = distanceSquared;
            }
        }

        return bestCandidate;
    }

    private double nearestCityDistanceSquared(int startX, int startY, int width, int height) {
        if (generatedCities.isEmpty()) {
            return Double.MAX_VALUE;
        }

        double centerX = startX + ((width - 1) / 2.0);
        double centerY = startY + ((height - 1) / 2.0);
        double nearestDistanceSquared = Double.MAX_VALUE;

        for (City existing : generatedCities) {
            double existingCenterX = existing.getStartX() + ((existing.getWidth() - 1) / 2.0);
            double existingCenterY = existing.getStartY() + ((existing.getHeight() - 1) / 2.0);
            double dx = existingCenterX - centerX;
            double dy = existingCenterY - centerY;
            nearestDistanceSquared = Math.min(nearestDistanceSquared, (dx * dx) + (dy * dy));
        }

        return nearestDistanceSquared;
    }

    private int calculateTargetCityCount() {
        int area = mapWidth * mapHeight;
        int smallerDimension = Math.min(mapWidth, mapHeight);

        if (smallerDimension <= 80) {
            return clamp(Math.round(area / 1024.0f), 3, 5);
        }
        if (smallerDimension <= 160) {
            return clamp(Math.round(area / 2300.0f), 5, 8);
        }
        if (smallerDimension <= 320) {
            return clamp(Math.round(area / 5500.0f), 8, 14);
        }
        return clamp(Math.round(area / 13100.0f), 14, 24);
    }

    private int calculateMinimumCityCenterSpacing() {
        int smallerDimension = Math.min(mapWidth, mapHeight);
        int scaledSpacing;
        if (smallerDimension <= 80) {
            scaledSpacing = 12;
        } else if (smallerDimension <= 160) {
            scaledSpacing = 18;
        } else if (smallerDimension <= 320) {
            scaledSpacing = 28;
        } else {
            scaledSpacing = 40;
        }

        return Math.min(scaledSpacing, Math.max(6, smallerDimension / 3));
    }

    private int calculateCityEdgeMargin() {
        return Math.min(Math.max(3, calculateMinimumCityCenterSpacing() / 3), Math.max(1, Math.min(mapWidth, mapHeight) / 8));
    }

    private boolean isFarEnoughFromExistingCities(
            int startX,
            int startY,
            int width,
            int height,
            int minimumCenterSpacing
    ) {
        double centerX = startX + ((width - 1) / 2.0);
        double centerY = startY + ((height - 1) / 2.0);
        double minimumDistanceSquared = minimumCenterSpacing * minimumCenterSpacing;

        for (City existing : generatedCities) {
            double existingCenterX = existing.getStartX() + ((existing.getWidth() - 1) / 2.0);
            double existingCenterY = existing.getStartY() + ((existing.getHeight() - 1) / 2.0);
            double dx = existingCenterX - centerX;
            double dy = existingCenterY - centerY;
            if ((dx * dx) + (dy * dy) < minimumDistanceSquared) {
                return false;
            }
        }
        return true;
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private record CityPlacementCandidate(int startX, int startY) {
    }

    private void placeFallbackCity() {
        int maxWidth = Math.min(MAX_CITY_SIZE, mapWidth);
        int maxHeight = Math.min(MAX_CITY_SIZE, mapHeight);

        for (int height = maxHeight; height >= MIN_CITY_SIZE; height--) {
            for (int width = maxWidth; width >= MIN_CITY_SIZE; width--) {
                for (int y = 0; y <= mapHeight - height; y++) {
                    for (int x = 0; x <= mapWidth - width; x++) {
                        if (canPlaceCity(x, y, width, height)) {
                            City city = new City(x, y, width, height, cityNameForIndex(generatedCities.size()));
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

    private String cityNameForIndex(int index) {
        if (index < CITY_NAME_POOL.size()) {
            return CITY_NAME_POOL.get(index);
        }
        return CITY_NAME_POOL.get(index % CITY_NAME_POOL.size()) + " " + ((index / CITY_NAME_POOL.size()) + 1);
    }

    /**
     * Generates industrial facilities with multi-tile footprints on plains terrain.
     * Facilities are placed on suitable plain tiles away from water, forests, and cities.
     * Different facility types have specific sizes for visual distinction.
     * 
     * <p>This implements M3-15: Place industrial facilities with multi-tile footprint on generated map.
     * Facilities include:
     * <ul>
     *   <li>Mine - Produces coal</li>
     *   <li>Farm - Produces food</li>
     *   <li>Factory - Consumes coal and produces consumer goods</li>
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
        // Format: {facilityKind, width, height, producedGood, consumedGood}
        Object[][] facilityConfigs = {
            {"Mine", 2, 2, GoodsType.COAL, null},
            {"Farm", 2, 2, GoodsType.FOOD, null},
            {"Factory", 2, 2, GoodsType.CONSUMER_GOODS, GoodsType.COAL}
        };
        
        Map<String, Integer> facilityNameCounts = new HashMap<>();
        int baseInstancesPerKind = Math.max(1, targetFacilities / facilityConfigs.length);
        int extraInstances = targetFacilities % facilityConfigs.length;
        
        for (int configIndex = 0; configIndex < facilityConfigs.length; configIndex++) {
            Object[] config = facilityConfigs[configIndex];
            String facilityKind = (String) config[0];
            int facilityWidth = (int) config[1];
            int facilityHeight = (int) config[2];
            GoodsType producedGood = (GoodsType) config[3];
            GoodsType consumedGood = (GoodsType) config[4];
            int targetInstancesForKind = baseInstancesPerKind + (configIndex < extraInstances ? 1 : 0);
            
            for (int instanceCount = 0; instanceCount < targetInstancesForKind; instanceCount++) {
                int attempts = 0;
                while (attempts < 40) {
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
                            facilityNameForLocation(startX, startY, facilityWidth, facilityHeight, facilityKind, facilityNameCounts),
                            produced, consumed
                        );
                        
                        generatedFacilities.add(facility);
                        break;
                    }
                    attempts++;
                }
            }
        }
    }

    private String facilityNameForLocation(
            int startX,
            int startY,
            int width,
            int height,
            String facilityKind,
            Map<String, Integer> facilityNameCounts
    ) {
        String cityName = nearestCityName(startX + ((width - 1) / 2.0), startY + ((height - 1) / 2.0));
        String baseName = cityName + " " + facilityKind;
        int count = facilityNameCounts.getOrDefault(baseName, 0) + 1;
        facilityNameCounts.put(baseName, count);

        if (count == 1) {
            return baseName;
        }
        return baseName + " " + toRomanNumeral(count);
    }

    private String nearestCityName(double x, double y) {
        if (generatedCities == null || generatedCities.isEmpty()) {
            return cityNameForIndex(0);
        }

        City nearest = null;
        double bestDistanceSquared = Double.MAX_VALUE;
        for (City city : generatedCities) {
            double cityCenterX = city.getStartX() + ((city.getWidth() - 1) / 2.0);
            double cityCenterY = city.getStartY() + ((city.getHeight() - 1) / 2.0);
            double dx = cityCenterX - x;
            double dy = cityCenterY - y;
            double distanceSquared = (dx * dx) + (dy * dy);
            if (distanceSquared < bestDistanceSquared) {
                bestDistanceSquared = distanceSquared;
                nearest = city;
            }
        }

        return nearest != null ? nearest.getName() : cityNameForIndex(0);
    }

    private String toRomanNumeral(int value) {
        return switch (value) {
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(value);
        };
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
            WaterTile waterTile = new WaterTile(x, y);
            // Set whether this water tile is a river or lake
            waterTile.setIsRiver(isRiver[y][x]);
            return waterTile;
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
