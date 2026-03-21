package com.transporttycoon.model.route;

/**
 * Represents a stop on a route where vehicles load/unload cargo or passengers.
 * A stop is typically associated with a city or facility.
 */
public class Stop {
    private String id;
    private String name;
    private double positionX;
    private double positionY;
    private StopType type;

    /**
     * Create a new stop on the map.
     *
     * @param id unique identifier for the stop
     * @param name display name of the stop
     * @param positionX X coordinate on the map
     * @param positionY Y coordinate on the map
     * @param type the type of stop (supply, demand, neutral)
     */
    public Stop(String id, String name, double positionX, double positionY, StopType type) {
        this.id = id;
        this.name = name;
        this.positionX = positionX;
        this.positionY = positionY;
        this.type = type;
    }

    /**
     * Get unique identifier for this stop.
     *
     * @return the stop ID
     */
    public String getId() {
        return id;
    }

    /**
     * Get display name of this stop.
     *
     * @return the stop name
     */
    public String getName() {
        return name;
    }

    /**
     * Get X position on the map.
     *
     * @return X coordinate
     */
    public double getPositionX() {
        return positionX;
    }

    /**
     * Get Y position on the map.
     *
     * @return Y coordinate
     */
    public double getPositionY() {
        return positionY;
    }

    /**
     * Get the type of this stop.
     *
     * @return the stop type
     */
    public StopType getType() {
        return type;
    }

    /**
     * Calculate distance to another stop.
     *
     * @param other the other stop
     * @return the Euclidean distance
     */
    public double distanceTo(Stop other) {
        double dx = this.positionX - other.positionX;
        double dy = this.positionY - other.positionY;
        return Math.sqrt(dx * dx + dy * dy);
    }

    @Override
    public String toString() {
        return String.format("%s (%s) at (%.1f, %.1f)", name, type, positionX, positionY);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Stop)) return false;
        Stop other = (Stop) obj;
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
