package com.transporttycoon.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.road.BridgeType;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.save.CityState;
import com.transporttycoon.model.save.FacilityState;
import com.transporttycoon.model.save.GarageState;
import com.transporttycoon.model.save.RouteState;
import com.transporttycoon.model.save.SavedGameState;
import com.transporttycoon.model.save.StopState;
import com.transporttycoon.model.save.TileState;
import com.transporttycoon.model.save.VehicleState;
import com.transporttycoon.model.tile.BridgeTile;
import com.transporttycoon.model.tile.ForestTile;
import com.transporttycoon.model.tile.PlainTile;
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.model.tile.WaterTile;
import com.transporttycoon.model.vehicle.Bus;
import com.transporttycoon.model.vehicle.Truck;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleStatus;
import com.transporttycoon.model.vehicle.VehicleType;

/**
 * Recreates the running game model from a validated save snapshot.
 *
 * <p>This service maps persistence DTOs back into domain objects. It assumes
 * callers have already validated the {@link SavedGameState}, and it keeps
 * recovery conservative by skipping garage placement that no longer fits the
 * restored terrain.</p>
 */
public class SaveGameRestoreService {

    /**
     * Restores a complete game map from a saved snapshot.
     *
     * <p>The method restores terrain, roads, cities, facilities, stops, routes,
     * garages, vehicles, vehicle route assignment, and movement state. Player
     * money and simulation run state are owned by callers and are not applied
     * directly to the returned map.</p>
     *
     * @param state validated saved game state
     * @return reconstructed game map
     */
    public GameMap restoreGameMap(SavedGameState state) {
        GameMap map = new GameMap(state.width(), state.height());

        for (int y = 0; y < state.height(); y++) {
            for (int x = 0; x < state.width(); x++) {
                map.setTile(x, y, createTileFromState(state.tiles()[y][x], x, y));
            }
        }

        for (int y = 0; y < state.height(); y++) {
            for (int x = 0; x < state.width(); x++) {
                if (state.roads()[y][x] && map.canBuildRoad(x, y)) {
                    map.buildRoad(x, y);
                }
            }
        }

        for (CityState cityState : state.cities()) {
            map.addCity(createCityFromState(cityState));
        }

        for (FacilityState facilityState : state.facilities()) {
            map.addFacility(createFacilityFromState(facilityState));
        }

        List<Garage> restoredGarages = new ArrayList<>();
        List<GarageState> restoredGarageStates = new ArrayList<>();
        for (GarageState garageState : state.garages()) {
            if (!map.canPlaceGarage(garageState.x(), garageState.y())) {
                continue;
            }

            Garage garage = new Garage(
                    garageState.name(),
                    garageState.x(),
                    garageState.y(),
                    garageState.capacity());

            map.placeGarage(garage);
            restoredGarages.add(garage);
            restoredGarageStates.add(garageState);
        }

        Map<String, Stop> stopById = new HashMap<>();
        for (StopState stopState : state.stops()) {
            Stop stop = createStopFromState(stopState);
            map.addStop(stop);
            stopById.put(stop.getId(), stop);
        }

        Map<String, Route> routeById = new HashMap<>();
        for (RouteState routeState : state.routes()) {
            Route route = createRouteFromState(routeState, stopById, map);
            map.addRoute(route);
            routeById.put(route.getId(), route);
        }

        for (int i = 0; i < restoredGarages.size(); i++) {
            Garage garage = restoredGarages.get(i);
            GarageState garageState = restoredGarageStates.get(i);
            for (VehicleState vehicleState : garageState.vehicles()) {
                if (!garage.canAcceptVehicle()) {
                    break;
                }
                Vehicle vehicle = createVehicleFromState(vehicleState);
                vehicle.setHomeGarage(vehicleState.homeGarageX(), vehicleState.homeGarageY());
                if (vehicleState.assignedRouteId() != null) {
                    Route assignedRoute = routeById.get(vehicleState.assignedRouteId());
                    if (assignedRoute != null) {
                        vehicle.setAssignedRoute(assignedRoute);
                        int stopIndex = Math.max(0, Math.min(vehicleState.vehicleStopIndex(), assignedRoute.getStopCount() - 1));
                        vehicle.setVehicleStopIndex(stopIndex);
                        vehicle.setRouteDirection(vehicleState.routeDirection());
                        vehicle.setDwellTimeRemaining(vehicleState.dwellTimeRemaining());
                        vehicle.setReturningToGarage(vehicleState.returningToGarage());
                    }
                }
                garage.addVehicle(vehicle);
            }
        }

        return map;
    }

