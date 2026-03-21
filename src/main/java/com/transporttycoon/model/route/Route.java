package com.transporttycoon.model.route;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a route consisting of an ordered sequence of stops.
 * Vehicles assigned to a route will follow this path.
 */
public class Route {
    private String id;
    private String name;
    private List<Stop> stops;
    private int currentStopIndex;
    private boolean isCircular;

    /**
     * Create a new route.
     *
     * @param id unique identifier for the route
     * @param name display name of the route
     * @param isCircular whether this route loops back to start
     */
    public Route(String id, String name, boolean isCircular) {
        this.id = id;
        this.name = name;
        this.stops = new ArrayList<>();
        this.currentStopIndex = 0;
        this.isCircular = isCircular;
    }

    /**
     * Create a new linear (non-circular) route.
     *
     * @param id unique identifier for the route
     * @param name display name of the route
     */
    public Route(String id, String name) {
        this(id, name, false);
    }

    /**
     * Get unique identifier for this route.
     *
     * @return the route ID
     */
    public String getId() {
        return id;
    }

    /**
     * Get display name of this route.
     *
     * @return the route name
     */
    public String getName() {
        return name;
    }

    /**
     * Get all stops on this route.
     *
     * @return unmodifiable list of stops
     */
    public List<Stop> getStops() {
        return Collections.unmodifiableList(stops);
    }

    /**
     * Get number of stops on this route.
     *
     * @return stop count
     */
    public int getStopCount() {
        return stops.size();
    }

    /**
     * Check if this is a circular route.
     *
     * @return true if circular, false if linear
     */
    public boolean isCircular() {
        return isCircular;
    }

    /**
     * Get current stop index.
     *
     * @return the current position in the route
     */
    public int getCurrentStopIndex() {
        return currentStopIndex;
    }

    /**
     * Add a stop to the end of this route.
     *
     * @param stop the stop to add
     * @throws IllegalArgumentException if stop is null
     */
    public void addStop(Stop stop) {
        if (stop == null) {
            throw new IllegalArgumentException("Stop cannot be null");
        }
        stops.add(stop);
    }

    /**
     * Insert a stop at specific position.
     *
     * @param index the position to insert at (0-based)
     * @param stop the stop to insert
     * @throws IllegalArgumentException if stop is null or index invalid
     */
    public void insertStop(int index, Stop stop) {
        if (stop == null) {
            throw new IllegalArgumentException("Stop cannot be null");
        }
        if (index < 0 || index > stops.size()) {
            throw new IllegalArgumentException("Index out of range");
        }
        stops.add(index, stop);
    }

    /**
     * Remove a stop by index.
     *
     * @param index the index of the stop to remove
     * @return the removed stop
     * @throws IllegalArgumentException if index out of range
     */
    public Stop removeStop(int index) {
        if (index < 0 || index >= stops.size()) {
            throw new IllegalArgumentException("Index out of range");
        }
        return stops.remove(index);
    }

    /**
     * Get stop at specific index.
     *
     * @param index the index (0-based)
     * @return the stop at that index
     * @throws IllegalArgumentException if index out of range
     */
    public Stop getStop(int index) {
        if (index < 0 || index >= stops.size()) {
            throw new IllegalArgumentException("Index out of range");
        }
        return stops.get(index);
    }

    /**
     * Get current stop that vehicles should visit.
     *
     * @return the current stop, or null if no stops
     */
    public Stop getCurrentStop() {
        if (stops.isEmpty()) {
            return null;
        }
        return stops.get(currentStopIndex);
    }

    /**
     * Get next stop after current.
     *
     * @return the next stop, or null if at end of linear route
     */
    public Stop getNextStop() {
        if (stops.isEmpty()) {
            return null;
        }

        int nextIndex = currentStopIndex + 1;

        if (isCircular && nextIndex >= stops.size()) {
            nextIndex = 0;
        }

        if (nextIndex >= stops.size()) {
            return null;
        }

        return stops.get(nextIndex);
    }

    /**
     * Move to the next stop on this route.
     *
     * @return true if successfully advanced, false if at end
     */
    public boolean advanceToNextStop() {
        if (stops.isEmpty()) {
            return false;
        }

        int nextIndex = currentStopIndex + 1;

        if (isCircular && nextIndex >= stops.size()) {
            currentStopIndex = 0;
            return true;
        }

        if (nextIndex >= stops.size()) {
            return false;
        }

        currentStopIndex = nextIndex;
        return true;
    }

    /**
     * Reset route to start from the first stop.
     */
    public void reset() {
        currentStopIndex = 0;
    }

    /**
     * Check if route has reached its end.
     *
     * @return true if at last stop of a linear route
     */
    public boolean isComplete() {
        if (stops.isEmpty() || isCircular) {
            return false;
        }
        return currentStopIndex >= stops.size() - 1;
    }

    /**
     * Check if route is valid for use.
     *
     * @return true if route has at least 2 stops
     */
    public boolean isValid() {
        return stops.size() >= 2;
    }

    /**
     * Calculate total distance of the route.
     *
     * @return sum of distances between consecutive stops
     */
    public double getTotalDistance() {
        if (stops.size() < 2) {
            return 0.0;
        }

        double distance = 0.0;
        for (int i = 0; i < stops.size() - 1; i++) {
            distance += stops.get(i).distanceTo(stops.get(i + 1));
        }

        if (isCircular && !stops.isEmpty()) {
            distance += stops.get(stops.size() - 1).distanceTo(stops.get(0));
        }

        return distance;
    }

    @Override
    public String toString() {
        return String.format("Route '%s' (ID: %s) - %d stops, %s, Distance: %.1f",
                name, id, stops.size(), isCircular ? "circular" : "linear", getTotalDistance());
    }
}
