package com.transporttycoon.engine;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleStatus;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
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

    /** Default time a vehicle dwells at each stop before departing (seconds). */
    public static final double DEFAULT_DWELL_SECONDS = 2.0;
    public static final String ROUTE_UNREACHABLE_HINT =
            "Check road or bridge connections.";

    private final Supplier<List<Vehicle>> vehicleSupplier;
    private final GameMap map;
    private final double dwellSeconds;
    private final StopArrivalHandler onStopReached;

    /** Callback fired (once per vehicle) when no road path can be found to the target. */
    private Consumer<String> onNoPathFound;

    /** Tracks vehicle IDs for which a "no path" error has already been reported. */
    private final Set<String> noPathReported = new HashSet<>();

    /**
     * Creates a movement updater with the default dwell time.
     *
     * @param vehicleSupplier supplies the list of vehicles to update each tick
     * @param map             the game map used for path-finding on the road network
     * @throws IllegalArgumentException if either argument is {@code null}
     */
    public VehicleMovementUpdater(Supplier<List<Vehicle>> vehicleSupplier, GameMap map) {
        this(vehicleSupplier, map, DEFAULT_DWELL_SECONDS, (BiConsumer<Vehicle, Stop>) null);
    }

    /**
     * Creates a movement updater with a custom dwell time.
     *
     * @param vehicleSupplier supplies the list of vehicles to update each tick
     * @param map             the game map used for path-finding on the road network
     * @param dwellSeconds    seconds a vehicle waits at each stop before departing
     * @throws IllegalArgumentException if vehicleSupplier or map is {@code null},
     *                                  or dwellSeconds is negative
     */
    public VehicleMovementUpdater(Supplier<List<Vehicle>> vehicleSupplier, GameMap map,
                                  double dwellSeconds) {
        this(vehicleSupplier, map, dwellSeconds, (BiConsumer<Vehicle, Stop>) null);
    }

    /**
     * Creates a movement updater with custom dwell time and stop-arrival callback.
     *
     * @param vehicleSupplier supplies the list of vehicles to update each tick
     * @param map             the game map used for path-finding on the road network
     * @param dwellSeconds    seconds a vehicle waits at each stop before departing
     * @param onStopReached   callback invoked once when a vehicle reaches a stop
     */
    public VehicleMovementUpdater(
            Supplier<List<Vehicle>> vehicleSupplier,
            GameMap map,
            double dwellSeconds,
            BiConsumer<Vehicle, Stop> onStopReached
    ) {
        this(vehicleSupplier, map, dwellSeconds,
                onStopReached == null ? null : (vehicle, stop, travelledDistance) -> onStopReached.accept(vehicle, stop));
    }

    /**
     * Creates a movement updater with custom dwell time and stop-arrival callback
     * that receives the completed route-leg distance in tiles.
     *
     * @param vehicleSupplier supplies the list of vehicles to update each tick
     * @param map             the game map used for path-finding on the road network
     * @param dwellSeconds    seconds a vehicle waits at each stop before departing
     * @param onStopReached   callback invoked once when a vehicle reaches a stop
     */
    public VehicleMovementUpdater(
            Supplier<List<Vehicle>> vehicleSupplier,
            GameMap map,
            double dwellSeconds,
            StopArrivalHandler onStopReached
    ) {
        if (vehicleSupplier == null) {
            throw new IllegalArgumentException("Vehicle supplier cannot be null");
        }
        if (map == null) {
            throw new IllegalArgumentException("Map cannot be null");
        }
        if (dwellSeconds < 0) {
            throw new IllegalArgumentException("Dwell time cannot be negative");
        }
        this.vehicleSupplier = vehicleSupplier;
        this.map = map;
        this.dwellSeconds = dwellSeconds;
        this.onStopReached = onStopReached;
    }

    /**
     * Callback invoked after a vehicle reaches a route stop.
     */
    @FunctionalInterface
    public interface StopArrivalHandler {
        /**
         * Handles one completed stop arrival.
         *
         * @param vehicle vehicle that reached the stop
         * @param stop reached stop
         * @param travelledDistanceTiles distance travelled along the completed path segment
         */
        void accept(Vehicle vehicle, Stop stop, double travelledDistanceTiles);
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

    /**
     * Sets a callback that is invoked (at most once per vehicle) when the
     * path-finder cannot find a road connection to the vehicle's target stop
     * or home garage.  The callback receives a human-readable error message.
     * Pass {@code null} to remove the callback.
     *
     * @param callback the error message consumer, or {@code null}
     */
    public void setOnNoPathFound(Consumer<String> callback) {
        this.onNoPathFound = callback;
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private void updateVehicle(Vehicle vehicle, double deltaSeconds) {
        // Skip vehicles that are broken — they cannot move
        VehicleStatus status = vehicle.getStatus();
        if (status == VehicleStatus.BROKEN) {
            return;
        }

        // MAINTENANCE: vehicle is at the garage being serviced
        if (status == VehicleStatus.MAINTENANCE) {
            double dwell = vehicle.getMaintenanceDwellRemaining();
            if (dwell > 0.0) {
                vehicle.setMaintenanceDwellRemaining(dwell - deltaSeconds);
                return;
            }
            // Maintenance complete — clear flags and fall through to resume route
            vehicle.setMaintenanceDwellRemaining(0.0);
            vehicle.setScheduledForMaintenance(false);
            vehicle.setReturningToGarage(false);
            vehicle.setStatus(VehicleStatus.IDLE);
            status = VehicleStatus.IDLE;
        }

        // Vehicle already IDLE and done returning — nothing to do
        if (status == VehicleStatus.IDLE && vehicle.isReturningToGarage()) {
            return;
        }

        Route route = vehicle.getAssignedRoute();
        if (route == null || !route.isValid()) {
            return;
        }

        // --- Dwell phase: vehicle is waiting at a stop before departing ---
        if (vehicle.tickDwell(deltaSeconds)) {
            // Still dwelling — don't move this tick
            return;
        }
        // Dwell just finished or was already 0 — switch to MOVING if we were LOADING
        if (vehicle.getStatus() == VehicleStatus.LOADING) {
            vehicle.setStatus(VehicleStatus.MOVING);
        }

        // If the vehicle has no active path, compute the next one
        if (!vehicle.hasActivePath()) {
            boolean pathReady = false;
            if (vehicle.isReturningToGarage()) {
                // Try to compute path back to garage
                pathReady = computePathToGarage(vehicle);
                // If no path could be computed, vehicle has arrived (already at garage or unreachable)
                if (!pathReady) {
                    reportNoPath(vehicle, homeGarageName(vehicle));
                    vehicle.setStatus(VehicleStatus.IDLE);
                    return;
                }
            } else {
                // Compute path to next stop on the route
                pathReady = computeNextPath(vehicle, route);
                if (!pathReady) {
                    reportNoPath(vehicle, targetStopName(vehicle, route));
                    vehicle.setStatus(VehicleStatus.IDLE);
                    return;
                }
            }
            // Path found — clear any previous no-path error for this vehicle
            noPathReported.remove(vehicle.getId());
            vehicle.clearRouteErrorMessage();
            vehicle.setStatus(VehicleStatus.MOVING);
        }

        moveAlongPath(vehicle, route, deltaSeconds);
    }

    /**
     * Moves the vehicle along its current path using a <em>time budget</em>.
     *
     * <p>For each waypoint the vehicle is heading toward, the effective speed is
     * computed as {@code vehicle.getSpeed() × terrainSpeedModifier} where the
     * modifier comes from the tile at the waypoint's coordinates.  This means
     * vehicles slow down automatically when crossing forest tiles (0.7×) and
     * travel at full speed on plains (1.0×).</p>
     *
     * <p>May cross multiple waypoints and even multiple stops in a single tick
     * when the vehicle is fast or the delta is large.</p>
     *
     * @param vehicle      the vehicle to move
     * @param route        the vehicle's assigned route
     * @param timeRemaining simulation seconds available this tick
     */
    private void moveAlongPath(Vehicle vehicle, Route route, double timeRemaining) {
        while (timeRemaining > 0.0) {
            List<int[]> path = vehicle.getCurrentPath();
            int wpIndex = vehicle.getPathWaypointIndex();

            // Path fully consumed — vehicle has arrived at current target stop
            if (path == null || wpIndex >= path.size()) {
                onReachedStop(vehicle, route);
                // Stop processing for this tick while the vehicle dwells at the
                // reached stop. The outbound path is computed when dwell ends.
                if (vehicle.getDwellTimeRemaining() > 0.0
                        || vehicle.getStatus() == VehicleStatus.LOADING
                        || !vehicle.hasActivePath()) {
                    return;
                }
                // New path ready — continue the loop with remaining time
                continue;
            }

            int wpX = path.get(wpIndex)[0];
            int wpY = path.get(wpIndex)[1];

            // Scale vehicle speed by the terrain modifier of the tile being entered
            double speedModifier = terrainSpeedModifier(wpX, wpY);
            double effectiveSpeed = vehicle.getSpeed() * speedModifier;

            // Tile centres sit at (tileX + 0.5, tileY + 0.5)
            double targetX = wpX + 0.5;
            double targetY = wpY + 0.5;
            double dx = targetX - vehicle.getPositionX();
            double dy = targetY - vehicle.getPositionY();
            double dist = Math.sqrt(dx * dx + dy * dy);

            if (effectiveSpeed <= 0.0) {
                // Impassable terrain on the path (should not happen normally since
                // A* only routes on road tiles, but guard defensively)
                return;
            }

            double timeToReach = dist / effectiveSpeed;

            if (timeToReach <= timeRemaining) {
                // Snap to waypoint and continue with leftover time
                vehicle.setPosition(targetX, targetY);
                timeRemaining -= timeToReach;
                vehicle.setPathWaypointIndex(wpIndex + 1);
            } else {
                // Partial step — consume all remaining time
                double distanceTraveled = effectiveSpeed * timeRemaining;
                double ratio = distanceTraveled / dist;
                vehicle.setPosition(
                        vehicle.getPositionX() + dx * ratio,
                        vehicle.getPositionY() + dy * ratio
                );
                timeRemaining = 0.0;
            }
        }
    }

    /**
     * Returns the speed modifier of the tile at the given map coordinates.
     * Returns {@code 1.0} if the tile is {@code null} or out of bounds (fail-safe).
     */
    private double terrainSpeedModifier(int x, int y) {
        if (!map.isInsideBounds(x, y)) {
            return 1.0;
        }
        com.transporttycoon.model.tile.Tile tile = map.getTile(x, y);
        return (tile != null) ? tile.getSpeedModifier() : 1.0;
    }

    /**
     * Called when the vehicle finishes the path segment to its current target
     * stop.  Applies dwell time and decides the next stop based on the route
     * type.
     *
     * <ul>
     *   <li><b>Circular routes</b> — always advance forward, wrapping at the end.</li>
     *   <li><b>Linear routes</b> — vehicles travel forward stop-by-stop and stop
     *       permanently (IDLE) when the final destination is reached.</li>
     * </ul>
     */
    private void onReachedStop(Vehicle vehicle, Route route) {
        // If the vehicle was returning to garage, it has arrived home.
        if (vehicle.isReturningToGarage()) {
            vehicle.setCurrentPath(null);
            if (vehicle.isScheduledForMaintenance()) {
                // Start maintenance dwell — VehicleMovementUpdater will tick it down
                vehicle.setStatus(VehicleStatus.MAINTENANCE);
            } else {
                // Normal linear-route end — park idle
                vehicle.setStatus(VehicleStatus.IDLE);
            }
            return;
        }

        List<Stop> stops = route.getStops();
        int currentIndex = vehicle.getVehicleStopIndex();
        Stop reachedStop = stops.get(currentIndex);
        double travelledDistanceTiles = calculatePathDistance(vehicle.getCurrentPath());

        if (onStopReached != null) {
            onStopReached.accept(vehicle, reachedStop, travelledDistanceTiles);
        }

        // Dwell at the stop before moving to the next one. Clear the consumed
        // path so departure always computes a fresh path after loading/unloading.
        vehicle.setDwellTimeRemaining(dwellSeconds);
        vehicle.setStatus(VehicleStatus.LOADING);
        vehicle.setCurrentPath(null);
        vehicle.setPathWaypointIndex(0);

        if (route.isCircular()) {
            // Circular: always move forward, wrap around
            int nextIndex = (currentIndex + 1) % stops.size();
            vehicle.setVehicleStopIndex(nextIndex);
            departImmediatelyIfNoDwell(vehicle, route);
        } else {
            // Linear: advance until the final stop, then return to garage.
            if (currentIndex >= stops.size() - 1) {
                // Reached the final stop — mark for garage return (will compute path after dwell)
                vehicle.setReturningToGarage(true);
                departImmediatelyIfNoDwell(vehicle, route);
                return;
            }
            vehicle.setVehicleStopIndex(currentIndex + 1);
            departImmediatelyIfNoDwell(vehicle, route);
        }
    }

    private double calculatePathDistance(List<int[]> path) {
        if (path == null || path.size() <= 1) {
            return 0.0;
        }
        return path.size() - 1.0;
    }

    private void departImmediatelyIfNoDwell(Vehicle vehicle, Route route) {
        if (dwellSeconds > 0.0) {
            return;
        }
        vehicle.setStatus(VehicleStatus.MOVING);
        boolean pathReady;
        if (vehicle.isReturningToGarage()) {
            pathReady = computePathToGarage(vehicle);
            if (!pathReady) {
                reportNoPath(vehicle, homeGarageName(vehicle));
            }
        } else {
            pathReady = computeNextPath(vehicle, route);
            if (!pathReady) {
                reportNoPath(vehicle, targetStopName(vehicle, route));
            }
        }
        if (!pathReady) {
            vehicle.setStatus(VehicleStatus.IDLE);
        } else {
            noPathReported.remove(vehicle.getId());
            vehicle.clearRouteErrorMessage();
        }
    }

    /**
     * Fires the {@link #onNoPathFound} callback for the given vehicle exactly
     * once (until the vehicle successfully obtains a path and the ID is cleared).
     */
    private void reportNoPath(Vehicle vehicle, String target) {
        String message = "Route unreachable: no connected road path to " + target + ". "
                + ROUTE_UNREACHABLE_HINT;
        vehicle.setRouteErrorMessage(message);
        if (onNoPathFound != null && noPathReported.add(vehicle.getId())) {
            onNoPathFound.accept("Vehicle " + vehicle.getId() + ": " + message);
        }
    }

    /**
     * Returns a display name for the stop the vehicle is currently targeting.
     */
    private String targetStopName(Vehicle vehicle, Route route) {
        int idx = vehicle.getVehicleStopIndex();
        List<Stop> stops = route.getStops();
        if (idx >= 0 && idx < stops.size()) {
            return "next stop \"" + stops.get(idx).getName() + "\"";
        }
        return "next stop";
    }

    private String homeGarageName(Vehicle vehicle) {
        return "home garage at (" + (int) vehicle.getHomeGarageX()
                + "," + (int) vehicle.getHomeGarageY() + ")";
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

    /**
     * Computes the path from the vehicle's current tile back to its home garage.
     *
     * @return {@code true} if a path was found or already at garage, {@code false} if unreachable
     */
    private boolean computePathToGarage(Vehicle vehicle) {
        int fromX = (int) vehicle.getPositionX();
        int fromY = (int) vehicle.getPositionY();
        int toX = (int) vehicle.getHomeGarageX();
        int toY = (int) vehicle.getHomeGarageY();

        // Already at garage
        if (fromX == toX && fromY == toY) {
            vehicle.setCurrentPath(null);
            return true;
        }

        List<int[]> path = PathFinder.findPath(fromX, fromY, toX, toY, map);

        if (path.isEmpty()) {
            // No path found and not at garage — unreachable
            return false;
        }

        vehicle.setCurrentPath(path);
        return true;
    }
}
