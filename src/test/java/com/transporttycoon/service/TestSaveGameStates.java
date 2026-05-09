package com.transporttycoon.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.transporttycoon.MainApp;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.road.BridgeType;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.tile.TileType;
import com.transporttycoon.model.vehicle.VehicleStatus;
import com.transporttycoon.model.vehicle.VehicleType;

final class TestSaveGameStates {
    private TestSaveGameStates() {
    }

    static MainApp.SavedGameState richState() {
        MainApp.TileState[][] tiles = new MainApp.TileState[][] {
                {
                        tile(TileType.PLAIN),
                        new MainApp.TileState(TileType.WATER, true, null, 1, false),
                        tile(TileType.FOREST),
                        tile(TileType.PLAIN)
                },
                {
                        tile(TileType.PLAIN),
                        new MainApp.TileState(TileType.BRIDGE, false, BridgeType.STEEL, 3, true),
                        tile(TileType.PLAIN),
                        tile(TileType.FOREST)
                },
                {
                        tile(TileType.WATER),
                        tile(TileType.PLAIN),
                        tile(TileType.PLAIN),
                        tile(TileType.PLAIN)
                }
        };
        boolean[][] roads = new boolean[][] {
                { true, false, false, false },
                { true, true, true, false },
                { false, false, true, true }
        };

        MainApp.StopState factoryStop = new MainApp.StopState("stop-factory", "Factory Stop", 1.0, 1.0, StopType.SUPPLY);
        MainApp.StopState cityStop = new MainApp.StopState("stop-city", "City Stop", 3.0, 2.0, StopType.DEMAND);
        MainApp.RouteState route = new MainApp.RouteState(
                "route-1",
                "Factory to City",
                true,
                List.of(factoryStop, cityStop));
        MainApp.VehicleState vehicle = new MainApp.VehicleState(
                "vehicle-1",
                VehicleType.TRUCK,
                1.5,
                1.0,
                VehicleStatus.MOVING,
                42,
                GoodsType.STEEL,
                route.id(),
                1,
                2.5,
                -1,
                0.0,
                0.0,
                false);
        MainApp.GarageState garage = new MainApp.GarageState(
                "Main Garage",
                0,
                0,
                5,
                List.of(vehicle));

        MainApp.CityState city = new MainApp.CityState(
                2,
                1,
                2,
                2,
                "Budapest",
                intMap(GoodsType.PASSENGERS, 80, GoodsType.STEEL, 12),
                intMap(GoodsType.PASSENGERS, 200, GoodsType.STEEL, 60),
                doubleMap(GoodsType.PASSENGERS, 1.5, GoodsType.STEEL, 0.25));

        MainApp.FacilityState facility = new MainApp.FacilityState(
                0,
                1,
                2,
                1,
                "Steel Mill",
                Set.of(GoodsType.STEEL),
                Set.of(GoodsType.COAL, GoodsType.CONSUMER_GOODS),
                intMap(GoodsType.STEEL, 70, GoodsType.COAL, 10),
                intMap(GoodsType.COAL, 5, GoodsType.CONSUMER_GOODS, 7),
                doubleMap(GoodsType.STEEL, 0.75),
                doubleMap(GoodsType.COAL, 0.5, GoodsType.CONSUMER_GOODS, 0.5),
                intMap(GoodsType.COAL, 25, GoodsType.CONSUMER_GOODS, 30));

        return new MainApp.SavedGameState(
                4,
                3,
                tiles,
                roads,
                List.of(factoryStop, cityStop),
                List.of(garage),
                List.of(city),
                List.of(facility),
                List.of(route),
                9876.5,
                true,
                4);
    }

    static MainApp.SavedGameState minimalState() {
        return new MainApp.SavedGameState(
                1,
                1,
                new MainApp.TileState[][] { { tile(TileType.PLAIN) } },
                new boolean[][] { { false } },
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                1000.0,
                false,
                1);
    }

    private static MainApp.TileState tile(TileType type) {
        return new MainApp.TileState(type, false, null, 1, false);
    }

    private static Map<GoodsType, Integer> intMap(GoodsType key, int value) {
        Map<GoodsType, Integer> map = new EnumMap<>(GoodsType.class);
        map.put(key, value);
        return Map.copyOf(map);
    }

    private static Map<GoodsType, Integer> intMap(GoodsType key1, int value1, GoodsType key2, int value2) {
        Map<GoodsType, Integer> map = new EnumMap<>(GoodsType.class);
        map.put(key1, value1);
        map.put(key2, value2);
        return Map.copyOf(map);
    }

    private static Map<GoodsType, Double> doubleMap(GoodsType key, double value) {
        Map<GoodsType, Double> map = new EnumMap<>(GoodsType.class);
        map.put(key, value);
        return Map.copyOf(map);
    }

    private static Map<GoodsType, Double> doubleMap(GoodsType key1, double value1, GoodsType key2, double value2) {
        Map<GoodsType, Double> map = new EnumMap<>(GoodsType.class);
        map.put(key1, value1);
        map.put(key2, value2);
        return Map.copyOf(map);
    }
}
