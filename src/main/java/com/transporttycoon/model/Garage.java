package com.transporttycoon.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.transporttycoon.model.vehicle.Vehicle;

/**
 * Represents a garage facility on the game map.
 *
 * <p>Garages are strategic infrastructure buildings where players can:
 * <ul>
 *   <li>Purchase and create new vehicles to expand their fleet</li>
 *   <li>Park and store vehicles temporarily or permanently</li>
 *   <li>Perform maintenance on vehicles (game mechanic for future expansion)</li>
 * </ul>
 *
 * <p>Each garage has a fixed capacity that limits the number of vehicles it can
 * store at any given time. This creates strategic depth by requiring players to
 * manage multiple garages or decide which vehicles to keep active.
 *
 * <p>Garages are immutable once placed on the map (position and capacity are fixed).
 * The vehicle list is mutable to support adding/removing vehicles during gameplay.
 *
 * <p><strong>Gameplay Implications:</strong>
 * <ul>
 *   <li>Vehicles are created in a garage and may return for parking or maintenance</li>
 *   <li>Garage capacity creates resource management challenges</li>
 *   <li>May contribute to overall maintenance costs for the player (per vehicle stored)</li>
 *   <li>Multiple garages allow distributed vehicle storage across the map</li>
 * </ul>
 *
 * <p><strong>Example usage:</strong>
 * <pre>
 *   Garage garage = new Garage("Central Garage", 10, 15, 5);
 *   if (garage.canAcceptVehicle()) {
 *       garage.addVehicle(myTruck);
 *   }
 *   List&lt;Vehicle&gt; stored = garage.getStoredVehicles();
 * </pre>
 *
 * @author Member 2
 * @since Milestone 2
 * @see Vehicle
 * @see com.transporttycoon.model.map.GameMap
 * @see com.transporttycoon.model.player.Player
 * @see FR-08 Player can place garages on map
 * @see FR-09 Vehicles created in garage and may return for parking/maintenance
 * @see FR-10 Garage has capacity and contributes to maintenance costs
 */
public class Garage {
    /** Default construction cost for building a garage on plain terrain. */
    public static final double BASE_COST = 200.0;

    /** Maintenance cost per stored vehicle per time unit. */
    public static final double MAINTENANCE_COST_PER_VEHICLE = 0.5;

    /** The x-coordinate of the garage on the map. */
    private final int x;

    /** The y-coordinate of the garage on the map. */
    private final int y;

    /** Maximum number of vehicles this garage can store. */
    private final int capacity;

    /** Display name for this garage (e.g., "Central Garage", "North Depot"). */
    private final String name;

    /** List of vehicles currently stored in this garage. */
    private final List<Vehicle> vehicles;

