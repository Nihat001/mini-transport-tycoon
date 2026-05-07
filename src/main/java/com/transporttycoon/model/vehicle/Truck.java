package com.transporttycoon.model.vehicle;

/**
 * Truck - designed for cargo transport with decent capacity and speed.
 */
public class Truck extends Vehicle {
    private static final double DEFAULT_SPEED = 1.5;
    private static final int DEFAULT_CAPACITY = 50;
    private static final double DEFAULT_MAINTENANCE = 100.0;

    private int trips;

    /**
     * Create a new truck at the given position.
     *
     * @param id unique identifier for this truck
     * @param x initial X position on the map
     * @param y initial Y position on the map
     */
    public Truck(String id, double x, double y) {
        super(id, VehicleType.TRUCK, DEFAULT_SPEED, DEFAULT_CAPACITY,
                DEFAULT_MAINTENANCE, x, y);
        this.trips = 0;
    }

    /**
     * Create a new truck of a specific variant at the given position.
     *
     * @param id unique identifier for this truck
     * @param variant the vehicle variant (e.g., Basic Truck, Express Truck)
     * @param x initial X position on the map
     * @param y initial Y position on the map
     */
    public Truck(String id, VehicleVariant variant, double x, double y) {
        super(id, VehicleType.TRUCK, variant.getSpeed(), variant.getCapacity(),
                variant.getMaintenanceCost(), x, y, variant);
        this.trips = 0;
    }

    /**
     * Record completion of a delivery trip.
     */
    public void trip() {
        trips++;
    }

    /**
     * Get the number of completed trips.
     *
     * @return total trip count
     */
    public int getTrips() {
        return trips;
    }

    /**
     * Reset the trip counter to zero.
     */
    public void reset() {
        trips = 0;
    }

    @Override
    public String toString() {
        return getType() + " [" + getId() + "] - trips: " + trips + ", " + super.toString();
    }
}
