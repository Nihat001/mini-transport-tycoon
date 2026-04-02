package com.transporttycoon.engine;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.tile.*;

import java.util.Random;

/**
 * Generates game maps procedurally using a noise-based terrain generation algorithm.
 * 
 * <p>The generator uses a Perlin-like noise approach to create realistic terrain
 * with plains, forests, and water features. It:
 * <ul>
 *   <li>Generates elevation values using multi-scale noise sampling</li>
 *   <li>Maps elevation to terrain types (water at low elevations, plains in middle, forests at high)</li>
 *   <li>Applies smoothing for more natural terrain appearance</li>
 * </ul>
 * 
 * <p>Key features:
 * <ul>
 *   <li>Deterministic generation using seed for reproducible maps</li>
 *   <li>Configurable terrain ratio through elevation thresholds</li>
 *   <li>Natural looking terrain clustering through noise functions</li>
 * </ul>
 * 
 * @author Member 2
 */
public class MapGenerator {
    
    private static final float WATER_THRESHOLD = 0.35f;
    private static final float FOREST_THRESHOLD = 0.65f;
    private static final int NOISE_SCALE = 10;
    private static final int OCTAVES = 3;
    
    private final Random random;
    private final long seed;
    
    /**
     * Creates a new map generator with the given random seed.
     * 
     * @param seed the seed for reproducible map generation
     */
    public MapGenerator(long seed) {
        this.seed = seed;
        this.random = new Random(seed);
    }
    
    /**
     * Generates a complete game map with random terrain.
     * 
     * <p>The map is generated using multi-octave noise sampling to create natural-looking
     * terrain distribution with plains, forests, and water areas.</p>
     * 
     * @param width the map width in tiles
     * @param height the map height in tiles
     * @return a new GameMap with generated terrain
     */
    public GameMap generateMap(int width, int height) {
        GameMap map = new GameMap(width, height);
        
        // Generate elevation map using noise
        float[][] elevationMap = generateElevationMap(width, height);
        
        // Convert elevation to tiles
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float elevation = elevationMap[y][x];
                Tile tile = getTileFromElevation(x, y, elevation);
                map.setTile(x, y, tile);
            }
        }
        
        return map;
    }
    
    /**
     * Generates an elevation map using multi-octave Perlin-like noise.
     * 
     * <p>Uses multiple octaves of noise at different scales to create detail
     * at multiple levels. The result is normalized to [0, 1].</p>
     * 
     * @param width the map width
     * @param height the map height
     * @return a 2D array of elevation values in range [0, 1]
     */
    private float[][] generateElevationMap(int width, int height) {
        float[][] elevation = new float[height][width];
        
        // Generate multiple octaves of noise
        float maxHeight = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float value = 0;
                float amplitude = 1;
                float frequency = 1;
                float maxAmplitude = 0;
                
                // Multi-octave noise sampling
                for (int octave = 0; octave < OCTAVES; octave++) {
                    value += amplitude * sampleNoise(
                        (x * frequency) / NOISE_SCALE,
                        (y * frequency) / NOISE_SCALE
                    );
                    
                    maxAmplitude += amplitude;
                    amplitude *= 0.5f;
                    frequency *= 2;
                }
                
                elevation[y][x] = value / maxAmplitude;
                maxHeight = Math.max(maxHeight, elevation[y][x]);
            }
        }
        
        // Normalize elevation to [0, 1]
        if (maxHeight > 0) {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    elevation[y][x] = Math.max(0, Math.min(1, elevation[y][x] / maxHeight));
                }
            }
        }
        
        return elevation;
    }
    
    /**
     * Generates a single sample of noise at the given coordinates.
     * 
     * <p>Uses a simple hash-based noise function (similar to Perlin noise) to provide
     * smooth, continuous noise values. The function returns values in the range [0, 1].</p>
     * 
     * @param x the x coordinate
     * @param y the y coordinate
     * @return a noise value in range [0, 1]
     */
    private float sampleNoise(float x, float y) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        
        float xf = x - xi;
        float yf = y - yi;
        
        // Get noise values at corners
        float n00 = perlinNoise(xi, yi);
        float n10 = perlinNoise(xi + 1, yi);
        float n01 = perlinNoise(xi, yi + 1);
        float n11 = perlinNoise(xi + 1, yi + 1);
        
        // Interpolate using smoothstep
        float u = smoothstep(xf);
        float v = smoothstep(yf);
        
        float nx0 = lerp(n00, n10, u);
        float nx1 = lerp(n01, n11, u);
        return lerp(nx0, nx1, v);
    }
    
    /**
     * Hash-based noise function that returns a pseudo-random value based on integer coordinates.
     * 
     * @param x the x coordinate
     * @param y the y coordinate
     * @return a noise value in range [0, 1]
     */
    private float perlinNoise(int x, int y) {
        long hash = hash(x, y);
        // Use the hash value to seed a new Random instance
        Random tempRandom = new Random(hash);
        return tempRandom.nextFloat();
    }
    
    /**
     * Hash function combining seed, x and y coordinates.
     * 
     * Uses a combination of bit manipulation and multiplication to create
     * a good distribution of hash values.
     * 
     * @param x the x coordinate
     * @param y the y coordinate
     * @return the hashed value
     */
    private long hash(int x, int y) {
        long h = 0x9E3779B97F4A7C15L; // Large prime constant
        h ^= seed;
        h ^= (long) x * 73856093L;
        h ^= (long) y * 19349663L;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return h;
    }
    
    /**
     * Linear interpolation between two values.
     * 
     * @param a the start value
     * @param b the end value
     * @param t the interpolation factor [0, 1]
     * @return the interpolated value
     */
    private float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
    
    /**
     * Smoothstep interpolation function (3t^2 - 2t^3).
     * 
     * <p>Provides smoother transitions than linear interpolation.</p>
     * 
     * @param t the input value [0, 1]
     * @return the smoothed value
     */
    private float smoothstep(float t) {
        return t * t * (3 - 2 * t);
    }
    
    /**
     * Determines the tile type based on elevation value.
     * 
     * <p>Elevation thresholds:
     * <ul>
     *   <li>0.0 - 0.35: Water</li>
     *   <li>0.35 - 0.65: Plain</li>
     *   <li>0.65 - 1.0: Forest</li>
     * </ul>
     * 
     * @param x the tile x coordinate
     * @param y the tile y coordinate
     * @param elevation the elevation value [0, 1]
     * @return the appropriate Tile instance
     */
    private Tile getTileFromElevation(int x, int y, float elevation) {
        if (elevation < WATER_THRESHOLD) {
            return new WaterTile(x, y);
        } else if (elevation < FOREST_THRESHOLD) {
            return new PlainTile(x, y);
        } else {
            return new ForestTile(x, y);
        }
    }
}
