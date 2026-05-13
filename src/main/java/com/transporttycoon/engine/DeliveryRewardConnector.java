package com.transporttycoon.engine;

import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleType;
import com.transporttycoon.service.DeliveryIncomeCalculator;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Connects successful stop-arrival deliveries to player economy rewards.
 *
 * <p>The movement updater calls this connector when a vehicle reaches a stop.
 * The connector handles unloading, loading the next cargo when possible,
 * crediting delivery income, charging route-leg running costs, and notifying
 * the UI through the optional money-changed callback.</p>
 */
public class DeliveryRewardConnector {
    private final Player player;
    private final DeliveryIncomeCalculator incomeCalculator;
    private final Runnable onMoneyChanged;
    private final GameMap gameMap;
    private final RouteEconomyTracker routeEconomyTracker;
    private final Map<String, Stop> lastStopByVehicle = new ConcurrentHashMap<>();

    /**
     * Creates a connector that uses legacy stop-type delivery behavior.
     *
     * @param player player whose money is updated
     * @param incomeCalculator income calculator used for delivery rewards
     * @param onMoneyChanged callback invoked after money changes, or {@code null}
     */
    public DeliveryRewardConnector(Player player, DeliveryIncomeCalculator incomeCalculator, Runnable onMoneyChanged) {
        this(player, incomeCalculator, onMoneyChanged, null, null);
    }

    /**
     * Creates a connector that can resolve nearby cities and facilities from the map.
     *
     * @param player player whose money is updated
     * @param incomeCalculator income calculator used for delivery rewards
     * @param onMoneyChanged callback invoked after money changes, or {@code null}
     * @param gameMap map used to locate delivery destinations adjacent to stops
     */
    public DeliveryRewardConnector(
            Player player,
            DeliveryIncomeCalculator incomeCalculator,
            Runnable onMoneyChanged,
            GameMap gameMap
    ) {
        this(player, incomeCalculator, onMoneyChanged, gameMap, null);
    }

    /**
     * Creates a connector with optional per-route economy tracking.
     *
     * @param player player whose money is updated
     * @param incomeCalculator income calculator used for delivery rewards
     * @param onMoneyChanged callback invoked after money changes, or {@code null}
     * @param gameMap map used to locate delivery destinations adjacent to stops
     * @param routeEconomyTracker tracker for per-route income and running costs, or {@code null}
     * @throws IllegalArgumentException if player or incomeCalculator is {@code null}
     */
    public DeliveryRewardConnector(
            Player player,
            DeliveryIncomeCalculator incomeCalculator,
            Runnable onMoneyChanged,
            GameMap gameMap,
            RouteEconomyTracker routeEconomyTracker
    ) {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
        if (incomeCalculator == null) {
            throw new IllegalArgumentException("Delivery income calculator cannot be null");
        }
        this.player = player;
        this.incomeCalculator = incomeCalculator;
        this.onMoneyChanged = onMoneyChanged;
        this.gameMap = gameMap;
        this.routeEconomyTracker = routeEconomyTracker;
    }

    /**
     * Handles a stop-arrival event and applies reward when delivery is successful.
     *
     * @param vehicle vehicle that reached the stop
     * @param stop reached stop
     * @return delivery outcome for this stop arrival
     */
    public DeliveryIncomeCalculator.DeliveryOutcome onStopArrival(Vehicle vehicle, Stop stop) {
        return onStopArrival(vehicle, stop, Double.NaN);
    }

