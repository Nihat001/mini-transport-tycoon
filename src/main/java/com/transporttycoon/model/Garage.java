package com.transporttycoon.model;

/**
 * Represents a garage facility in the game world.
 *
 * <p>Garages provide vehicle storage and maintenance and are placed on the map.</p>
 */
public class Garage {

    private final int x;
    private final int y;
    private final int capacity;
    private final String name;
    private final java.util.List<com.transporttycoon.model.vehicle.Vehicle> vehicles = new java.util.ArrayList<>();

    public Garage(String name, int x, int y, int capacity) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Garage name cannot be empty");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Garage capacity must be positive");
        }
        this.name = name;
        this.x = x;
        this.y = y;
        this.capacity = capacity;
    }

    /**
     * Returns vehicles currently parked in the garage.
     *
     * @return list of vehicles
     */
    public java.util.List<com.transporttycoon.model.vehicle.Vehicle> getVehicles() {
        return java.util.Collections.unmodifiableList(vehicles);
    }

    /**
     * Whether the garage can accept another vehicle.
     *
     * @return true if under capacity
     */
    public boolean canAcceptVehicle() {
        return vehicles.size() < capacity;
    }

    /**
     * Adds a vehicle to the garage if there is capacity.
     *
     * @param vehicle the vehicle to add
     */
    public void addVehicle(com.transporttycoon.model.vehicle.Vehicle vehicle) {
        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle cannot be null");
        }
        if (!canAcceptVehicle()) {
            throw new IllegalStateException("Garage is full");
        }
        vehicles.add(vehicle);
    }


    public String getName() {
        return name;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getCapacity() {
        return capacity;
    }

    @Override
    public String toString() {
        return name + " (" + x + "," + y + ") cap=" + capacity;
    }
}