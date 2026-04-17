package com.transporttycoon.model.map;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.tile.PlainTile;
import com.transporttycoon.model.tile.WaterTile;
import com.transporttycoon.model.tile.Tile;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameMapTest {

    @Test
    void constructorShouldStoreDimensions() {
        GameMap gameMap = new GameMap(8, 5);

        assertTrue(gameMap.isInsideBounds(0, 0));
        assertFalse(gameMap.isInsideBounds(8, 0));
        assertFalse(gameMap.isInsideBounds(0, 5));
    }

    @Test
    void emptyMapShouldReturnNullForUnsetTiles() {
        GameMap gameMap = new GameMap(4, 4);

        assertNull(gameMap.getTile(1, 2));
    }

    @Test
    void setTileShouldRejectMismatchedCoordinates() {
        GameMap gameMap = new GameMap(3, 3);
        Tile tile = new PlainTile(1, 1);

        assertThrows(IllegalArgumentException.class, () -> gameMap.setTile(0, 0, tile));
    }

    @Test
    void canPlaceGarageAndPlaceGarage() {
        GameMap gameMap = new GameMap(3, 3);
        // initialize with plain tiles
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                gameMap.setTile(x, y, new com.transporttycoon.model.tile.PlainTile(x, y));
            }
        }

        assertTrue(gameMap.canPlaceGarage(1, 1));

        com.transporttycoon.model.Garage garage = new com.transporttycoon.model.Garage("Garage 1", 1, 1, 5);
        gameMap.placeGarage(garage);

        assertFalse(gameMap.canPlaceGarage(1, 1));
        assertTrue(gameMap.getGarages().contains(garage));
    }

    @Test
    void cannotPlaceGarageOnInvalidTile() {
        GameMap gameMap = new GameMap(2, 2);

        assertFalse(gameMap.canPlaceGarage(0, 0));
        assertThrows(IllegalArgumentException.class, () -> gameMap.placeGarage(new com.transporttycoon.model.Garage("G",0,0,5)));
    }

    @Test
    void garageCanStoreVehiclesAndEnforcesCapacity() {
        Garage garage = new Garage("G1", 0, 0, 1);
        assertTrue(garage.canAcceptVehicle());

        com.transporttycoon.model.vehicle.Truck truck = new com.transporttycoon.model.vehicle.Truck("T1", 0, 0);
        garage.addVehicle(truck);

        assertFalse(garage.canAcceptVehicle());
        assertThrows(IllegalStateException.class, () -> garage.addVehicle(new com.transporttycoon.model.vehicle.Bus("B1",0,0)));
    }

    @Test
    void buildRoadShouldMarkTileAsRoad() {
        GameMap gameMap = new GameMap(3, 3);
        fillWithPlainTiles(gameMap);

        assertTrue(gameMap.canBuildRoad(1, 1));
        gameMap.buildRoad(1, 1);

        assertTrue(gameMap.hasRoad(1, 1));
        assertFalse(gameMap.canBuildRoad(1, 1));
    }

    @Test
    void cannotBuildRoadOnWaterTile() {
        GameMap gameMap = new GameMap(2, 2);
        gameMap.setTile(0, 0, new WaterTile(0, 0));

        assertFalse(gameMap.canBuildRoad(0, 0));
        assertThrows(IllegalArgumentException.class, () -> gameMap.buildRoad(0, 0));
    }

    @Test
    void cannotBuildRoadOnCityTile() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        City city = new City(2, 2, 3, 3, "TestCity");
        gameMap.addCity(city);

        assertFalse(gameMap.canBuildRoad(2, 2));
        assertFalse(gameMap.canBuildRoad(4, 4));
        assertTrue(gameMap.canBuildRoad(1, 1));
        assertTrue(gameMap.canBuildRoad(5, 5));
    }

    @Test
    void cannotBuildRoadOnFacilityTile() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        IndustrialFacility facility = new IndustrialFacility(
                3, 3, 2, 2, "Factory",
                EnumSet.of(GoodsType.COAL), Set.of());
        gameMap.addFacility(facility);

        assertFalse(gameMap.canBuildRoad(3, 3));
        assertFalse(gameMap.canBuildRoad(4, 4));
        assertTrue(gameMap.canBuildRoad(2, 2));
        assertTrue(gameMap.canBuildRoad(5, 5));
    }

    @Test
    void cannotBuildRoadOnStopTile() {
        GameMap gameMap = new GameMap(5, 5);
        fillWithPlainTiles(gameMap);
        Stop stop = new Stop("s1", "Stop1", 2, 2, StopType.NEUTRAL);
        gameMap.addStop(stop);

        assertFalse(gameMap.canBuildRoad(2, 2));
        assertTrue(gameMap.canBuildRoad(1, 1));
    }

    @Test
    void cannotPlaceGarageOnRoad() {
        GameMap gameMap = new GameMap(5, 5);
        fillWithPlainTiles(gameMap);
        gameMap.buildRoad(2, 2);

        assertFalse(gameMap.canPlaceGarage(2, 2));
    }

    @Test
    void cannotPlaceGarageOnCityTile() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        City city = new City(3, 3, 2, 2, "CityG");
        gameMap.addCity(city);

        assertFalse(gameMap.canPlaceGarage(3, 3));
        assertTrue(gameMap.canPlaceGarage(2, 2));
    }

    @Test
    void cannotPlaceGarageOnFacilityTile() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        IndustrialFacility facility = new IndustrialFacility(
                1, 1, 2, 2, "Mine",
                EnumSet.of(GoodsType.COAL), Set.of());
        gameMap.addFacility(facility);

        assertFalse(gameMap.canPlaceGarage(1, 1));
        assertTrue(gameMap.canPlaceGarage(0, 0));
    }

    @Test
    void cannotPlaceGarageOnStopTile() {
        GameMap gameMap = new GameMap(5, 5);
        fillWithPlainTiles(gameMap);
        Stop stop = new Stop("s2", "Stop2", 1, 1, StopType.NEUTRAL);
        gameMap.addStop(stop);

        assertFalse(gameMap.canPlaceGarage(1, 1));
    }

    @Test
    void cannotPlaceStopOnRoad() {
        GameMap gameMap = new GameMap(5, 5);
        fillWithPlainTiles(gameMap);
        gameMap.buildRoad(3, 3);

        assertFalse(gameMap.canPlaceStop(3, 3));
    }

    @Test
    void cannotPlaceStopOnGarageTile() {
        GameMap gameMap = new GameMap(5, 5);
        fillWithPlainTiles(gameMap);
        Garage garage = new Garage("G2", 2, 2, 5);
        gameMap.placeGarage(garage);

        assertFalse(gameMap.canPlaceStop(2, 2));
    }

    @Test
    void cannotPlaceStopOnCityTile() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        City city = new City(4, 4, 2, 2, "CityS");
        gameMap.addCity(city);

        assertFalse(gameMap.canPlaceStop(4, 4));
        assertTrue(gameMap.canPlaceStop(3, 3));
    }

    @Test
    void cannotPlaceStopOnFacilityTile() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        IndustrialFacility facility = new IndustrialFacility(
                5, 5, 2, 2, "Mill",
                EnumSet.of(GoodsType.FOOD), Set.of());
        gameMap.addFacility(facility);

        assertFalse(gameMap.canPlaceStop(5, 5));
        assertTrue(gameMap.canPlaceStop(4, 4));
    }

    @Test
    void isTileOccupiedReturnsFalseForEmptyTile() {
        GameMap gameMap = new GameMap(5, 5);
        fillWithPlainTiles(gameMap);

        assertFalse(gameMap.isTileOccupied(2, 2));
    }

    @Test
    void isTileOccupiedReturnsTrueForAllStructureTypes() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);

        Garage garage = new Garage("G3", 0, 0, 5);
        gameMap.placeGarage(garage);
        assertTrue(gameMap.isTileOccupied(0, 0));

        Stop stop = new Stop("s3", "Stop3", 1, 0, StopType.NEUTRAL);
        gameMap.addStop(stop);
        assertTrue(gameMap.isTileOccupied(1, 0));

        City city = new City(3, 3, 2, 2, "OccCity");
        gameMap.addCity(city);
        assertTrue(gameMap.isTileOccupied(3, 3));
        assertTrue(gameMap.isTileOccupied(4, 4));

        IndustrialFacility facility = new IndustrialFacility(
                6, 6, 2, 2, "OccFac",
                EnumSet.of(GoodsType.STEEL), Set.of());
        gameMap.addFacility(facility);
        assertTrue(gameMap.isTileOccupied(6, 6));
        assertTrue(gameMap.isTileOccupied(7, 7));
    }

    private static void fillWithPlainTiles(GameMap gameMap) {
        for (int y = 0; y < gameMap.getHeight(); y++) {
            for (int x = 0; x < gameMap.getWidth(); x++) {
                gameMap.setTile(x, y, new PlainTile(x, y));
            }
        }
    }
}