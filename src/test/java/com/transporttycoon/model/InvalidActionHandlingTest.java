package com.transporttycoon.model;

import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.tile.PlainTile;
import com.transporttycoon.model.tile.WaterTile;
import com.transporttycoon.service.ConstructionCostManager;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test suite for M4-24: Final invalid-action and user feedback hardening pass.
 * Tests that invalid user actions are handled safely and provide appropriate feedback.
 */
class InvalidActionHandlingTest {

    @Test
    void shouldHandleOutOfBoundsCoordinatesSafely() {
        GameMap gameMap = new GameMap(10, 10);
        
        // Test negative coordinates
        assertFalse(gameMap.isInsideBounds(-1, 0));
        assertFalse(gameMap.isInsideBounds(0, -1));
        assertFalse(gameMap.isInsideBounds(-5, -5));
        
        // Test coordinates outside map bounds
        assertFalse(gameMap.isInsideBounds(10, 0));
        assertFalse(gameMap.isInsideBounds(0, 10));
        assertFalse(gameMap.isInsideBounds(15, 15));
        
        // Test valid coordinates
        assertTrue(gameMap.isInsideBounds(0, 0));
        assertTrue(gameMap.isInsideBounds(9, 9));
        assertTrue(gameMap.isInsideBounds(5, 5));
    }

    @Test
    void shouldRejectConstructionOnInvalidCoordinates() {
        GameMap gameMap = new GameMap(5, 5);
        
        // Should reject all construction operations on out-of-bounds coordinates
        assertFalse(gameMap.canBuildRoad(-1, 0));
        assertFalse(gameMap.canBuildRoad(0, -1));
        assertFalse(gameMap.canBuildRoad(5, 0));
        assertFalse(gameMap.canBuildRoad(0, 5));
        
        assertFalse(gameMap.canPlaceGarage(-1, 0));
        assertFalse(gameMap.canPlaceGarage(0, -1));
        assertFalse(gameMap.canPlaceGarage(5, 0));
        assertFalse(gameMap.canPlaceGarage(0, 5));
        
        assertFalse(gameMap.canPlaceStop(-1, 0));
        assertFalse(gameMap.canPlaceStop(0, -1));
        assertFalse(gameMap.canPlaceStop(5, 0));
        assertFalse(gameMap.canPlaceStop(0, 5));
    }

    @Test
    void shouldPreventCrashesWithNullInputs() {
        ConstructionCostManager costManager = new ConstructionCostManager();
        Player player = new Player(1000.0);
        
        // Should handle null player gracefully
        assertThrows(IllegalArgumentException.class, () -> costManager.canAffordRoad(null));
        assertThrows(IllegalArgumentException.class, () -> costManager.canAffordGarage(null));
        assertThrows(IllegalArgumentException.class, () -> costManager.canAffordStop(null));
        
        // Should handle null terrain modifier gracefully
        assertThrows(IllegalArgumentException.class, () -> costManager.calculateRoadConstructionCost(0.0));
        assertThrows(IllegalArgumentException.class, () -> costManager.calculateRoadConstructionCost(-1.0));
    }

    @Test
    void shouldValidateConstructionCosts() {
        ConstructionCostManager costManager = new ConstructionCostManager();
        
        // Should reject negative costs
        assertThrows(IllegalArgumentException.class, () -> costManager.setRoadConstructionCost(-100.0));
        assertThrows(IllegalArgumentException.class, () -> costManager.setGarageConstructionCost(-1000.0));
        assertThrows(IllegalArgumentException.class, () -> costManager.setStopConstructionCost(-500.0));
        
        // Should accept positive costs
        assertDoesNotThrow(() -> costManager.setRoadConstructionCost(100.0));
        assertDoesNotThrow(() -> costManager.setGarageConstructionCost(1000.0));
        assertDoesNotThrow(() -> costManager.setStopConstructionCost(500.0));
    }

    @Test
    void shouldHandleEmptyMapOperations() {
        GameMap emptyMap = new GameMap(3, 3);
        
        // Should handle operations on empty map without crashing
        assertEquals(0, emptyMap.getGarages().size());
        assertEquals(0, emptyMap.getStops().size());
        assertEquals(0, emptyMap.getCities().size());
        assertEquals(0, emptyMap.getFacilities().size());
        
        // Should return false for removal operations on empty map
        assertFalse(emptyMap.removeRoad(0, 0));
        assertFalse(emptyMap.removeGarageAt(0, 0));
        assertFalse(emptyMap.removeStopAt(0, 0));
    }

    @Test
    void shouldPreventConstructionOnUnbuildableTerrain() {
        GameMap gameMap = new GameMap(5, 5);
        gameMap.setTile(1, 1, new WaterTile(1, 1));
        gameMap.setTile(2, 2, new PlainTile(2, 2));
        
        // Should reject construction on water tiles
        assertFalse(gameMap.canBuildRoad(1, 1));
        assertFalse(gameMap.canPlaceGarage(1, 1));
        assertFalse(gameMap.canPlaceStop(1, 1));
        
        // Should accept construction on plain tiles
        assertTrue(gameMap.canBuildRoad(2, 2));
        assertTrue(gameMap.canPlaceGarage(2, 2));
        assertTrue(gameMap.canPlaceStop(2, 2));
    }

    @Test
    void shouldHandleDuplicateStructurePlacement() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        
        // Place first structure
        Garage garage1 = new Garage("Garage1", 2, 2, 5);
        assertTrue(gameMap.canPlaceGarage(2, 2));
        gameMap.placeGarage(garage1);
        
