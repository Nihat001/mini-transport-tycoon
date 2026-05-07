package com.transporttycoon.model.vehicle;

/**
 * Bus - faster vehicle for passenger transport routes.
 */
public class Bus extends Vehicle {
    private static final double DEFAULT_SPEED = 2.0;
    private static final int DEFAULT_CAPACITY = 40;
    private static final double DEFAULT_MAINTENANCE = 80.0;

    private int passengerCount;

    /**
     * Create a new bus at the given position.
     *
     * @param id unique identifier for this bus
     * @param x initial X position on the map
     * @param y initial Y position on the map
     */
    public Bus(String id, double x, double y) {
        super(id, VehicleType.BUS, DEFAULT_SPEED, DEFAULT_CAPACITY,
                DEFAULT_MAINTENANCE, x, y);
        this.passengerCount = 0;
    }

    /**
     * Create a new bus of a specific variant at the given position.
     *
     * @param id unique identifier for this bus
     * @param variant the vehicle variant (e.g., Standard Bus, Luxury Bus)
     * @param x initial X position on the map
     * @param y initial Y position on the map
     */
    public Bus(String id, VehicleVariant variant, double x, double y) {
        super(id, VehicleType.BUS, variant.getSpeed(), variant.getCapacity(),
                variant.getMaintenanceCost(), x, y, variant);
        this.passengerCount = 0;
    }

    /**
     * Record passengers that have been transported.
     *
     * @param count number of passengers transported
     * @throws IllegalArgumentException if count is negative
     */
    public void addPassengers(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("Count cannot be negative");
        }
        passengerCount += count;
    }

    /**
     * Get total passengers transported.
     *
     * @return total passenger count
     */
    public int getPassengerCount() {
        return passengerCount;
    }

    /**
     * Reset the passenger counter to zero.
     */
    public void reset() {
        passengerCount = 0;
    }

    @Override
    public String toString() {
        return getType() + " [" + getId() + "] - passengers: " + passengerCount + ", " + super.toString();
    }
}