    /**
     * Handles a stop-arrival event and applies delivery reward plus one
     * distance-based running cost for the completed route leg.
     *
     * @param vehicle vehicle that reached the stop
     * @param stop reached stop
     * @param travelledDistanceTiles completed route-leg distance, or {@link Double#NaN} to derive it from stops
     * @return delivery outcome for this stop arrival
     */
    public DeliveryIncomeCalculator.DeliveryOutcome onStopArrival(
            Vehicle vehicle,
            Stop stop,
            double travelledDistanceTiles
    ) {
        if (vehicle == null || stop == null) {
            return DeliveryIncomeCalculator.DeliveryOutcome.none();
        }

        Stop previousStop = lastStopByVehicle.put(vehicle.getId(), stop);
        double distanceTiles = resolveTravelledDistance(previousStop, stop, travelledDistanceTiles);

        DeliveryIncomeCalculator.DeliveryOutcome deliveryOutcome = tryUnloadAtStop(vehicle, stop, distanceTiles);
        if (deliveryOutcome.successful() && routeEconomyTracker != null) {
            routeEconomyTracker.recordDelivery(vehicle.getAssignedRoute(), vehicle, deliveryOutcome.income());
        }
        tryLoadAtStop(vehicle, stop);

        double runningCost = chargeArrivalRunningCost(vehicle, distanceTiles);
        if (runningCost > 0.0 && routeEconomyTracker != null) {
            routeEconomyTracker.recordRunningCost(vehicle.getAssignedRoute(), vehicle, runningCost);
        }

        if ((deliveryOutcome.successful() || runningCost > 0.0) && onMoneyChanged != null) {
            onMoneyChanged.run();
        }

        return deliveryOutcome.successful()
                ? deliveryOutcome
                : DeliveryIncomeCalculator.DeliveryOutcome.none();
    }

    private DeliveryIncomeCalculator.DeliveryOutcome tryUnloadAtStop(Vehicle vehicle, Stop stop, double distanceTiles) {
        int requestedUnloadAmount = vehicle.getCurrentLoad();
        if (requestedUnloadAmount <= 0) {
            return DeliveryIncomeCalculator.DeliveryOutcome.none();
        }

        GoodsType deliveredType = inferDeliveredType(vehicle);

        if (gameMap == null) {
            return processLegacyStopDelivery(vehicle, stop, deliveredType, requestedUnloadAmount, distanceTiles);
        }

        Optional<IndustrialFacility> facility = findFacilityForStop(stop);
        if (facility.isPresent() && facility.get().getConsumedGoods().contains(deliveredType)) {
            DeliveryIncomeCalculator.DeliveryOutcome outcome = incomeCalculator.processFacilityDelivery(
                    player, vehicle, facility.get(), deliveredType, requestedUnloadAmount, distanceTiles);
            if (outcome.successful()) {
                facility.get().applyFacilityTick(1.0);
            }
            return outcome;
        }

        Optional<City> city = findCityForStop(stop);
        if (city.isPresent() && city.get().supportsDemandFor(deliveredType)) {
            return incomeCalculator.processCityDelivery(
                    player, vehicle, city.get(), deliveredType, requestedUnloadAmount, distanceTiles);
        }

        return DeliveryIncomeCalculator.DeliveryOutcome.none();
    }

    private double resolveTravelledDistance(Stop previousStop, Stop stop, double travelledDistanceTiles) {
        if (Double.isFinite(travelledDistanceTiles) && travelledDistanceTiles >= 0.0) {
            return travelledDistanceTiles;
        }
        return previousStop != null ? previousStop.distanceTo(stop) : 0.0;
    }

    private double chargeArrivalRunningCost(Vehicle vehicle, double distanceTiles) {
        if (vehicle == null || distanceTiles <= 0.0) {
            return 0.0;
        }

        double runningCost = Math.ceil(vehicle.getType().getRunningCostPerTile() * distanceTiles);
        if (runningCost <= 0.0) {
            return 0.0;
        }

        double charged = Math.min(player.getMoney(), runningCost);
        if (charged <= 0.0) {
            return 0.0;
        }

        player.spendMoney(charged);
        return charged;
    }

