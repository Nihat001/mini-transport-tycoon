package com.transporttycoon.engine;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.tile.PlainTile;
import com.transporttycoon.model.vehicle.Truck;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PathFinder, VehicleMovementUpdater, and Vehicle movement state.
 *
 * @author Kanan
 */
class VehicleMovementTest {

    // -------------------------------------------------------------------------
    // PathFinder tests
    // -------------------------------------------------------------------------

    /** Builds a plain-tile map of the given size with roads on every tile. */
    private GameMap roadsEverywhere(int w, int h) {
        GameMap map = new GameMap(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                map.setTile(x, y, new PlainTile(x, y));
                map.buildRoad(x, y);
            }
        }
        return map;
    }

    @Test
    void pathFinderSameStartAndEnd() {
        GameMap map = roadsEverywhere(5, 5);
        List<int[]> path = PathFinder.findPath(2, 2, 2, 2, map);

        assertEquals(1, path.size());
        assertArrayEquals(new int[]{2, 2}, path.get(0));
    }

    @Test
    void pathFinderStraightLineHorizontal() {
        GameMap map = roadsEverywhere(5, 1);
        List<int[]> path = PathFinder.findPath(0, 0, 4, 0, map);

        assertFalse(path.isEmpty());
        // First waypoint is start, last is end
        assertArrayEquals(new int[]{0, 0}, path.get(0));
        assertArrayEquals(new int[]{4, 0}, path.get(path.size() - 1));
        // Each consecutive waypoint should be 1 tile apart
        for (int i = 1; i < path.size(); i++) {
            int dx = Math.abs(path.get(i)[0] - path.get(i - 1)[0]);
            int dy = Math.abs(path.get(i)[1] - path.get(i - 1)[1]);
            assertEquals(1, dx + dy, "Waypoints must be adjacent (Manhattan distance 1)");
        }
    }

    @Test
    void pathFinderNoRoadReturnsEmpty() {
        // Map with no roads — start tile is allowed, but endpoint is unreachable
        GameMap map = new GameMap(5, 5);
        for (int y = 0; y < 5; y++) {
            for (int x = 0; x < 5; x++) {
                map.setTile(x, y, new PlainTile(x, y));
            }
        }
        // No roads built -> path from (0,0) to (4,4) is impossible
        List<int[]> path = PathFinder.findPath(0, 0, 4, 4, map);
        assertTrue(path.isEmpty());
    }

    @Test
    void pathFinderRejectsNullMap() {
        assertThrows(IllegalArgumentException.class,
                () -> PathFinder.findPath(0, 0, 1, 1, null));
    }

    @Test
    void pathFinderDestinationReachableWithoutRoadOnIt() {
        // Road covers column 0 entirely; destination (0, 4) has no explicit road
        GameMap map = new GameMap(2, 5);
        for (int y = 0; y < 5; y++) {
            map.setTile(0, y, new PlainTile(0, y));
            map.setTile(1, y, new PlainTile(1, y));
        }
        // build roads on (0,0),(0,1),(0,2),(0,3) but NOT (0,4) — the destination
        for (int y = 0; y < 4; y++) {
            map.buildRoad(0, y);
        }
        // Destination (0,4) has no road but should still be reachable
        List<int[]> path = PathFinder.findPath(0, 0, 0, 4, map);
        assertFalse(path.isEmpty());
        assertArrayEquals(new int[]{0, 4}, path.get(path.size() - 1));
    }

    // -------------------------------------------------------------------------
    // Vehicle movement state tests
    // -------------------------------------------------------------------------

    @Test
    void vehicleInitialMovementStateIsClean() {
        Truck truck = new Truck("t1", 1.0, 1.0);
        assertFalse(truck.hasActivePath());
        assertEquals(0, truck.getPathWaypointIndex());
        assertEquals(0, truck.getVehicleStopIndex());
        assertNull(truck.getCurrentPath());
    }

    @Test
    void setCurrentPathResetsWaypointIndex() {
        Truck truck = new Truck("t1", 1.0, 1.0);
        truck.setPathWaypointIndex(3);

        List<int[]> path = List.of(new int[]{1, 0}, new int[]{2, 0});
        truck.setCurrentPath(path);

        assertEquals(0, truck.getPathWaypointIndex());
        assertTrue(truck.hasActivePath());
    }

    @Test
    void hasActivePathReturnsFalseWhenIndexAtEnd() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        List<int[]> path = List.of(new int[]{1, 0});
        truck.setCurrentPath(path);
        truck.setPathWaypointIndex(1);   // consumed
        assertFalse(truck.hasActivePath());
    }

    @Test
    void setAssignedRouteResetsMovementState() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        truck.setCurrentPath(List.of(new int[]{1, 0}, new int[]{2, 0}));
        truck.setPathWaypointIndex(1);
        truck.setVehicleStopIndex(2);

        Route route = new Route("r1", "Test");
        truck.setAssignedRoute(route);

        assertNull(truck.getCurrentPath());
        assertEquals(0, truck.getPathWaypointIndex());
        assertEquals(0, truck.getVehicleStopIndex());
    }

    // -------------------------------------------------------------------------
    // VehicleMovementUpdater tests
    // -------------------------------------------------------------------------

    private GameMap linearRoadMap;   // 5×1 map with roads from (0,0) to (4,0)
    private List<Vehicle> vehicles;

    @BeforeEach
    void setUp() {
        linearRoadMap = new GameMap(5, 1);
        for (int x = 0; x < 5; x++) {
            linearRoadMap.setTile(x, 0, new PlainTile(x, 0));
            linearRoadMap.buildRoad(x, 0);
        }
        vehicles = new ArrayList<>();
    }

    @Test
    void updaterRejectsNullSupplier() {
        assertThrows(IllegalArgumentException.class,
                () -> new VehicleMovementUpdater(null, linearRoadMap));
    }

    @Test
    void updaterRejectsNullMap() {
        assertThrows(IllegalArgumentException.class,
                () -> new VehicleMovementUpdater(() -> vehicles, null));
    }

    @Test
    void vehicleWithNoRouteRemainsIdle() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap);
        updater.accept(1.0);

        assertEquals(VehicleStatus.IDLE, truck.getStatus());
        assertEquals(0.5, truck.getPositionX(), 1e-9);
        assertEquals(0.5, truck.getPositionY(), 1e-9);
    }

    @Test
    void vehicleMovesTowardFirstStopOnLinearRoute() {
        // Route: stop 0 at tile (0,0) — vehicle's starting tile — then stop 1 at (4,0).
        // Because the vehicle is already at stop 0, it passes through immediately and
        // starts moving toward stop 1 within the same tick.
        Truck truck = new Truck("t1", 0.5, 0.5);  // starts at centre of tile (0,0)
        Route route = new Route("r1", "Test route", false);
        route.addStop(new Stop("s0", "Origin",  0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "Dest",    4.0, 0.0, StopType.DEMAND));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap);

        // Tick: speed=1.5 tiles/sec, delta=1.0s → moves 1.5 tiles toward (4.5, 0.5)
        updater.accept(1.0);

        assertEquals(VehicleStatus.MOVING, truck.getStatus());
        // Vehicle should have advanced from x=0.5 toward x=4.5
        assertTrue(truck.getPositionX() > 0.5, "Vehicle X should have increased");
        assertEquals(0.5, truck.getPositionY(), 1e-6);
    }

    @Test
    void vehicleReachesStopAndBecomesIdleOnLinearRoute() {
        // Vehicle at tile (0,0); two-stop linear route: origin at (0,0) and destination at (2,0).
        // With a large delta the vehicle should reach the final stop and go IDLE.
        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "Short route", false);
        route.addStop(new Stop("s0", "Origin", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "Stop A", 2.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap);

        // One very large tick — vehicle should reach all stops and go IDLE
        updater.accept(100.0);

        assertEquals(VehicleStatus.IDLE, truck.getStatus());
        assertFalse(truck.hasActivePath());
    }

    @Test
    void vehicleLoopsOnCircularRoute() {
        // 4-stop circular route over a 4-tile road map
        GameMap map = new GameMap(4, 1);
        for (int x = 0; x < 4; x++) {
            map.setTile(x, 0, new PlainTile(x, 0));
            map.buildRoad(x, 0);
        }

        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "Circular", true);
        route.addStop(new Stop("s1", "A", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s2", "B", 1.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s3", "C", 2.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s4", "D", 3.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);

        List<Vehicle> vehicleList = new ArrayList<>();
        vehicleList.add(truck);
        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicleList, map);

        // Run many ticks and ensure vehicle never becomes IDLE (circular)
        for (int i = 0; i < 200; i++) {
            updater.accept(0.05);
        }

        assertNotEquals(VehicleStatus.IDLE, truck.getStatus(),
                "Circular route vehicle should never become IDLE");
    }

    @Test
    void negativeDeltaIsIgnored() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "R", false);
        route.addStop(new Stop("s0", "Origin", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "S",      3.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap);
        updater.accept(-1.0);

        // No movement should have occurred
        assertEquals(0.5, truck.getPositionX(), 1e-9);
    }

    @Test
    void vehicleSpeedDeterminesDistanceTraveled() {
        // Truck default speed = 1.5 tiles/sec; tick = 1.0 s → total travel = 1.5 tiles.
        // Stop 0 is at the vehicle's current tile (0,0) so it is crossed with 0 distance cost.
        // Stop 1 is far away; the vehicle travels the full 1.5 tiles toward it.
        // Expected final X = start X (0.5) + 1.5 tiles moved = 2.0
        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "R", false);
        route.addStop(new Stop("s0", "Origin", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "Far",    4.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap);
        updater.accept(1.0);

        // Vehicle starts at (0.5, 0.5), travels 1.5 tiles along the road → x = 2.0
        double expectedX = 0.5 + truck.getSpeed();
        assertEquals(expectedX, truck.getPositionX(), 0.01);
    }
}
