package com.transporttycoon.service;

import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.route.StopType;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for StopPlacementService.
 */
class StopPlacementServiceTest {
    
    @Test
    void testStopPlacementNearCities() {
        MapGenerationService mapGen = new MapGenerationService(new Random(42));
        GameMap map = mapGen.generateMap(50, 50);
        
        // Should have cities
        assertTrue(map.getCities().size() >= 3, "Map should have at least 3 cities");
        
        // Explicitly place stops using the service
        StopPlacementService stopService = new StopPlacementService(new Random(42));
        stopService.placeStopsNearCitiesAndFacilities(map);
        
        // Should have stops after explicit placement
        assertTrue(map.getStops().size() > 0, "Map should have stops near cities");
    }
    
    @Test
    void testStopPlacementNearFacilities() {
        MapGenerationService mapGen = new MapGenerationService(new Random(42));
        GameMap map = mapGen.generateMap(50, 50);
        
        // Should have facilities
        assertTrue(map.getFacilities().size() >= 6, "Map should have at least 6 facilities");
        
        // Explicitly place stops using the service
        StopPlacementService stopService = new StopPlacementService(new Random(42));
        stopService.placeStopsNearCitiesAndFacilities(map);
        
        // Should have stops after explicit placement
        assertTrue(map.getStops().size() > 0, "Map should have stops near facilities");
    }
    
    @Test
    void testStopWithinMapBounds() {
        MapGenerationService mapGen = new MapGenerationService(new Random(42));
        GameMap map = mapGen.generateMap(40, 40);
        
        // All stops should be within map bounds
        for (var stop : map.getStops()) {
            int x = (int) stop.getPositionX();
            int y = (int) stop.getPositionY();
            
            assertTrue(x >= 0 && x < map.getWidth(), "Stop X position should be within bounds: " + x);
            assertTrue(y >= 0 && y < map.getHeight(), "Stop Y position should be within bounds: " + y);
        }
    }
    
    @Test
    void testManualStopPlacement() {
        GameMap map = new GameMap(30, 30);
        
        // Create and add a basic tile floor
        MapGenerationService mapGen = new MapGenerationService();
        for (int y = 0; y < 30; y++) {
            for (int x = 0; x < 30; x++) {
                map.setTile(x, y, new com.transporttycoon.model.tile.PlainTile(x, y));
            }
        }
        
        // Add a test city
        City testCity = new City(10, 10, 3, 3, "Test City");
        map.addCity(testCity);
        
        // Add a test facility
        IndustrialFacility testFacility = new IndustrialFacility(
            20, 20, 2, 2, "Test Facility",
            EnumSet.of(GoodsType.COAL), EnumSet.noneOf(GoodsType.class)
        );
        map.addFacility(testFacility);
        
        // Place stops
        StopPlacementService stopService = new StopPlacementService(new Random(123));
        stopService.placeStopsNearCitiesAndFacilities(map);
        
        // Should have placed stops
        assertTrue(map.getStops().size() > 0, "Should have placed stops");
    }
    
    @Test
    void testStopsPlacedOnlyNearEdges() {
        MapGenerationService mapGen = new MapGenerationService(new Random(42));
        GameMap map = mapGen.generateMap(50, 50);
        
        // Explicitly place stops using the service
        StopPlacementService stopService = new StopPlacementService(new Random(42));
        stopService.placeStopsNearCitiesAndFacilities(map);
        
        // For each stop, verify it's adjacent to a city or facility
        for (var stop : map.getStops()) {
            int stopX = (int) stop.getPositionX();
            int stopY = (int) stop.getPositionY();
            
            boolean isNearCityOrFacility = false;
            
            // Check cities
            for (City city : map.getCities()) {
                // Check if stop is adjacent to city
                if (isAdjacentTo(stopX, stopY, city.getStartX(), city.getStartY(), 
                               city.getWidth(), city.getHeight())) {
                    isNearCityOrFacility = true;
                    break;
                }
            }
            
            // Check facilities
            if (!isNearCityOrFacility) {
                for (IndustrialFacility facility : map.getFacilities()) {
                    if (isAdjacentTo(stopX, stopY, facility.getStartX(), facility.getStartY(),
                                   facility.getWidth(), facility.getHeight())) {
                        isNearCityOrFacility = true;
                        break;
                    }
                }
            }
            
            assertTrue(isNearCityOrFacility, 
                "Stop at (" + stopX + ", " + stopY + ") should be adjacent to a city or facility");
        }
    }
    
    private boolean isAdjacentTo(int stopX, int stopY, int locX, int locY, int width, int height) {
        // Check orthogonal adjacency
        return (stopX >= locX && stopX < locX + width && (stopY == locY - 1 || stopY == locY + height)) ||
               (stopY >= locY && stopY < locY + height && (stopX == locX - 1 || stopX == locX + width));
    }
}