    /**
     * Constructs a new garage at the specified map coordinates.
     *
     * <p>The garage is created with an empty vehicle list. Players can add
     * vehicles to the garage during gameplay, up to the capacity limit.</p>
     *
     * @param name the display name for this garage (must not be null or blank)
     * @param x the tile x-coordinate on the map (must be non-negative)
     * @param y the tile y-coordinate on the map (must be non-negative)
     * @param capacity the maximum number of vehicles this garage can store (must be positive)
     * @throws IllegalArgumentException if name is null/blank, coordinates are invalid, or capacity is non-positive
     */
    public Garage(String name, int x, int y, int capacity) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Garage name cannot be empty");
        }
        if (x < 0 || y < 0) {
            throw new IllegalArgumentException("Garage coordinates must be non-negative");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Garage capacity must be positive");
        }
        this.name = name;
        this.x = x;
        this.y = y;
        this.capacity = capacity;
        this.vehicles = new ArrayList<>();
    }

    /**
     * Returns the display name of this garage.
     *
     * <p>The name is typically set by the player when the garage is built and
     * serves as a human-readable identifier in the UI.</p>
     *
     * @return the garage name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the x-coordinate of this garage's position on the map.
     *
     * @return the x-coordinate (tile position)
     */
    public int getX() {
        return x;
    }

    /**
     * Returns the y-coordinate of this garage's position on the map.
     *
     * @return the y-coordinate (tile position)
     */
    public int getY() {
        return y;
    }

    /**
     * Returns the maximum vehicle storage capacity of this garage.
     *
     * <p>This is a fixed value set when the garage is built and determines how
     * many vehicles can be parked here simultaneously.</p>
     *
     * @return the maximum vehicle capacity
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Returns an unmodifiable view of all vehicles currently stored in this garage.
     *
     * <p>The returned list is a snapshot of the current vehicles. Modifications
     * to the garage's vehicle list must be done using {@link #addVehicle(Vehicle)}
     * and {@link #removeVehicle(Vehicle)}.</p>
     *
     * @return an unmodifiable list of stored vehicles
     */
    public List<Vehicle> getStoredVehicles() {
        return Collections.unmodifiableList(vehicles);
    }

    /**
     * Returns vehicles currently parked in the garage.
     *
     * <p><strong>Deprecated:</strong> Use {@link #getStoredVehicles()} instead.</p>
     *
     * @return an unmodifiable list of stored vehicles
     * @deprecated Use {@link #getStoredVehicles()} for clarity
     */
    @Deprecated(since = "Milestone 2", forRemoval = false)
    public List<Vehicle> getVehicles() {
        return getStoredVehicles();
    }

    /**
     * Returns the number of vehicles currently stored in this garage.
     *
     * @return the current number of parked vehicles
     */
    public int getVehicleCount() {
        return vehicles.size();
    }

    /**
     * Checks if this garage has space to accept another vehicle.
     *
     * <p>A garage can accept a vehicle if the current number of stored vehicles
     * is strictly less than the capacity.</p>
     *
     * @return {@code true} if the garage has room for at least one more vehicle,
     *         {@code false} if at capacity
     */
    public boolean canAcceptVehicle() {
        return vehicles.size() < capacity;
    }

    /**
     * Returns the remaining storage space in this garage.
     *
     * @return the number of additional vehicles that can be stored (0 if full)
     */
    public int getRemainingCapacity() {
        return capacity - vehicles.size();
    }

    /**
     * Checks if the garage is currently at full capacity.
     *
     * @return {@code true} if no more vehicles can be added, {@code false} otherwise
     */
    public boolean isFull() {
        return vehicles.size() >= capacity;
    }

    /**
     * Adds a vehicle to this garage's storage.
     *
     * <p>The vehicle will be parked in the garage. The garage must have
     * available capacity for this operation to succeed.</p>
     *
     * @param vehicle the vehicle to add to the garage (must not be null)
     * @throws IllegalArgumentException if vehicle is null
     * @throws IllegalStateException if the garage is at full capacity
     */
    public void addVehicle(Vehicle vehicle) {
        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle cannot be null");
        }
        if (!canAcceptVehicle()) {
            throw new IllegalStateException("Garage is at full capacity (" + capacity + " vehicles)");
        }
        vehicles.add(vehicle);
    }

    /**
     * Removes a vehicle from this garage's storage.
     *
     * <p>This method is called when a vehicle departs the garage or is deleted.
     * If the vehicle is not in this garage, the operation is silently ignored.</p>
     *
     * @param vehicle the vehicle to remove from the garage (must not be null)
     * @return {@code true} if the vehicle was removed, {@code false} if it was not stored here
     * @throws IllegalArgumentException if vehicle is null
     */
    public boolean removeVehicle(Vehicle vehicle) {
        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle cannot be null");
        }
        return vehicles.remove(vehicle);
    }

    /**
     * Calculates the total maintenance cost for all vehicles stored in this garage.
     *
     * <p>The maintenance cost is calculated as:
     * (number of vehicles) × {@link #MAINTENANCE_COST_PER_VEHICLE}</p>
     *
     * <p>This cost is deducted periodically from the player's budget during
     * normal gameplay simulation.</p>
     *
     * @return the total maintenance cost per time unit
     */
    public double calculateMaintenanceCost() {
        return vehicles.size() * MAINTENANCE_COST_PER_VEHICLE;
    }

    /**
     * Returns a compact string representation of this garage.
     *
     * <p>Format: "GarageName (x,y) [vehicles/capacity]"
     * Example: "Central Garage (10,15) [3/5]"</p>
     *
     * @return a string representation of the garage
     */
    @Override
    public String toString() {
        return name + " (" + x + "," + y + ") [" + vehicles.size() + "/" + capacity + "]";
    }

    /**
     * Checks equality based on position on the map.
     *
     * <p>Two garages are considered equal if they occupy the same map coordinates.
     * A garage's name or vehicle list does not affect equality.</p>
     *
     * @param obj the object to compare with
     * @return {@code true} if obj is a Garage at the same coordinates, {@code false} otherwise
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Garage other = (Garage) obj;
        return x == other.x && y == other.y;
    }

    /**
     * Returns a hash code based on this garage's position.
     *
     * <p>Uses the same logic as {@link #equals(Object)} so garages at the
     * same position have the same hash code.</p>
     *
     * @return the hash code for this garage
     */
    @Override
    public int hashCode() {
        return java.util.Objects.hash(x, y);
    }

    /**
     * Sells a vehicle from this garage and returns the sell price.
     *
     * <p>The vehicle must be stored in this garage. The sell price is calculated
     * as 50% of the vehicle's original purchase cost, representing depreciation.
     * This method removes the vehicle from the garage and refunds the player.</p>
     *
     * <p><strong>Example:</strong>
     * <pre>
     *   Vehicle truck = garage.getStoredVehicles().get(0);
     *   double refund = garage.sellVehicle(truck);  // Returns ~50% of purchase cost
     *   player.addMoney(refund);
     * </pre>
     *
     * @param vehicle the vehicle to sell (must be in this garage, not null)
     * @return the sell price (50% of purchase cost), or 0 if vehicle has no variant
     * @throws IllegalArgumentException if vehicle is null
     * @throws IllegalStateException if vehicle is not in this garage
     * @see #MAINTENANCE_COST_PER_VEHICLE
     * @since Milestone 4
     */
    public double sellVehicle(Vehicle vehicle) {
        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle cannot be null");
        }
        if (!vehicles.contains(vehicle)) {
            throw new IllegalStateException("Vehicle is not stored in this garage");
        }

        // Calculate sell price: 50% of original purchase cost (depreciation model)
        double sellPrice = 0.0;
        if (vehicle.getVariant() != null) {
            sellPrice = vehicle.getVariant().getPurchaseCost() * 0.5;
        }

        // Remove vehicle from garage
        vehicles.remove(vehicle);

        return sellPrice;
    }
}