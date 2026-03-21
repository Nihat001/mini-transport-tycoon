package com.transporttycoon.model.vehicle;

/**
 * Different types of vehicles available in the game.
 */
public enum VehicleType {
    TRUCK("Truck", 1.5, 50, 100.0),
    BUS("Bus", 2.0, 40, 80.0);

    private final String displayName;
    private final double speed;
    private final int capacity;
    private final double maintenanceCost;

    VehicleType(String displayName, double speed, int capacity, double maintenanceCost) {
        this.displayName = displayName;
        this.speed = speed;
        this.capacity = capacity;
        this.maintenanceCost = maintenanceCost;
    }

    /**
     * Get display name of vehicle type.
     *
     * @return the display name
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Get base speed of this vehicle type.
     *
     * @return speed in tiles per second
     */
    public double getSpeed() {
        return speed;
    }

    /**
     * Get cargo/passenger capacity of this vehicle type.
     *
     * @return capacity units
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Get maintenance cost per time unit for this vehicle type.
     *
     * @return maintenance cost
     */
    public double getMaintenanceCost() {
        return maintenanceCost;
    }

    /**
     * Get the purchase cost to buy this vehicle type.
     *
     * @return cost to purchase
     */
    public double getPurchaseCost() {
        return switch (this) {
            case TRUCK -> 500.0;
            case BUS -> 400.0;
        };
    }

    @Override
    public String toString() {
        return displayName;
    }
}
