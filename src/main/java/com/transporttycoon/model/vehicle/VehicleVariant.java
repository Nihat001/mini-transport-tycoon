package com.transporttycoon.model.vehicle;

/**
 * Represents different variants of vehicles with distinct characteristics.
 *
 * <p>Each variant represents a specific configuration with different speed, capacity,
 * purchase cost, and maintenance cost. Players can choose variants when buying vehicles.</p>
 *
 * @author Team
 * @since Milestone 4
 */
public enum VehicleVariant {
    // Truck variants (Cargo)
    BASIC_TRUCK("Basic Truck", VehicleType.TRUCK, 1.5, 50, 500.0, 1.0, 0.8),
    EXPRESS_TRUCK("Express Truck", VehicleType.TRUCK, 2.2, 40, 750.0, 1.3, 1.0),

    // Bus variants (Passenger)
    STANDARD_BUS("Standard Bus", VehicleType.BUS, 2.0, 40, 400.0, 0.8, 0.8),
    LUXURY_BUS("Luxury Bus", VehicleType.BUS, 2.5, 30, 600.0, 1.1, 1.0);

    private final String displayName;
    private final VehicleType category;  // TRUCK or BUS category
    private final double speed;
    private final int capacity;
    private final double purchaseCost;
    private final double maintenanceCost;
    private final double runningCostPerTile;

    VehicleVariant(String displayName, VehicleType category, double speed, int capacity,
                   double purchaseCost, double maintenanceCost, double runningCostPerTile) {
        this.displayName = displayName;
        this.category = category;
        this.speed = speed;
        this.capacity = capacity;
        this.purchaseCost = purchaseCost;
        this.maintenanceCost = maintenanceCost;
        this.runningCostPerTile = runningCostPerTile;
    }

    /**
     * Get the display name of this variant.
     * Example: "Express Truck" or "Luxury Bus"
     *
     * @return the display name
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Get the vehicle category (TRUCK or BUS).
     *
     * @return the vehicle type category
     */
    public VehicleType getCategory() {
        return category;
    }

    /**
     * Get the speed of this variant in tiles per second.
     *
     * @return speed in tiles per second
     */
    public double getSpeed() {
        return speed;
    }

    /**
     * Get the cargo/passenger capacity of this variant.
     *
     * @return capacity units
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Get the purchase cost to buy this vehicle variant.
     *
     * @return cost to purchase
     */
    public double getPurchaseCost() {
        return purchaseCost;
    }

    /**
     * Get the maintenance cost per time unit for this variant.
     *
     * @return maintenance cost per second
     */
    public double getMaintenanceCost() {
        return maintenanceCost;
    }

    /**
     * Get the running cost charged when arriving at a route stop.
     *
     * @return running cost per travelled tile
     */
    public double getRunningCostPerTile() {
        return runningCostPerTile;
    }

    /**
     * Returns all truck variants.
     *
     * @return array of all truck variants
     */
    public static VehicleVariant[] getTruckVariants() {
        return new VehicleVariant[]{BASIC_TRUCK, EXPRESS_TRUCK};
    }

    /**
     * Returns all bus variants.
     *
     * @return array of all bus variants
     */
    public static VehicleVariant[] getBusVariants() {
        return new VehicleVariant[]{STANDARD_BUS, LUXURY_BUS};
    }

    /**
     * Returns all variants for a given vehicle type.
     *
     * @param type the vehicle type (TRUCK or BUS)
     * @return array of variants for that type
     */
    public static VehicleVariant[] getVariantsForType(VehicleType type) {
        return type == VehicleType.TRUCK ? getTruckVariants() : getBusVariants();
    }

    @Override
    public String toString() {
        return displayName;
    }
}
