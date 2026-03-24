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