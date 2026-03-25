package com.transporttycoon.engine;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleStatus;

import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/**
 * Implements continuous vehicle movement by subscribing to the SimulationEngine.
 *
 * <p>Each simulation tick ({@link #accept(double)}) this class iterates over
 * all managed vehicles and updates their position based on their speed and the
 * elapsed simulation time.  Vehicles follow a pre-computed A* path along the
 * road network between consecutive stops on their assigned route.</p>
 *
 * <h2>Movement model</h2>
 * <ol>
 *   <li>When a vehicle has an assigned route but no active path, a path is
 *       computed from the vehicle's current tile to the next target stop using
 *       {@link PathFinder}.  The path is a list of tile-center waypoints.</li>
 *   <li>Each tick the vehicle advances along the path by
 *       {@code speed * deltaSeconds} tiles, moving smoothly between waypoints.</li>
 *   <li>When the vehicle reaches the final waypoint it has arrived at the
 *       target stop.  For <em>circular</em> routes the vehicle immediately
 *       starts heading to the next stop; for <em>linear</em> routes it stops
 *       once the last stop is reached.</li>
 * </ol>
 *
 * <h2>Integration with SimulationEngine</h2>
 * <pre>{@code
 *   VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, gameMap);
 *   simulationEngine.addUpdateListener(updater);
 * }</pre>
 *
 * @author Kanan
 * 
 */
public class VehicleMovementUpdater implements DoubleConsumer {

    private final Supplier<List<Vehicle>> vehicleSupplier;
    private final GameMap map;

    /**
     * Creates a movement updater.
     *
     * @param vehicleSupplier supplies the list of vehicles to update each tick
     * @param map             the game map used for path-finding on the road network
     * @throws IllegalArgumentException if either argument is {@code null}
     */
    public VehicleMovementUpdater(Supplier<List<Vehicle>> vehicleSupplier, GameMap map) {
        if (vehicleSupplier == null) {
            throw new IllegalArgumentException("Vehicle supplier cannot be null");
        }
        if (map == null) {
            throw new IllegalArgumentException("Map cannot be null");
        }
        this.vehicleSupplier = vehicleSupplier;
        this.map = map;
    }

    /**
     * Processes one simulation tick.
     *
     * @param deltaSeconds elapsed simulation time in seconds since the last tick
     */
    @Override
    public void accept(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        List<Vehicle> vehicles = vehicleSupplier.get();
        if (vehicles == null) {
            return;
        }
        for (Vehicle vehicle : vehicles) {
            updateVehicle(vehicle, deltaSeconds);
        }
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private void updateVehicle(Vehicle vehicle, double deltaSeconds) {
        // Skip vehicles that are broken or in maintenance
        VehicleStatus status = vehicle.getStatus();
        if (status == VehicleStatus.BROKEN || status == VehicleStatus.MAINTENANCE) {
            return;
        }

        Route route = vehicle.getAssignedRoute();
        if (route == null || !route.isValid()) {
            return;
        }

        // If the vehicle has no active path, compute the next one
        if (!vehicle.hasActivePath()) {
            boolean pathReady = computeNextPath(vehicle, route);
            if (!pathReady) {
                vehicle.setStatus(VehicleStatus.IDLE);
                return;
            }
            vehicle.setStatus(VehicleStatus.MOVING);
        }

        double remaining = vehicle.getSpeed() * deltaSeconds;
        moveAlongPath(vehicle, route, remaining);
    }

    /**
     * Moves the vehicle along its current path by up to {@code distanceLeft}
     * tiles.  May cross multiple waypoints and even multiple stops in a single
     * tick when the vehicle is fast enough or the delta is large.
     */
    private void moveAlongPath(Vehicle vehicle, Route route, double distanceLeft) {
        while (distanceLeft > 0.0) {
            List<int[]> path = vehicle.getCurrentPath();
            int wpIndex = vehicle.getPathWaypointIndex();

            // Path fully consumed — vehicle has arrived at current target stop
            if (path == null || wpIndex >= path.size()) {
                onReachedStop(vehicle, route);
                // If no new path was set (route ended or unreachable), stop moving
                if (!vehicle.hasActivePath()) {
                    return;
                }
                // New path ready — continue the loop with remaining distance
                continue;
            }

            // Tile centres sit at (tileX + 0.5, tileY + 0.5)
            double targetX = path.get(wpIndex)[0] + 0.5;
            double targetY = path.get(wpIndex)[1] + 0.5;
            double dx = targetX - vehicle.getPositionX();
            double dy = targetY - vehicle.getPositionY();
            double dist = Math.sqrt(dx * dx + dy * dy);

            if (dist <= distanceLeft) {
                // Snap to waypoint and continue with leftover distance
                vehicle.setPosition(targetX, targetY);
                distanceLeft -= dist;
                vehicle.setPathWaypointIndex(wpIndex + 1);
            } else {
                // Partial step toward waypoint
                double ratio = distanceLeft / dist;
                vehicle.setPosition(
                        vehicle.getPositionX() + dx * ratio,
                        vehicle.getPositionY() + dy * ratio
                );
                distanceLeft = 0.0;
            }
        }
    }

    /**
     * Called when the vehicle finishes the path segment to its current target
     * stop.  Decides whether to advance to the next stop or end the route.
     */
    private void onReachedStop(Vehicle vehicle, Route route) {
        List<Stop> stops = route.getStops();
        int nextIndex = vehicle.getVehicleStopIndex() + 1;

        if (nextIndex >= stops.size()) {
            if (route.isCircular()) {
                // Wrap around to the first stop
                vehicle.setVehicleStopIndex(0);
                if (!computeNextPath(vehicle, route)) {
                    vehicle.setStatus(VehicleStatus.IDLE);
                }
            } else {
                // Linear route fully completed
                vehicle.setCurrentPath(null);
                vehicle.setVehicleStopIndex(0);
                vehicle.setStatus(VehicleStatus.IDLE);
            }
        } else {
            vehicle.setVehicleStopIndex(nextIndex);
            if (!computeNextPath(vehicle, route)) {
                vehicle.setStatus(VehicleStatus.IDLE);
            }
        }
    }

    /**
     * Computes the path from the vehicle's current tile to the stop indicated
     * by {@code vehicle.getVehicleStopIndex()}.
     *
     * @return {@code true} if a path was found and set, {@code false} otherwise
     */
    private boolean computeNextPath(Vehicle vehicle, Route route) {
        List<Stop> stops = route.getStops();
        int targetIndex = vehicle.getVehicleStopIndex();

        if (targetIndex < 0 || targetIndex >= stops.size()) {
            return false;
        }

        Stop target = stops.get(targetIndex);

        // Convert continuous position to tile coordinates
        int fromX = (int) vehicle.getPositionX();
        int fromY = (int) vehicle.getPositionY();
        int toX = (int) target.getPositionX();
        int toY = (int) target.getPositionY();

        List<int[]> path = PathFinder.findPath(fromX, fromY, toX, toY, map);

        if (path.isEmpty() && (fromX != toX || fromY != toY)) {
            // No road connection to the target stop
            return false;
        }

        vehicle.setCurrentPath(path);
        return true;
    }
}
