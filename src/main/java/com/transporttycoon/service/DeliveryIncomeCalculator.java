package com.transporttycoon.service;

import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.vehicle.Vehicle;

/**
 * @author Nihat Masimli 
 * Calculates and applies income from successful delivery events.
 *
 * <p>This class is intentionally focused on delivery income only. It does not
 * handle maintenance, bankruptcy, route changes, or demand simulation loops.</p>
 */
public class DeliveryIncomeCalculator {
    private static final double PASSENGER_UNIT_PRICE = 8.0;
    private static final double RAW_MATERIAL_UNIT_PRICE = 10.0;
    private static final double FINISHED_GOODS_UNIT_PRICE = 14.0;

    private static final double DISTANCE_FACTOR_PER_TILE = 0.02;
    private static final double DISTANCE_CAP_TILES = 20.0;

    private static final double CITY_DESTINATION_BONUS = 1.2;
    private static final double DEFAULT_DESTINATION_BONUS = 1.0;

    /**
     * Processes a delivery from a vehicle into a city.
     *
     * <p>The method unloads cargo accepted by the city, returns rejected cargo
     * to the vehicle, and credits player income for the accepted amount.</p>
     *
     * @param player player receiving delivery income
     * @param vehicle vehicle carrying the delivered cargo
     * @param city destination city
     * @param cargoType type of cargo being delivered
     * @param requestedUnloadAmount maximum amount to unload
     * @param distanceTiles travelled route-leg distance used for income scaling
     * @return delivery outcome with delivered units and earned income
     */
    public DeliveryOutcome processCityDelivery(
            Player player,
            Vehicle vehicle,
            City city,
            GoodsType cargoType,
            int requestedUnloadAmount,
            double distanceTiles
    ) {
        if (!isBaseInputValid(player, vehicle, cargoType, requestedUnloadAmount) || city == null) {
            return DeliveryOutcome.none();
        }
        if (!city.supportsDemandFor(cargoType)) {
            return DeliveryOutcome.none();
        }

        int unloaded = vehicle.unload(requestedUnloadAmount);
        if (unloaded <= 0) {
            return DeliveryOutcome.none();
        }

        int accepted = city.deliverGoods(cargoType, unloaded);
        int rejected = unloaded - accepted;
        if (rejected > 0) {
            vehicle.loadCargo(cargoType, rejected);
        }

        return creditIncome(player, cargoType, accepted, distanceTiles, CITY_DESTINATION_BONUS);
    }

    /**
     * Processes a delivery from a vehicle into an industrial facility.
     *
     * <p>The method unloads only cargo types consumed by the facility, restores
     * any rejected units to the vehicle, and credits the player for accepted
     * units.</p>
     *
     * @param player player receiving delivery income
     * @param vehicle vehicle carrying the delivered cargo
     * @param facility destination facility
     * @param cargoType type of cargo being delivered
     * @param requestedUnloadAmount maximum amount to unload
     * @param distanceTiles travelled route-leg distance used for income scaling
     * @return delivery outcome with delivered units and earned income
     */
    public DeliveryOutcome processFacilityDelivery(
            Player player,
            Vehicle vehicle,
            IndustrialFacility facility,
            GoodsType cargoType,
            int requestedUnloadAmount,
            double distanceTiles
    ) {
        if (!isBaseInputValid(player, vehicle, cargoType, requestedUnloadAmount) || facility == null) {
            return DeliveryOutcome.none();
        }
        if (!facility.getConsumedGoods().contains(cargoType)) {
            return DeliveryOutcome.none();
        }

        int unloaded = vehicle.unload(requestedUnloadAmount);
        if (unloaded <= 0) {
            return DeliveryOutcome.none();
        }

        int accepted = facility.supplyConsumedGoods(cargoType, unloaded);
        int rejected = unloaded - accepted;
        if (rejected > 0) {
            vehicle.loadCargo(cargoType, rejected);
        }

        return creditIncome(player, cargoType, accepted, distanceTiles, DEFAULT_DESTINATION_BONUS);
    }

    /**
     * Calculates city delivery income without mutating player, vehicle, or city state.
     *
     * @param cargoType delivered cargo type
     * @param deliveredAmount amount accepted by the destination
     * @param distanceTiles travelled route-leg distance
     * @return calculated income, or {@code 0.0} for invalid input
     */
    public double calculateCityDeliveryIncome(GoodsType cargoType, int deliveredAmount, double distanceTiles) {
        return calculateIncome(cargoType, deliveredAmount, distanceTiles, CITY_DESTINATION_BONUS);
    }

    /**
     * Calculates facility delivery income without mutating player, vehicle, or facility state.
     *
     * @param cargoType delivered cargo type
     * @param deliveredAmount amount accepted by the destination
     * @param distanceTiles travelled route-leg distance
     * @return calculated income, or {@code 0.0} for invalid input
     */
    public double calculateFacilityDeliveryIncome(GoodsType cargoType, int deliveredAmount, double distanceTiles) {
        return calculateIncome(cargoType, deliveredAmount, distanceTiles, DEFAULT_DESTINATION_BONUS);
    }

    /**
     * Deterministic delivery income formula:
     * income = deliveredAmount * baseUnitPrice * distanceMultiplier * destinationBonus
     *
     * @param cargoType delivered cargo type
     * @param deliveredAmount amount accepted by the destination
     * @param distanceTiles travelled route-leg distance; negative values are treated as zero
     * @param destinationBonus positive multiplier for destination category
     * @return calculated income, or {@code 0.0} for invalid input
     */
    public double calculateIncome(
            GoodsType cargoType,
            int deliveredAmount,
            double distanceTiles,
            double destinationBonus
    ) {
        if (cargoType == null || deliveredAmount <= 0 || destinationBonus <= 0.0) {
            return 0.0;
        }

        double safeDistance = Math.max(0.0, distanceTiles);
        double distanceMultiplier = 1.0 + Math.min(safeDistance, DISTANCE_CAP_TILES) * DISTANCE_FACTOR_PER_TILE;

        return deliveredAmount * unitPriceFor(cargoType) * distanceMultiplier * destinationBonus;
    }

    private DeliveryOutcome creditIncome(
            Player player,
            GoodsType cargoType,
            int deliveredAmount,
            double distanceTiles,
            double destinationBonus
    ) {
        if (deliveredAmount <= 0) {
            return DeliveryOutcome.none();
        }

        double income = calculateIncome(cargoType, deliveredAmount, distanceTiles, destinationBonus);
        if (income <= 0.0) {
            return DeliveryOutcome.none();
        }

        player.addMoney(income);
        return new DeliveryOutcome(deliveredAmount, income);
    }

    private boolean isBaseInputValid(Player player, Vehicle vehicle, GoodsType cargoType, int requestedUnloadAmount) {
        return player != null
                && vehicle != null
                && cargoType != null
                && requestedUnloadAmount > 0;
    }

    private double unitPriceFor(GoodsType cargoType) {
        return switch (cargoType) {
            case PASSENGERS -> PASSENGER_UNIT_PRICE;
            case COAL -> RAW_MATERIAL_UNIT_PRICE;
            case FOOD, STEEL, CONSUMER_GOODS -> FINISHED_GOODS_UNIT_PRICE;
        };
    }

    /**
     * Immutable outcome for one delivery processing call.
     */
    public record DeliveryOutcome(int deliveredAmount, double income) {
        public static DeliveryOutcome none() {
            return new DeliveryOutcome(0, 0.0);
        }

        public boolean successful() {
            return deliveredAmount > 0 && income > 0.0;
        }
    }
}
