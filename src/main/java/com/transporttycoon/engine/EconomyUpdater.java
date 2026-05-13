package com.transporttycoon.engine;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.player.Player;

import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/**
 * @author Nihat Masimli
 * Applies the basic economy update for the game.
 *
 * <p>The tick updater does not apply transport income or vehicle running costs.
 * Transport income and distance-based running costs are handled by stop-arrival
 * events.</p>
 */
public class EconomyUpdater implements DoubleConsumer {
    private static final double DEFAULT_MAINTENANCE_PERIOD_SECONDS = 1.0;

    private final Supplier<List<Garage>> garageSupplier;
    private final Player player;
    private final Runnable onMoneyChanged;
    private final double maintenancePeriodSeconds;
    
    private double timeSinceLastMaintenance = 0.0;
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
        this.lastSnapshot = EconomySnapshot.empty();
    }

    /**
     * Applies one economy update tick.
     *
     * <p>Per the original design, this updater does <em>not</em> apply transport
     * income or running costs — those are handled by stop-arrival events.
     * Maintenance costs are handled by {@link VehicleMaintenanceUpdater}.</p>
     *
     * @param deltaSeconds elapsed simulation time in seconds
     */
    @Override
    public void accept(double deltaSeconds) {
        if (deltaSeconds <= 0.0) {
            return;
        }
        lastSnapshot = EconomySnapshot.empty();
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
