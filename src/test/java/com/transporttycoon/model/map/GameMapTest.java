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

    // =========================================================================
    // M3-16 — Enforce occupied-area rules for cities and facilities
    // =========================================================================

    @Test
    void canPlaceCityOnBuildableTiles() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        City city = new City(2, 2, 3, 3, "TestCity");

        assertTrue(gameMap.canPlaceCity(city));
    }

    @Test
    void cannotPlaceCityOutOfBounds() {
        GameMap gameMap = new GameMap(5, 5);
        fillWithPlainTiles(gameMap);
        City city = new City(3, 3, 3, 3, "TooBig");

        assertFalse(gameMap.canPlaceCity(city));
    }

    @Test
    void cannotPlaceCityOnWaterTile() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        gameMap.setTile(3, 3, new WaterTile(3, 3));
        City city = new City(2, 2, 3, 3, "WaterCity");

        assertFalse(gameMap.canPlaceCity(city));
    }

    @Test
    void cannotPlaceCityOverlappingExistingCity() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        gameMap.addCity(new City(2, 2, 3, 3, "First"));
        City overlapping = new City(4, 4, 3, 3, "Second");

        assertFalse(gameMap.canPlaceCity(overlapping));
        assertThrows(IllegalArgumentException.class, () -> gameMap.addCity(overlapping));
    }

    @Test
    void cannotPlaceCityOverlappingFacility() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        IndustrialFacility facility = new IndustrialFacility(
                3, 3, 2, 2, "Factory", EnumSet.of(GoodsType.COAL), Set.of());
        gameMap.addFacility(facility);
        City city = new City(4, 4, 3, 3, "OverlapCity");

        assertFalse(gameMap.canPlaceCity(city));
    }

    @Test
    void cannotPlaceCityOnRoad() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        gameMap.buildRoad(3, 3);
        City city = new City(2, 2, 3, 3, "RoadCity");

        assertFalse(gameMap.canPlaceCity(city));
    }

    @Test
    void cannotPlaceCityOnGarage() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        gameMap.placeGarage(new Garage("G1", 3, 3, 5));
        City city = new City(2, 2, 3, 3, "GarageCity");

        assertFalse(gameMap.canPlaceCity(city));
    }

    @Test
    void cannotPlaceCityOnStop() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        gameMap.addStop(new Stop("s1", "Stop1", 3, 3, StopType.NEUTRAL));
        City city = new City(2, 2, 3, 3, "StopCity");

        assertFalse(gameMap.canPlaceCity(city));
    }

    @Test
    void canPlaceFacilityOnBuildableTiles() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        IndustrialFacility facility = new IndustrialFacility(
                1, 1, 2, 2, "Mine", EnumSet.of(GoodsType.COAL), Set.of());

        assertTrue(gameMap.canPlaceFacility(facility));
    }

    @Test
    void cannotPlaceFacilityOutOfBounds() {
        GameMap gameMap = new GameMap(5, 5);
        fillWithPlainTiles(gameMap);
        IndustrialFacility facility = new IndustrialFacility(
                4, 4, 2, 2, "Edge", EnumSet.of(GoodsType.COAL), Set.of());

        assertFalse(gameMap.canPlaceFacility(facility));
    }

    @Test
    void cannotPlaceFacilityOverlappingCity() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        gameMap.addCity(new City(3, 3, 3, 3, "BlockCity"));
        IndustrialFacility facility = new IndustrialFacility(
                4, 4, 2, 2, "OverlapFac", EnumSet.of(GoodsType.COAL), Set.of());

        assertFalse(gameMap.canPlaceFacility(facility));
        assertThrows(IllegalArgumentException.class, () -> gameMap.addFacility(facility));
    }

    @Test
    void cannotPlaceFacilityOverlappingFacility() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        gameMap.addFacility(new IndustrialFacility(
                2, 2, 3, 3, "First", EnumSet.of(GoodsType.COAL), Set.of()));
        IndustrialFacility second = new IndustrialFacility(
                4, 4, 2, 2, "Second", EnumSet.of(GoodsType.STEEL), Set.of());

        assertFalse(gameMap.canPlaceFacility(second));
    }

    @Test
    void cannotPlaceFacilityOnRoad() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        gameMap.buildRoad(2, 2);
        IndustrialFacility facility = new IndustrialFacility(
                1, 1, 3, 3, "RoadFac", EnumSet.of(GoodsType.COAL), Set.of());

        assertFalse(gameMap.canPlaceFacility(facility));
    }

    @Test
    void adjacentCitiesAndFacilitiesCanCoexist() {
        GameMap gameMap = new GameMap(10, 10);
        fillWithPlainTiles(gameMap);
        gameMap.addCity(new City(0, 0, 3, 3, "CityA"));
        City adjacent = new City(3, 0, 3, 3, "CityB");

        assertTrue(gameMap.canPlaceCity(adjacent));
        gameMap.addCity(adjacent);

        IndustrialFacility facility = new IndustrialFacility(
                6, 0, 2, 2, "FacC", EnumSet.of(GoodsType.COAL), Set.of());
        assertTrue(gameMap.canPlaceFacility(facility));
        gameMap.addFacility(facility);
    }

    @Test
    void cityOverlapsFacilityCrossType() {
        City city = new City(0, 0, 3, 3, "C");
        IndustrialFacility facility = new IndustrialFacility(
                2, 2, 2, 2, "F", EnumSet.of(GoodsType.COAL), Set.of());

        assertTrue(city.overlaps(facility));
        assertTrue(facility.overlaps(city));
    }

    @Test
    void nonOverlappingCityAndFacility() {
        City city = new City(0, 0, 3, 3, "C");
        IndustrialFacility facility = new IndustrialFacility(
                5, 5, 2, 2, "F", EnumSet.of(GoodsType.COAL), Set.of());

        assertFalse(city.overlaps(facility));
        assertFalse(facility.overlaps(city));
    }

    // =========================================================================
    // M3-21 — Occupied tile checks for roads, garages, stops
    // =========================================================================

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
        City city = new City(3, 3, 3, 3, "CityG");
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
        City city = new City(4, 4, 3, 3, "CityS");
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

        City city = new City(3, 3, 3, 3, "OccCity");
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
