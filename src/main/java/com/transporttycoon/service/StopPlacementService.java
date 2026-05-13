package com.transporttycoon.service;

import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.tile.TileType;

import java.util.Random;

/**
 * Service for placing stops near cities and facilities on the generated map.
 * 
 * <p>This implements M3-17: Implement stop placement near cities and facilities.
 * Stops are placed on terrain adjacent to cities and factories to serve as
 * pickup/dropoff points for transportation routes.</p>
 */
public class StopPlacementService {
    private final Random random;
    private GameMap map;
    private int stopsPlaced;

    /**
     * Creates a stop placement service with a default random source.
     */
    public StopPlacementService() {
        this(new Random());
    }

    /**
     * Creates a stop placement service with an injected random source.
     *
     * @param random random source used when choosing candidate stop tiles
     * @throws IllegalArgumentException if random is {@code null}
     */
    public StopPlacementService(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("Random cannot be null");
        }
        this.random = random;
    }
    
    /**
     * Places stops near all cities and facilities on the map.
     * 
     * @param gameMap the game map to place stops on
     */
    public void placeStopsNearCitiesAndFacilities(GameMap gameMap) {
        this.map = gameMap;
        this.stopsPlaced = 0;
        
        // Place stops near cities
        for (City city : map.getCities()) {
            placeStopsAroundLocation(city.getStartX(), city.getStartY(), 
                                     city.getWidth(), city.getHeight(), 
                                     StopType.DEMAND, city.getName());
        }
        
        // Place stops near facilities
        for (IndustrialFacility facility : map.getFacilities()) {
            placeStopsAroundLocation(facility.getStartX(), facility.getStartY(), 
                                    facility.getWidth(), facility.getHeight(),
                                    StopType.SUPPLY, facility.getName());
        }
    }
    
    /**
     * Places stops around a location (city or facility).
     * Attempts to place 1-2 stops on adjacent tiles.
     * 
     * @param startX X coordinate of the location
     * @param startY Y coordinate of the location
     * @param width width of the location
     * @param height height of the location
     * @param stopType type of stop to create
     * @param locationName name of the location for the stop name
     */
    private void placeStopsAroundLocation(int startX, int startY, int width, int height,
                                         StopType stopType, String locationName) {
        // Find all valid adjacent tiles
        for (int y = startY - 1; y <= startY + height; y++) {
            for (int x = startX - 1; x <= startX + width; x++) {
                // Skip if outside map bounds
                if (x < 0 || x >= map.getWidth() || y < 0 || y >= map.getHeight()) {
                    continue;
                }
                
                // Skip if this tile is part of the location itself
                if (x >= startX && x < startX + width && y >= startY && y < startY + height) {
                    continue;
                }
                
                // Skip if this is diagonal only (we want orthogonal adjacency)
                boolean isAdjacent = (x >= startX && x < startX + width && (y == startY - 1 || y == startY + height)) ||
                                   (y >= startY && y < startY + height && (x == startX - 1 || x == startX + width));
                
                if (!isAdjacent) {
                    continue;
                }
                
                // Check if the tile is suitable for a stop (plain terrain, no water/forest)
                TileType tileType = map.getTile(x, y).getTileType();
                if (tileType != TileType.PLAIN) {
                    continue;
                }

                if (!map.canPlaceStop(x, y)) {
                    continue;
                }
                
                // Randomly decide if we place a stop here (60% chance)
                if (random.nextDouble() < 0.60) {
                    String stopName = locationName + " Stop " + (stopsPlaced + 1);
                    String stopId = "stop_" + stopsPlaced;
                    Stop stop = new Stop(stopId, stopName, x, y, stopType);
                    map.addStop(stop);
                    stopsPlaced++;
                    
                    // Stop after placing 2 stops per location
                    if (stopsPlaced % 2 == 0) {
                        return;
                    }
                }
            }
        }
    }
}
