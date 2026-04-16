package com.transporttycoon.engine;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.vehicle.VehicleStatus;
import com.transporttycoon.model.vehicle.Vehicle;

import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/**
 * @author Nihat Masimli
 * Applies the basic economy update for the game.
 *
 * <p>The updater calculates maintenance costs from vehicles and garages, and
 * adds simple transport income for vehicles that have cargo and an assigned
 * route.</p>
 */
public class EconomyUpdater implements DoubleConsumer {
    private static final double INCOME_RATE_PER_LOAD_UNIT = 0.01;
    private static final double DEFAULT_MAINTENANCE_PERIOD_SECONDS = 1.0;

    private final Supplier<List<Garage>> garageSupplier;
    private final Player player;
    private final Runnable onMoneyChanged;
    private final double maintenancePeriodSeconds;
    private double maintenanceElapsedSeconds;
    private EconomySnapshot lastSnapshot;

    /**
     * Creates a new economy updater.
     *
     * @param garageSupplier supplies the garages to evaluate on each tick
     * @param player the player whose money should be updated
     * @param onMoneyChanged callback used to refresh UI state after changes
     * @throws IllegalArgumentException if {@code garageSupplier} or {@code player} is null
     */
    public EconomyUpdater(Supplier<List<Garage>> garageSupplier, Player player, Runnable onMoneyChanged) {
        this(garageSupplier, player, onMoneyChanged, DEFAULT_MAINTENANCE_PERIOD_SECONDS);
    }

    /**
     * Creates a new economy updater with explicit maintenance charge period.
     *
     * @param garageSupplier supplies the garages to evaluate on each tick
     * @param player the player whose money should be updated
     * @param onMoneyChanged callback used to refresh UI state after changes
     * @param maintenancePeriodSeconds interval in simulation seconds between maintenance charges
     * @throws IllegalArgumentException if dependencies are null or period is not positive
     */
    public EconomyUpdater(
            Supplier<List<Garage>> garageSupplier,
            Player player,
            Runnable onMoneyChanged,
            double maintenancePeriodSeconds
    ) {
        if (garageSupplier == null) {
            throw new IllegalArgumentException("Garage supplier cannot be null");
        }
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
        if (maintenancePeriodSeconds <= 0.0) {
            throw new IllegalArgumentException("Maintenance period must be positive");
        }
        this.garageSupplier = garageSupplier;
        this.player = player;
        this.onMoneyChanged = onMoneyChanged;
        this.maintenancePeriodSeconds = maintenancePeriodSeconds;
        this.maintenanceElapsedSeconds = 0.0;
        this.lastSnapshot = EconomySnapshot.empty();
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
        double maintenanceCostPerPeriod = 0.0;

        for (Garage garage : garages) {
            for (Vehicle vehicle : garage.getStoredVehicles()) {
                if (vehicle == null) {
                    continue;
                }

                if (isMaintenanceActive(vehicle)) {
                    maintenanceCostPerPeriod += Math.max(0.0, vehicle.getMaintenanceCost());
                }

                if (!isIncomeActive(vehicle)) {
                    continue;
                }
                totalIncome += calculateVehicleIncome(vehicle, deltaSeconds);
            }
        }

        double totalCosts = calculatePeriodicMaintenanceCost(maintenanceCostPerPeriod, deltaSeconds);

        double netChange = totalIncome - totalCosts;
        lastSnapshot = new EconomySnapshot(totalIncome, totalCosts, netChange);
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

    private double calculatePeriodicMaintenanceCost(double maintenanceCostPerPeriod, double deltaSeconds) {
        if (maintenanceCostPerPeriod <= 0.0) {
            maintenanceElapsedSeconds = 0.0;
            return 0.0;
        }

        maintenanceElapsedSeconds += deltaSeconds;
        int completePeriods = (int) Math.floor(maintenanceElapsedSeconds / maintenancePeriodSeconds);
        if (completePeriods <= 0) {
            return 0.0;
        }

        maintenanceElapsedSeconds -= completePeriods * maintenancePeriodSeconds;
        return maintenanceCostPerPeriod * completePeriods;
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

    private boolean isIncomeActive(Vehicle vehicle) {
        if (vehicle.getStatus() == VehicleStatus.IDLE) {
            return false;
        }
        return vehicle.getAssignedRoute() != null && vehicle.getCurrentLoad() > 0;
    }

    private boolean isMaintenanceActive(Vehicle vehicle) {
        return vehicle.getStatus() != VehicleStatus.IDLE && vehicle.getAssignedRoute() != null;
    }

    /**
     * Returns the most recent economy calculation snapshot.
     */
    public EconomySnapshot getLastSnapshot() {
        return lastSnapshot;
    }

    /**
     * Convenience getter for latest simulated income value.
     */
    public double getLastTickIncome() {
        return lastSnapshot.income();
    }

    /**
     * Convenience getter for latest simulated costs value.
     */
    public double getLastTickCosts() {
        return lastSnapshot.costs();
    }

    /**
     * Convenience getter for latest simulated net economy change.
     */
    public double getLastTickNetChange() {
        return lastSnapshot.netChange();
    }

    /**
     * Immutable summary of one economy simulation step.
     */
    public record EconomySnapshot(double income, double costs, double netChange) {
        public static EconomySnapshot empty() {
            return new EconomySnapshot(0.0, 0.0, 0.0);
        }
    }
}
