package com.transporttycoon.model.vehicle;

import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.goods.GoodsType;
import java.util.List;

/**
 * Base class for all vehicles in the game.
 * Handles movement, cargo loading/unloading, and vehicle status tracking.
 */
public abstract class Vehicle {
    private String id;
    private VehicleType type;
    private VehicleVariant variant;
    private double speed;
    private int capacity;
    private int currentLoad;
    private GoodsType cargoType;
    private double positionX;
    private double positionY;
    private VehicleStatus status;
    private double maintenanceCost;
    private Route assignedRoute;
    private String routeErrorMessage;

    // --- Continuous movement state ---
    /** Ordered list of [x, y] tile waypoints for the current path segment. */
    private List<int[]> currentPath;
    /** Index into currentPath pointing at the next waypoint to reach. */
    private int pathWaypointIndex;
    /**
     * Index of the stop in the assigned route that this vehicle is currently
     * heading toward.  Tracked per-vehicle so multiple vehicles can share the
     * same Route object without interfering with each other.
     */
    private int vehicleStopIndex;
    /**
     * Seconds remaining before the vehicle departs from its current stop.
     * While > 0 the vehicle is dwelling (status = LOADING) and does not move.
     */
    private double dwellTimeRemaining;
    /**
     * Direction of travel along the route stops.
     * +1 = forward (stop 0 → last stop), -1 = backward (last stop → stop 0).
     * Only meaningful for bidirectional linear routes; circular routes always use +1.
     */
    private int routeDirection;

    /** X-coordinate of the home garage where this vehicle was deployed from. */
    private double homeGarageX;
    /** Y-coordinate of the home garage where this vehicle was deployed from. */
    private double homeGarageY;
    /** Whether the vehicle is currently returning to its home garage after completing a linear route. */
    private boolean returningToGarage;

    /** The in-game year this vehicle was purchased (used for aging/maintenance intervals). */
    private int purchaseYear;

    /** Seconds of maintenance/repair dwell remaining at the home garage. */
    private double maintenanceDwellRemaining;

    /** Whether this vehicle is currently scheduled for a maintenance garage return. */
    private boolean scheduledForMaintenance;

    /**
     * Initialize a new vehicle with its properties.
     *
     * @param id unique identifier for the vehicle
     * @param type the type of vehicle (Truck, Bus)
     * @param speed movement speed in tiles per second
     * @param capacity max cargo/passenger capacity
     * @param maintenanceCost cost per time unit for maintenance
     * @param x initial X position on map
     * @param y initial Y position on map
     */
    public Vehicle(String id, VehicleType type, double speed, int capacity,
                   double maintenanceCost, double x, double y) {
        this(id, type, speed, capacity, maintenanceCost, x, y, null);
    }

    /**
     * Initialize a new vehicle with its properties and variant.
     *
     * @param id unique identifier for the vehicle
     * @param type the type of vehicle (Truck, Bus)
     * @param speed movement speed in tiles per second
     * @param capacity max cargo/passenger capacity
     * @param maintenanceCost cost per time unit for maintenance
     * @param x initial X position on map
     * @param y initial Y position on map
     * @param variant the vehicle variant (e.g., Express Truck, Luxury Bus), may be null
     */
    public Vehicle(String id, VehicleType type, double speed, int capacity,
                   double maintenanceCost, double x, double y, VehicleVariant variant) {
        this.id = id;
        this.type = type;
        this.variant = variant;
        this.speed = speed;
        this.capacity = capacity;
        this.maintenanceCost = maintenanceCost;
        this.positionX = x;
        this.positionY = y;
        this.currentLoad = 0;
        this.cargoType = null;
        this.status = VehicleStatus.IDLE;
        this.assignedRoute = null;
        this.routeErrorMessage = null;
        this.currentPath = null;
        this.pathWaypointIndex = 0;
        this.vehicleStopIndex = 0;
        this.dwellTimeRemaining = 0.0;
        this.routeDirection = 1;
        this.homeGarageX = x;
        this.homeGarageY = y;
        this.returningToGarage = false;
    }

    /**
     * Get unique identifier for this vehicle.
     *
     * @return the vehicle ID
     */
    public String getId() {
        return id;
    }

    /**
     * Get the type of this vehicle.
     *
     * @return the vehicle type
     */
    public VehicleType getType() {
        return type;
    }