    private DeliveryIncomeCalculator.DeliveryOutcome processLegacyStopDelivery(
            Vehicle vehicle,
            Stop stop,
            GoodsType deliveredType,
            int requestedUnloadAmount,
            double distanceTiles
    ) {
        if (stop.getType() != StopType.DEMAND && stop.getType() != StopType.NEUTRAL) {
            return DeliveryIncomeCalculator.DeliveryOutcome.none();
        }

        int unloadedAmount = vehicle.unload(requestedUnloadAmount);
        if (unloadedAmount <= 0) {
            return DeliveryIncomeCalculator.DeliveryOutcome.none();
        }

        double income = stop.getType() == StopType.DEMAND
                ? incomeCalculator.calculateCityDeliveryIncome(deliveredType, unloadedAmount, distanceTiles)
                : incomeCalculator.calculateFacilityDeliveryIncome(deliveredType, unloadedAmount, distanceTiles);
        if (income <= 0.0) {
            return DeliveryIncomeCalculator.DeliveryOutcome.none();
        }

        player.addMoney(income);
        return new DeliveryIncomeCalculator.DeliveryOutcome(unloadedAmount, income);
    }

    private void tryLoadAtStop(Vehicle vehicle, Stop stop) {
        if (vehicle.getCurrentLoad() > 0) {
            return;
        }

        Optional<IndustrialFacility> facility = findFacilityForStop(stop);
        if (facility.isPresent()) {
            loadFromFacility(vehicle, facility.get());
            return;
        }

        Optional<City> city = findCityForStop(stop);
        if (city.isPresent() && vehicle.getType() == VehicleType.BUS) {
            vehicle.loadCargo(GoodsType.PASSENGERS, vehicle.getCapacity());
        }
    }

    private void loadFromFacility(Vehicle vehicle, IndustrialFacility facility) {
        for (GoodsType goodsType : preferredLoadingOrder(facility)) {
            int available = facility.getStoredAmount(goodsType);
            if (available <= 0) {
                continue;
            }
            int loaded = vehicle.loadCargo(goodsType, Math.min(vehicle.getCapacity(), available));
            if (loaded > 0) {
                facility.takeProducedGoods(goodsType, loaded);
                return;
            }
        }
    }

    private Iterable<GoodsType> preferredLoadingOrder(IndustrialFacility facility) {
        if (facility.getProducedGoods().contains(GoodsType.CONSUMER_GOODS)) {
            return java.util.List.of(GoodsType.CONSUMER_GOODS);
        }
        return facility.getProducedGoods();
    }

    private GoodsType inferDeliveredType(Vehicle vehicle) {
        GoodsType cargoType = vehicle.getCargoType();
        if (cargoType != null) {
            return cargoType;
        }
        return vehicle.getType() == VehicleType.BUS ? GoodsType.PASSENGERS : GoodsType.FOOD;
    }

    private Optional<City> findCityForStop(Stop stop) {
        if (gameMap == null || stop == null) {
            return Optional.empty();
        }
        int stopX = (int) Math.floor(stop.getPositionX());
        int stopY = (int) Math.floor(stop.getPositionY());
        return gameMap.getCities().stream()
                .filter(city -> isAtOrAdjacentTo(stopX, stopY, city.getStartX(), city.getStartY(), city.getWidth(), city.getHeight()))
                .findFirst();
    }

    private Optional<IndustrialFacility> findFacilityForStop(Stop stop) {
        if (gameMap == null || stop == null) {
            return Optional.empty();
        }
        int stopX = (int) Math.floor(stop.getPositionX());
        int stopY = (int) Math.floor(stop.getPositionY());
        return gameMap.getFacilities().stream()
                .filter(facility -> isAtOrAdjacentTo(stopX, stopY, facility.getStartX(), facility.getStartY(), facility.getWidth(), facility.getHeight()))
                .findFirst();
    }

    private boolean isAtOrAdjacentTo(int x, int y, int startX, int startY, int width, int height) {
        return x >= startX - 1
                && x <= startX + width
                && y >= startY - 1
                && y <= startY + height;
    }
}
