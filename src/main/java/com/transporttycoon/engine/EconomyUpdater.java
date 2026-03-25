package com.transporttycoon.engine;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.vehicle.VehicleStatus;
import com.transporttycoon.model.vehicle.Vehicle;

import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/**
 * Applies the basic economy update for the game.
 *
 * <p>The updater calculates maintenance costs from vehicles and garages, and
 * adds simple transport income for vehicles that have cargo and an assigned
 * route.</p>
 */
public class EconomyUpdater implements DoubleConsumer {
    private static final double INCOME_RATE_PER_LOAD_UNIT = 0.01;

    private final Supplier<List<Garage>> garageSupplier;
    private final Player player;
    private final Runnable onMoneyChanged;

    /**
     * Creates a new economy updater.
     *
     * @param garageSupplier supplies the garages to evaluate on each tick
     * @param player the player whose money should be updated
     * @param onMoneyChanged callback used to refresh UI state after changes
     * @throws IllegalArgumentException if {@code garageSupplier} or {@code player} is null
     */
    public EconomyUpdater(Supplier<List<Garage>> garageSupplier, Player player, Runnable onMoneyChanged) {
        if (garageSupplier == null) {
            throw new IllegalArgumentException("Garage supplier cannot be null");
        }
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
        this.garageSupplier = garageSupplier;
        this.player = player;
        this.onMoneyChanged = onMoneyChanged;
    }

    /**
     * Applies one economy update tick.
     *
     * @param deltaSeconds elapsed simulation time in seconds
     */
    @Override
    public void accept(double deltaSeconds) {
        if (deltaSeconds <= 0.0) {
            return;
        }

        List<Garage> garages = garageSupplier.get();
        if (garages == null) {
            return;
        }

        double totalIncome = 0.0;
        double totalCosts = 0.0;

        for (Garage garage : garages) {
            for (Vehicle vehicle : garage.getStoredVehicles()) {
                if (!isEconomicallyActive(vehicle)) {
                    continue;
                }

                totalCosts += vehicle.getMaintenanceCost() * deltaSeconds;
                totalIncome += calculateVehicleIncome(vehicle, deltaSeconds);
            }
        }

        double netChange = totalIncome - totalCosts;
        boolean moneyChanged = netChange != 0.0;
        applyNetChange(netChange);

        if (moneyChanged && onMoneyChanged != null) {
            onMoneyChanged.run();
        }
    }

    private double calculateVehicleIncome(Vehicle vehicle, double deltaSeconds) {
        if (vehicle.getAssignedRoute() == null || vehicle.getCurrentLoad() <= 0) {
            return 0.0;
        }
        double baseIncomeRate = vehicle.getType().getPurchaseCost() * INCOME_RATE_PER_LOAD_UNIT;
        return vehicle.getCurrentLoad() * baseIncomeRate * deltaSeconds;
    }

    private void applyNetChange(double netChange) {
        if (netChange > 0.0) {
            player.addMoney(netChange);
            return;
        }

        if (netChange < 0.0) {
            double expense = -netChange;
            double balance = player.getMoney();
            if (balance <= 0.0) {
                return;
            }
            player.spendMoney(Math.min(balance, expense));
        }
    }

    private boolean isEconomicallyActive(Vehicle vehicle) {
        if (vehicle.getStatus() == VehicleStatus.IDLE) {
            return false;
        }
        return vehicle.getAssignedRoute() != null && vehicle.getCurrentLoad() > 0;
    }
}