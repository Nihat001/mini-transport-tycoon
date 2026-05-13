package com.transporttycoon.service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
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
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.model.tile.TileType;
import com.transporttycoon.model.tile.WaterTile;
import com.transporttycoon.model.vehicle.Vehicle;

/**
 * Converts the running game model into a serializable save snapshot.
 *
 * <p>The service reads model objects only and produces immutable save DTOs.
 * JavaFX state and transient rendering details are intentionally excluded so
 * the saved game remains independent from the UI layer.</p>
 */
public class SaveGameStateCaptureService {

    /**
     * Captures the current map, economy, routes, vehicles, and simulation flags.
     *
     * @param gameMap active game map to snapshot
     * @param player player whose money should be saved
     * @param simulationRunning whether the simulation was running at save time
     * @param simulationSpeedMultiplier current simulation speed multiplier; unsupported values are normalized to 1
     * @return serializable saved game state
     */
    public SavedGameState capture(
            GameMap gameMap,
            Player player,
            boolean simulationRunning,
            int simulationSpeedMultiplier) {
        int width = gameMap.getWidth();
        int height = gameMap.getHeight();

        TileState[][] tiles = new TileState[height][width];
        boolean[][] roads = new boolean[height][width];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Tile tile = gameMap.getTile(x, y);
                tiles[y][x] = captureTileState(tile);
                roads[y][x] = gameMap.hasRoad(x, y);
            }
        }

        Map<String, StopState> stopStatesById = new LinkedHashMap<>();
        for (Stop stop : gameMap.getStops()) {
            StopState stopState = captureStopState(stop);
            stopStatesById.putIfAbsent(stopState.id(), stopState);
        }

        List<RouteState> routeStates = new ArrayList<>();
        for (Route route : gameMap.getRoutes()) {
            List<StopState> routeStopStates = new ArrayList<>();
            for (Stop stop : route.getStops()) {
                StopState stopState = captureStopState(stop);
                routeStopStates.add(stopState);
                stopStatesById.putIfAbsent(stopState.id(), stopState);
            }
            routeStates.add(new RouteState(
                    route.getId(),
                    route.getName(),
                    route.isCircular(),
                    routeStopStates));
        }

        return new SavedGameState(
                width,
                height,
                tiles,
                roads,
                new ArrayList<>(stopStatesById.values()),
                captureGarages(gameMap),
                captureCities(gameMap),
                captureFacilities(gameMap),
                routeStates,
                player.getMoney(),
                simulationRunning,
                normalizeSimulationSpeed(simulationSpeedMultiplier));
    }

    private List<GarageState> captureGarages(GameMap gameMap) {
        List<GarageState> garageStates = new ArrayList<>();
        for (Garage garage : gameMap.getGarages()) {
            List<VehicleState> vehicleStates = new ArrayList<>();
            for (Vehicle vehicle : garage.getStoredVehicles()) {
                vehicleStates.add(new VehicleState(
                        vehicle.getId(),
                        vehicle.getType(),
                        vehicle.getPositionX(),
                        vehicle.getPositionY(),
                        vehicle.getStatus(),
                        vehicle.getCurrentLoad(),
                        vehicle.getCargoType(),
                        vehicle.getAssignedRoute() != null ? vehicle.getAssignedRoute().getId() : null,
                        vehicle.getVehicleStopIndex(),
                        vehicle.getDwellTimeRemaining(),
                        vehicle.getRouteDirection(),
                        vehicle.getHomeGarageX(),
                        vehicle.getHomeGarageY(),
                        vehicle.isReturningToGarage(),
                        vehicle.getPurchaseYear()));
            }

            garageStates.add(new GarageState(
                    garage.getName(),
                    garage.getX(),
                    garage.getY(),
                    garage.getCapacity(),
                    vehicleStates));
        }
        return garageStates;
    }

    private List<CityState> captureCities(GameMap gameMap) {
        List<CityState> cityStates = new ArrayList<>();
        for (City city : gameMap.getCities()) {
            Map<GoodsType, Integer> maxDemandProfile = new EnumMap<>(GoodsType.class);
            maxDemandProfile.put(GoodsType.PASSENGERS, city.getMaxDemandFor(GoodsType.PASSENGERS));
            maxDemandProfile.put(GoodsType.FOOD, city.getMaxDemandFor(GoodsType.FOOD));
            maxDemandProfile.put(GoodsType.CONSUMER_GOODS, city.getMaxDemandFor(GoodsType.CONSUMER_GOODS));
            maxDemandProfile.put(GoodsType.STEEL, city.getMaxDemandFor(GoodsType.STEEL));

            Map<GoodsType, Double> demandIncreaseRates = new EnumMap<>(GoodsType.class);
            demandIncreaseRates.put(GoodsType.PASSENGERS, city.getDemandIncreaseRatePerSecond(GoodsType.PASSENGERS));
            demandIncreaseRates.put(GoodsType.FOOD, city.getDemandIncreaseRatePerSecond(GoodsType.FOOD));
            demandIncreaseRates.put(GoodsType.CONSUMER_GOODS, city.getDemandIncreaseRatePerSecond(GoodsType.CONSUMER_GOODS));
            demandIncreaseRates.put(GoodsType.STEEL, city.getDemandIncreaseRatePerSecond(GoodsType.STEEL));

            cityStates.add(new CityState(
                    city.getStartX(),
                    city.getStartY(),
                    city.getWidth(),
                    city.getHeight(),
                    city.getName(),
                    Map.copyOf(city.getDemandProfile()),
                    Map.copyOf(maxDemandProfile),
                    Map.copyOf(demandIncreaseRates)));
        }
        return cityStates;
    }

    private List<FacilityState> captureFacilities(GameMap gameMap) {
        List<FacilityState> facilityStates = new ArrayList<>();
        for (IndustrialFacility facility : gameMap.getFacilities()) {
            Map<GoodsType, Integer> consumedInventory = new EnumMap<>(GoodsType.class);
            Map<GoodsType, Double> consumptionRates = new EnumMap<>(GoodsType.class);
            Map<GoodsType, Integer> totalConsumed = new EnumMap<>(GoodsType.class);
            for (GoodsType goodsType : facility.getConsumedGoods()) {
                consumedInventory.put(goodsType, facility.getConsumedInventoryAmount(goodsType));
                consumptionRates.put(goodsType, facility.getConsumptionRatePerSecond(goodsType));
                totalConsumed.put(goodsType, facility.getTotalConsumedAmount(goodsType));
            }

            Map<GoodsType, Double> productionRates = new EnumMap<>(GoodsType.class);
            for (GoodsType goodsType : facility.getProducedGoods()) {
                productionRates.put(goodsType, facility.getProductionRatePerSecond(goodsType));
            }

            facilityStates.add(new FacilityState(
                    facility.getStartX(),
                    facility.getStartY(),
                    facility.getWidth(),
                    facility.getHeight(),
                    facility.getName(),
                    Set.copyOf(facility.getProducedGoods()),
                    Set.copyOf(facility.getConsumedGoods()),
                    Map.copyOf(facility.getStoredGoodsSnapshot()),
                    Map.copyOf(consumedInventory),
                    Map.copyOf(productionRates),
                    Map.copyOf(consumptionRates),
                    Map.copyOf(totalConsumed)));
        }
        return facilityStates;
    }

    private TileState captureTileState(Tile tile) {
        if (tile instanceof BridgeTile bridgeTile) {
            WaterTile originalWaterTile = bridgeTile.getOriginalWaterTile();
            return new TileState(
                    TileType.BRIDGE,
                    false,
                    bridgeTile.getBridgeType(),
                    bridgeTile.getSpanLength(),
                    originalWaterTile != null && originalWaterTile.isRiver());
        }
        if (tile instanceof WaterTile waterTile) {
            return new TileState(TileType.WATER, waterTile.isRiver(), null, 1, false);
        }
        return new TileState(tile != null ? tile.getTileType() : TileType.PLAIN, false, null, 1, false);
    }

    private StopState captureStopState(Stop stop) {
        return new StopState(
                stop.getId(),
                stop.getName(),
                stop.getPositionX(),
                stop.getPositionY(),
                stop.getType());
    }

    private int normalizeSimulationSpeed(int speedMultiplier) {
        return switch (speedMultiplier) {
            case 2 -> 2;
            case 4 -> 4;
            default -> 1;
        };
    }
}