        // Should reject duplicate placement
        assertFalse(gameMap.canPlaceGarage(2, 2));
        assertThrows(IllegalArgumentException.class, () -> gameMap.placeGarage(new Garage("Garage2", 2, 2, 5)));
        
        // Place first stop
        Stop stop1 = new Stop("Stop1", "Stop1", 3, 3, StopType.NEUTRAL);
        assertTrue(gameMap.canPlaceStop(3, 3));
        gameMap.addStop(stop1);
        
        // Should reject duplicate stop placement
        assertFalse(gameMap.canPlaceStop(3, 3));
    }

    @Test
    void shouldHandleRoadOccupancyRules() {
        GameMap gameMap = new GameMap(5, 5);
        fillWithPlainTiles(gameMap);
        
        // Build road first
        gameMap.buildRoad(2, 2);
        assertTrue(gameMap.hasRoad(2, 2));
        
        // Should reject other structures on road tiles
        assertFalse(gameMap.canPlaceGarage(2, 2));
        assertFalse(gameMap.canPlaceStop(2, 2));
        
        // Should still allow construction on non-road tiles
        assertTrue(gameMap.canPlaceGarage(1, 1));
        assertTrue(gameMap.canPlaceStop(1, 1));
    }

    @Test
    void shouldHandleMoneyConstraints() {
        Player poorPlayer = new Player(50.0);
        Player richPlayer = new Player(5000.0);
        ConstructionCostManager costManager = new ConstructionCostManager();
        
        // Poor player should not afford anything
        assertFalse(costManager.canAffordRoad(poorPlayer));
        assertFalse(costManager.canAffordGarage(poorPlayer));
        assertFalse(costManager.canAffordStop(poorPlayer));
        
        // Rich player should afford everything
        assertTrue(costManager.canAffordRoad(richPlayer));
        assertTrue(costManager.canAffordGarage(richPlayer));
        assertTrue(costManager.canAffordStop(richPlayer));
        
        // Charging should fail for poor player
        assertFalse(costManager.chargeRoadConstruction(poorPlayer));
        assertFalse(costManager.chargeGarageConstruction(poorPlayer));
        assertFalse(costManager.chargeStopConstruction(poorPlayer));
        
        // Charging should succeed for rich player
        assertTrue(costManager.chargeRoadConstruction(richPlayer));
        assertTrue(costManager.chargeGarageConstruction(richPlayer));
        assertTrue(costManager.chargeStopConstruction(richPlayer));
    }

    @Test
    void shouldHandleCityAndFacilityOccupancy() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        
        City city = new City(2, 2, 3, 3, "TestCity");
        IndustrialFacility facility = new IndustrialFacility(
                6, 6, 2, 2, "TestFacility", 
                EnumSet.of(GoodsType.COAL), Set.of());
        
        // Place city and facility
        gameMap.addCity(city);
        gameMap.addFacility(facility);
        
        // Should reject construction on city tiles
        assertFalse(gameMap.canBuildRoad(2, 2));
        assertFalse(gameMap.canBuildRoad(4, 4));
        assertFalse(gameMap.canPlaceGarage(3, 3));
        assertFalse(gameMap.canPlaceStop(2, 2));
        
        // Should reject construction on facility tiles
        assertFalse(gameMap.canBuildRoad(6, 6));
        assertFalse(gameMap.canBuildRoad(7, 7));
        assertFalse(gameMap.canPlaceGarage(6, 6));
        assertFalse(gameMap.canPlaceStop(6, 6));
        
        // Should allow construction nearby
        assertTrue(gameMap.canBuildRoad(1, 1));
        assertTrue(gameMap.canBuildRoad(5, 5));
        assertTrue(gameMap.canPlaceGarage(1, 1));
        assertTrue(gameMap.canPlaceStop(5, 5));
    }

    @Test
    void shouldHandleEdgeCaseCoordinates() {
        GameMap gameMap = new GameMap(1, 1);
        gameMap.setTile(0, 0, new PlainTile(0, 0));
        
        // Should handle single-tile map correctly
        assertTrue(gameMap.isInsideBounds(0, 0));
        assertFalse(gameMap.isInsideBounds(-1, 0));
        assertFalse(gameMap.isInsideBounds(0, -1));
        assertFalse(gameMap.isInsideBounds(1, 0));
        assertFalse(gameMap.isInsideBounds(0, 1));
        
        // Should allow construction on the only valid tile
        assertTrue(gameMap.canBuildRoad(0, 0));
        assertTrue(gameMap.canPlaceGarage(0, 0));
        assertTrue(gameMap.canPlaceStop(0, 0));
    }

    @Test
    void shouldHandleGarageCapacityConstraints() {
        Garage garage = new Garage("TestGarage", 0, 0, 2);
        
        // Should accept vehicles up to capacity
        assertTrue(garage.canAcceptVehicle());
        
        garage.addVehicle(new com.transporttycoon.model.vehicle.Truck("Truck1", 0, 0));
        assertTrue(garage.canAcceptVehicle());
        
        garage.addVehicle(new com.transporttycoon.model.vehicle.Bus("Bus1", 0, 0));
        assertFalse(garage.canAcceptVehicle());
        
        // Should reject additional vehicles beyond capacity
        assertThrows(IllegalStateException.class, () -> 
            garage.addVehicle(new com.transporttycoon.model.vehicle.Truck("Truck2", 0, 0)));
    }

    private static void fillWithPlainTiles(GameMap gameMap) {
        for (int y = 0; y < gameMap.getHeight(); y++) {
            for (int x = 0; x < gameMap.getWidth(); x++) {
                if (gameMap.getTile(x, y) == null) {
                    gameMap.setTile(x, y, new PlainTile(x, y));
                }
            }
        }
    }
}
