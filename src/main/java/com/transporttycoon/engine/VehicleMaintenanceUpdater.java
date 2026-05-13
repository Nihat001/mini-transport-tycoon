package com.transporttycoon.engine;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleStatus;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/**
 * Tracks per-vehicle maintenance intervals and triggers automatic garage returns.
 *
 * <p>Each vehicle accumulates a maintenance timer.  When the timer exceeds the
 * vehicle's age-dependent interval, a maintenance charge is deducted from the player
 * and the vehicle is sent back to its home garage for servicing.  Vehicles that are
 * 10+ in-game years old (over-aged) also face random breakdown events while moving.</p>
 *
 * <p>Maintenance intervals by vehicle age:</p>
 * <ul>
 *   <li>Age 0–1 years: 120 simulation seconds</li>
 *   <li>Age 2–4 years: 60 simulation seconds</li>
 *   <li>Age 5–9 years: 30 simulation seconds</li>
 *   <li>Age 10+ years: 15 simulation seconds</li>
 * </ul>
 */
public class VehicleMaintenanceUpdater implements DoubleConsumer {

    /** Simulation seconds a vehicle dwells at the garage for routine maintenance. */
    public static final double MAINTENANCE_DWELL_SECONDS = 10.0;

    /** Simulation seconds a vehicle dwells at the garage after a breakdown. */
    public static final double BREAKDOWN_DWELL_SECONDS = 20.0;

    /** Probability per simulation second that an over-aged MOVING vehicle breaks down. */
    static final double BREAKDOWN_PROBABILITY_PER_SECOND = 0.0002;

    private final Supplier<List<Garage>> garageSupplier;
    private final SimulationClock simulationClock;
    private final Player player;
    private final Runnable onMoneyChanged;

    /** Per-vehicle accumulated simulation seconds since last maintenance (keyed by vehicle ID). */
    private final Map<String, Double> vehicleTimers = new HashMap<>();

    /**
     * Creates a new maintenance updater.
     *
     * @param garageSupplier  supplies all garages whose vehicles should be managed
     * @param simulationClock the game clock used to determine vehicle age
     * @param player          the player whose account is charged for maintenance
     * @param onMoneyChanged  callback invoked after each money deduction (may be {@code null})
     * @throws IllegalArgumentException if any required argument is {@code null}
     */
    public VehicleMaintenanceUpdater(
            Supplier<List<Garage>> garageSupplier,
            SimulationClock simulationClock,
            Player player,
            Runnable onMoneyChanged) {
        if (garageSupplier == null) throw new IllegalArgumentException("Garage supplier cannot be null");
        if (simulationClock == null) throw new IllegalArgumentException("SimulationClock cannot be null");
        if (player == null) throw new IllegalArgumentException("Player cannot be null");
        this.garageSupplier = garageSupplier;
        this.simulationClock = simulationClock;
        this.player = player;
        this.onMoneyChanged = onMoneyChanged;
    }

    /**
     * Processes one simulation tick for all managed vehicles.
     *
     * @param deltaSeconds elapsed scaled simulation seconds since the last tick
     */
    @Override
    public void accept(double deltaSeconds) {
        if (deltaSeconds <= 0.0) return;
        List<Garage> garages = garageSupplier.get();
        if (garages == null) return;

        int currentYear = simulationClock.getCurrentDate().getYear();
        for (Garage garage : garages) {
            for (Vehicle vehicle : garage.getStoredVehicles()) {
                processVehicle(vehicle, deltaSeconds, currentYear);
            }
        }
    }

    private void processVehicle(Vehicle vehicle, double deltaSeconds, int currentYear) {
        VehicleStatus status = vehicle.getStatus();

        // Skip vehicles already undergoing maintenance or heading back for it
        if (status == VehicleStatus.MAINTENANCE || vehicle.isScheduledForMaintenance()) {
            return;
        }

        // Accumulate per-vehicle maintenance timer
        String id = vehicle.getId();
        double elapsed = vehicleTimers.getOrDefault(id, 0.0) + deltaSeconds;
        vehicleTimers.put(id, elapsed);

        double interval = vehicle.getMaintenanceIntervalSeconds(currentYear);
        if (elapsed >= interval) {
            // Charge maintenance cost
            double cost = vehicle.getMaintenanceCost();
            if (cost > 0.0) {
                player.spendMoney(cost);
                if (onMoneyChanged != null) {
                    onMoneyChanged.run();
                }
            }
            // Keep remainder to avoid drift
            vehicleTimers.put(id, elapsed - interval);

            // Send vehicle to garage if it is actively operating on a route
            if (vehicle.getAssignedRoute() != null && status != VehicleStatus.IDLE) {
                sendVehicleForMaintenance(vehicle, MAINTENANCE_DWELL_SECONDS);
            }
            return; // skip breakdown check this same tick
        }

        // Over-aged breakdown risk (only MOVING vehicles)
        if (vehicle.isOverAged(currentYear) && status == VehicleStatus.MOVING) {
            if (Math.random() < BREAKDOWN_PROBABILITY_PER_SECOND * deltaSeconds) {
                sendVehicleForMaintenance(vehicle, BREAKDOWN_DWELL_SECONDS);
            }
        }
    }

    /**
     * Marks a vehicle as scheduled for maintenance and clears its current path
     * so {@link com.transporttycoon.engine.VehicleMovementUpdater} will reroute
     * it toward its home garage.
     *
     * @param vehicle      the vehicle to send for servicing
     * @param dwellSeconds seconds the vehicle will dwell at the garage
     */
    private void sendVehicleForMaintenance(Vehicle vehicle, double dwellSeconds) {
        vehicle.setScheduledForMaintenance(true);
        vehicle.setMaintenanceDwellRemaining(dwellSeconds);
        vehicle.setReturningToGarage(true);
        vehicle.setCurrentPath(null); // force VehicleMovementUpdater to compute a new path to garage
    }
}