    /**
     * Get the variant of this vehicle, if any.
     *
     * @return the vehicle variant, or null if no specific variant
     */
    public VehicleVariant getVariant() {
        return variant;
    }

    /**
     * Get movement speed in tiles per second.
     *
     * @return the speed value
     */
    public double getSpeed() {
        return speed;
    }

    /**
     * Get maximum cargo/passenger capacity.
     *
     * @return capacity units
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Get current cargo/passenger load.
     *
     * @return current load amount
     */
    public int getCurrentLoad() {
        return currentLoad;
    }

    /**
     * Returns the type of cargo/passengers currently carried, or null when empty.
     */
    public GoodsType getCargoType() {
        return cargoType;
    }

    /**
     * Set current load amount.
     *
     * @param load the new load amount
     * @throws IllegalArgumentException if load is negative or exceeds capacity
     */
    public void setCurrentLoad(int load) {
        if (load < 0 || load > capacity) {
            throw new IllegalArgumentException(
                    "Load must be between 0 and " + capacity + ", got: " + load);
        }
        this.currentLoad = load;
        if (load == 0) {
            this.cargoType = null;
        } else if (this.cargoType == null) {
            this.cargoType = defaultCargoType();
        }
    }

    /**
     * Get current X position on map.
     *
     * @return X coordinate
     */
    public double getPositionX() {
        return positionX;
    }

    /**
     * Set X position on map.
     *
     * @param x the new X coordinate
     */
    public void setPositionX(double x) {
        this.positionX = x;
    }

    /**
     * Get current Y position on map.
     *
     * @return Y coordinate
     */
    public double getPositionY() {
        return positionY;
    }

    /**
     * Set Y position on map.
     *
     * @param y the new Y coordinate
     */
    public void setPositionY(double y) {
        this.positionY = y;
    }

    /**
     * Set position on map.
     *
     * @param x the new X coordinate
     * @param y the new Y coordinate
     */
    public void setPosition(double x, double y) {
        this.positionX = x;
        this.positionY = y;
    }

    /**
     * Get current vehicle status.
     *
     * @return the current status
     */
    public VehicleStatus getStatus() {
        return status;
    }

    /**
     * Set vehicle status.
     *
     * @param status the new status
     */
    public void setStatus(VehicleStatus status) {
        this.status = status;
    }

    /**
     * Get assigned route for this vehicle.
     *
     * @return the assigned route, or null if no route assigned
     */
    public Route getAssignedRoute() {
        return assignedRoute;
    }

    /**
     * Assign a route to this vehicle and reset movement state so the vehicle
     * starts from the first stop of the new route.
     *
     * @param route the route to assign
     */
    public void setAssignedRoute(Route route) {
        this.assignedRoute = route;
        this.routeErrorMessage = null;
        this.currentPath = null;
        this.pathWaypointIndex = 0;
        this.vehicleStopIndex = 0;
        this.dwellTimeRemaining = 0.0;
        this.routeDirection = 1;
        this.returningToGarage = false;
    }

    // -------------------------------------------------------------------------
    // Continuous movement API
    // -------------------------------------------------------------------------

    /**
     * Returns the current waypoint path computed by the path-finder.
     *
     * @return list of [x, y] waypoints, or {@code null} when no path is set
     */
    public List<int[]> getCurrentPath() {
        return currentPath;
    }

    /**
     * Sets a new waypoint path and resets the waypoint index to 0.
     *
     * @param path the new path (may be {@code null} to clear)
     */
    public void setCurrentPath(List<int[]> path) {
        this.currentPath = path;
        this.pathWaypointIndex = 0;
        if (path != null && !path.isEmpty()) {
            clearRouteErrorMessage();
        }
    }

    /**
     * Returns the latest route/path problem visible to the player, or null when
     * the assigned route is currently clear.
     */
    public String getRouteErrorMessage() {
        return routeErrorMessage;
    }

    /**
     * Records a route/path problem for user-facing feedback.
     *
     * @param message problem description, or null/blank to clear
     */
    public void setRouteErrorMessage(String message) {
        if (message == null || message.isBlank()) {
            routeErrorMessage = null;
        } else {
            routeErrorMessage = message;
        }
    }

