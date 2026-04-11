package com.transporttycoon.engine;

import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleType;
import com.transporttycoon.service.DeliveryIncomeCalculator;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Connects successful stop-arrival deliveries to player economy rewards.
 */
public class DeliveryRewardConnector {
    private final Player player;
    private final DeliveryIncomeCalculator incomeCalculator;
    private final Runnable onMoneyChanged;
    private final Map<String, Stop> lastStopByVehicle = new ConcurrentHashMap<>();

    public DeliveryRewardConnector(Player player, DeliveryIncomeCalculator incomeCalculator, Runnable onMoneyChanged) {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
        if (incomeCalculator == null) {
            throw new IllegalArgumentException("Delivery income calculator cannot be null");
        }
        this.player = player;
        this.incomeCalculator = incomeCalculator;
        this.onMoneyChanged = onMoneyChanged;
    }

    /**
     * Handles a stop-arrival event and applies reward when delivery is successful.
     */
    public DeliveryIncomeCalculator.DeliveryOutcome onStopArrival(Vehicle vehicle, Stop stop) {
        if (vehicle == null || stop == null) {
            return DeliveryIncomeCalculator.DeliveryOutcome.none();
        }

        Stop previousStop = lastStopByVehicle.put(vehicle.getId(), stop);

        if (!isRewardableDestination(stop)) {
            return DeliveryIncomeCalculator.DeliveryOutcome.none();
        }

        int requestedUnloadAmount = vehicle.getCurrentLoad();
        if (requestedUnloadAmount <= 0) {
            return DeliveryIncomeCalculator.DeliveryOutcome.none();
        }

        int unloadedAmount = vehicle.unload(requestedUnloadAmount);
        if (unloadedAmount <= 0) {
            return DeliveryIncomeCalculator.DeliveryOutcome.none();
        }

        GoodsType deliveredType = inferDeliveredType(vehicle);
        double distanceTiles = previousStop != null ? previousStop.distanceTo(stop) : 0.0;
        double income = calculateRewardForStopType(stop.getType(), deliveredType, unloadedAmount, distanceTiles);

        if (income <= 0.0) {
            return DeliveryIncomeCalculator.DeliveryOutcome.none();
        }

        player.addMoney(income);
        if (onMoneyChanged != null) {
            onMoneyChanged.run();
        }

        return new DeliveryIncomeCalculator.DeliveryOutcome(unloadedAmount, income);
    }

    private boolean isRewardableDestination(Stop stop) {
        StopType type = stop.getType();
        return type == StopType.DEMAND || type == StopType.NEUTRAL;
    }

    private GoodsType inferDeliveredType(Vehicle vehicle) {
        return vehicle.getType() == VehicleType.BUS ? GoodsType.PASSENGERS : GoodsType.FOOD;
    }

    private double calculateRewardForStopType(
            StopType stopType,
            GoodsType deliveredType,
            int deliveredAmount,
            double distanceTiles
    ) {
        if (stopType == StopType.DEMAND) {
            return incomeCalculator.calculateCityDeliveryIncome(deliveredType, deliveredAmount, distanceTiles);
        }
        return incomeCalculator.calculateFacilityDeliveryIncome(deliveredType, deliveredAmount, distanceTiles);
    }
}