    private City createCityFromState(CityState state) {
        City city = new City(state.startX(), state.startY(), state.width(), state.height(), state.name());
        for (Map.Entry<GoodsType, Integer> entry : state.maxDemandProfile().entrySet()) {
            city.setMaxDemandFor(entry.getKey(), entry.getValue());
        }
        for (Map.Entry<GoodsType, Integer> entry : state.demandProfile().entrySet()) {
            city.setDemandFor(entry.getKey(), entry.getValue());
        }
        for (Map.Entry<GoodsType, Double> entry : state.demandIncreaseRatePerSecond().entrySet()) {
            city.setDemandIncreaseRatePerSecond(entry.getKey(), entry.getValue());
        }
        return city;
    }

    private IndustrialFacility createFacilityFromState(FacilityState state) {
        IndustrialFacility facility = new IndustrialFacility(
                state.startX(),
                state.startY(),
                state.width(),
                state.height(),
                state.name(),
                state.producedGoods(),
                state.consumedGoods());

        for (Map.Entry<GoodsType, Double> entry : state.productionRatePerSecond().entrySet()) {
            facility.setProductionRatePerSecond(entry.getKey(), entry.getValue());
        }
        for (Map.Entry<GoodsType, Double> entry : state.consumptionRatePerSecond().entrySet()) {
            facility.setConsumptionRatePerSecond(entry.getKey(), entry.getValue());
        }
        for (Map.Entry<GoodsType, Integer> entry : state.storedGoods().entrySet()) {
            facility.setStoredAmount(entry.getKey(), entry.getValue());
        }
        for (Map.Entry<GoodsType, Integer> entry : state.consumedGoodsInventory().entrySet()) {
            facility.setConsumedInventoryAmount(entry.getKey(), entry.getValue());
        }
        return facility;
    }

    private Route createRouteFromState(RouteState state, Map<String, Stop> stopById, GameMap map) {
        Route route = new Route(state.id(), state.name(), state.isCircular());
        for (StopState stopState : state.stops()) {
            Stop stop = stopById.get(stopState.id());
            if (stop == null) {
                stop = createStopFromState(stopState);
                map.addStop(stop);
                stopById.put(stop.getId(), stop);
            }
            route.addStop(stop);
        }
        return route;
    }

    private Stop createStopFromState(StopState state) {
        return new Stop(state.id(), state.name(), state.positionX(), state.positionY(), state.type());
    }

    private Tile createTileFromState(TileState tileState, int x, int y) {
        if (tileState == null || tileState.tileType() == null) {
            return new PlainTile(x, y);
        }

        return switch (tileState.tileType()) {
            case PLAIN -> new PlainTile(x, y);
            case FOREST -> new ForestTile(x, y);
            case WATER -> {
                WaterTile waterTile = new WaterTile(x, y);
                waterTile.setIsRiver(tileState.waterRiver());
                yield waterTile;
            }
            case BRIDGE -> {
                WaterTile originalWaterTile = new WaterTile(x, y);
                originalWaterTile.setIsRiver(tileState.bridgeOriginalWaterRiver());
                BridgeType bridgeType = tileState.bridgeType() != null ? tileState.bridgeType() : BridgeType.STONE;
                int spanLength = Math.max(1, tileState.bridgeSpanLength());
                yield new BridgeTile(x, y, bridgeType, originalWaterTile, spanLength);
            }
        };
    }

    private Vehicle createVehicleFromState(VehicleState vehicleState) {
        Vehicle vehicle;
        if (vehicleState.type() == VehicleType.BUS) {
            vehicle = new Bus(vehicleState.id(), vehicleState.positionX(), vehicleState.positionY());
        } else {
            vehicle = new Truck(vehicleState.id(), vehicleState.positionX(), vehicleState.positionY());
        }

        vehicle.setPosition(vehicleState.positionX(), vehicleState.positionY());
        vehicle.setHomeGarage(vehicleState.homeGarageX(), vehicleState.homeGarageY());
        vehicle.setStatus(vehicleState.status() != null ? vehicleState.status() : VehicleStatus.IDLE);
        vehicle.setPurchaseYear(vehicleState.purchaseYear());

        int clampedLoad = Math.max(0, Math.min(vehicle.getCapacity(), vehicleState.currentLoad()));
        if (vehicleState.cargoType() != null) {
            vehicle.loadCargo(vehicleState.cargoType(), clampedLoad);
        } else {
            vehicle.setCurrentLoad(clampedLoad);
        }
        return vehicle;
    }
}