    /**
     * Clears any route/path problem message.
     */
    public void clearRouteErrorMessage() {
        routeErrorMessage = null;
    }

    /**
     * Returns true when this vehicle currently has a route/path problem.
     */
    public boolean hasRouteError() {
        return routeErrorMessage != null;
    }

    /**
     * Returns {@code true} when the vehicle has an active path with at least
     * one remaining waypoint.
     *
     * @return {@code true} if the vehicle is following a path
     */
    public boolean hasActivePath() {
        return currentPath != null && pathWaypointIndex < currentPath.size();
    }

    /**
     * Returns the index of the next waypoint the vehicle is heading toward.
     *
     * @return current waypoint index
     */
    public int getPathWaypointIndex() {
        return pathWaypointIndex;
    }

    /**
     * Sets the waypoint index (used by VehicleMovementUpdater as the vehicle
     * progresses along the path).
     *
     * @param index the new waypoint index
     */
    public void setPathWaypointIndex(int index) {
        this.pathWaypointIndex = index;
    }

    /**
     * Returns the index of the stop (within the assigned route) that the
     * vehicle is currently traveling toward.
     *
     * @return vehicle-local stop index
     */
    public int getVehicleStopIndex() {
        return vehicleStopIndex;
    }

    /**
     * Sets the vehicle-local stop index.
     *
     * @param index the new stop index
     */
    public void setVehicleStopIndex(int index) {
        this.vehicleStopIndex = index;
    }

    // -------------------------------------------------------------------------
    // Path-following API
    // -------------------------------------------------------------------------

    /**
     * Returns the remaining dwell time in seconds.
     * While this value is {@code > 0} the vehicle is waiting at a stop.
     *
     * @return dwell seconds remaining
     */
    public double getDwellTimeRemaining() {
        return dwellTimeRemaining;
    }

    /**
     * Sets the dwell time remaining.
     *
     * @param seconds non-negative dwell time in seconds
     * @throws IllegalArgumentException if seconds is negative
     */
    public void setDwellTimeRemaining(double seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("Dwell time cannot be negative");
        }
        this.dwellTimeRemaining = seconds;
    }

    /**
     * Decrements the dwell timer by {@code delta} seconds, clamping at zero.
     *
     * @param delta elapsed seconds
     * @return {@code true} if the vehicle is still dwelling after the update
     */
    public boolean tickDwell(double delta) {
        if (dwellTimeRemaining <= 0.0) {
            return false;
        }
        dwellTimeRemaining = Math.max(0.0, dwellTimeRemaining - delta);
        return dwellTimeRemaining > 0.0;
    }

    /**
     * Returns the current route travel direction: {@code +1} (forward) or
     * {@code -1} (backward).
     *
     * @return route direction
     */
    public int getRouteDirection() {
        return routeDirection;
    }

    /**
     * Sets the route travel direction.
     *
     * @param direction {@code +1} for forward, {@code -1} for backward
     * @throws IllegalArgumentException if direction is not ±1
     */
    public void setRouteDirection(int direction) {
        if (direction != 1 && direction != -1) {
            throw new IllegalArgumentException("Route direction must be +1 or -1");
        }
        this.routeDirection = direction;
    }

    /**
     * Reverses the current route travel direction.
     */
    public void reverseDirection() {
        this.routeDirection = -this.routeDirection;
    }

    /**
     * Returns the X-coordinate of the home garage.
     */
    public double getHomeGarageX() {
        return homeGarageX;
    }

    /**
     * Returns the Y-coordinate of the home garage.
     */
    public double getHomeGarageY() {
        return homeGarageY;
    }

    /**
     * Sets the home garage position.
     */
    public void setHomeGarage(double x, double y) {
        this.homeGarageX = x;
        this.homeGarageY = y;
    }

    /**
     * Returns whether the vehicle is returning to its home garage.
     */
    public boolean isReturningToGarage() {
        return returningToGarage;
    }

    /**
     * Sets whether the vehicle is returning to its home garage.
     */
    public void setReturningToGarage(boolean returning) {
        this.returningToGarage = returning;
    }

    /**
     * Returns the in-game year this vehicle was purchased.
     * A value of 0 means the purchase year was not recorded.
     */
    public int getPurchaseYear() {
        return purchaseYear;
    }

    /**
     * Sets the in-game year this vehicle was purchased.
     *
     * @param purchaseYear the game year of purchase
     */
    public void setPurchaseYear(int purchaseYear) {
        this.purchaseYear = purchaseYear;
    }

    /**
     * Returns the maintenance check interval in simulation seconds for this vehicle.
     * Older vehicles require more frequent maintenance.
     *
     * @param currentYear the current in-game year
     * @return interval in simulation seconds between maintenance charges
     */
    public double getMaintenanceIntervalSeconds(int currentYear) {
        if (purchaseYear <= 0) {
            return 120.0;
        }
        int age = Math.max(0, currentYear - purchaseYear);
        if (age >= 10) return 15.0;
        if (age >= 5)  return 30.0;
        if (age >= 2)  return 60.0;
        return 120.0;
    }

    /**
     * Returns {@code true} if this vehicle is considered over-aged (10+ in-game years old).
     *
     * @param currentYear the current in-game year
     */
    public boolean isOverAged(int currentYear) {
        return purchaseYear > 0 && (currentYear - purchaseYear) >= 10;
    }

    /**
     * Returns the remaining seconds of maintenance dwell at the home garage.
     */
    public double getMaintenanceDwellRemaining() {
        return maintenanceDwellRemaining;
    }

    /**
     * Sets the remaining maintenance dwell seconds (clamped to zero minimum).
     */
    public void setMaintenanceDwellRemaining(double seconds) {
        this.maintenanceDwellRemaining = Math.max(0.0, seconds);
    }

    /**
     * Returns whether this vehicle has been scheduled for a maintenance garage return.
     */
    public boolean isScheduledForMaintenance() {
        return scheduledForMaintenance;
    }

    /**
     * Sets whether this vehicle is scheduled for a maintenance garage return.
     */
    public void setScheduledForMaintenance(boolean scheduled) {
        this.scheduledForMaintenance = scheduled;
    }

    /**
     * Get maintenance cost per time unit.
     *
     * @return the maintenance cost
     */
    public double getMaintenanceCost() {
        return maintenanceCost;
    }

    /**
     * Load cargo/passengers onto vehicle.
     *
     * @param amount amount to load
     * @return actual amount loaded (may be less if at capacity)
     */
    public int load(int amount) {
        return loadCargo(defaultCargoType(), amount);
    }

    /**
     * Load cargo/passengers of a concrete type onto the vehicle.
     *
     * @param type cargo type to load
     * @param amount amount to load
     * @return actual amount loaded
     */
    public int loadCargo(GoodsType type, int amount) {
        if (type == null || amount <= 0) {
            return 0;
        }
        if (cargoType != null && cargoType != type && currentLoad > 0) {
            return 0;
        }
        int space = capacity - currentLoad;
        int loaded = Math.min(space, amount);
        if (loaded > 0) {
            cargoType = type;
            currentLoad += loaded;
        }
        return loaded;
    }

    /**
     * Unload cargo/passengers from vehicle.
     *
     * Negative amounts are treated as a no-op (safe behavior).
     * Zero amounts are safely handled (no change to load).
     * Valid positive amounts reduce the load by the specified amount, capped
     * at the current load (cannot unload more than what is loaded).
     *
     * @param amount amount to unload (negative values are treated as no-op)
     * @return actual amount unloaded (0 if amount is negative or zero)
     */
    public int unload(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int toUnload = Math.min(currentLoad, amount);
        currentLoad -= toUnload;
        if (currentLoad == 0) {
            cargoType = null;
        }
        return toUnload;
    }

    private GoodsType defaultCargoType() {
        return type == VehicleType.BUS ? GoodsType.PASSENGERS : GoodsType.FOOD;
    }

    /**
     * Check if the vehicle is at full capacity.
     *
     * @return true if at capacity, false otherwise
     */
    public boolean isFull() {
        return currentLoad >= capacity;
    }

    /**
     * Check if the vehicle is empty.
     *
     * @return true if carrying no cargo/passengers, false otherwise
     */
    public boolean isEmpty() {
        return currentLoad == 0;
    }

    @Override
    public String toString() {
        return type + " [" + id + "] @ (" + positionX + ", " + positionY + ") - "
                + status + " (" + currentLoad + "/" + capacity + ")";
    }
}
