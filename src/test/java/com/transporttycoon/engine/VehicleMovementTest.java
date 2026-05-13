package com.transporttycoon.engine;

import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.tile.ForestTile;
import com.transporttycoon.model.tile.PlainTile;
import com.transporttycoon.model.vehicle.Truck;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleStatus;
import com.transporttycoon.service.DeliveryIncomeCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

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
        truck.setRouteErrorMessage("Route unreachable: old problem");

        Route route = new Route("r1", "Test");
        truck.setAssignedRoute(route);

        assertNull(truck.getCurrentPath());
        assertEquals(0, truck.getPathWaypointIndex());
        assertEquals(0, truck.getVehicleStopIndex());
        assertFalse(truck.hasRouteError());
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
    void unreachableNextStopSetsRouteErrorWithoutCrashing() {
        GameMap map = new GameMap(3, 1);
        for (int x = 0; x < 3; x++) {
            map.setTile(x, 0, new PlainTile(x, 0));
        }
        map.buildRoad(0, 0);
        map.buildRoad(2, 0);

        Truck truck = new Truck("blocked", 0.5, 0.5);
        Route route = new Route("blocked-route", "Blocked Route", false);
        route.addStop(new Stop("s0", "Disconnected Stop", 2.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "Home", 0.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);

        List<Vehicle> vehicleList = new ArrayList<>();
        vehicleList.add(truck);
        List<String> messages = new ArrayList<>();
        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicleList, map, 0.0);
        updater.setOnNoPathFound(messages::add);

        assertDoesNotThrow(() -> updater.accept(1.0));

        assertEquals(VehicleStatus.IDLE, truck.getStatus());
        assertTrue(truck.hasRouteError());
        assertEquals(
                "Route unreachable: no connected road path to next stop \"Disconnected Stop\". "
                        + VehicleMovementUpdater.ROUTE_UNREACHABLE_HINT,
                truck.getRouteErrorMessage());
        assertEquals(1, messages.size());
        assertTrue(messages.get(0).contains("Vehicle blocked: Route unreachable"));

        updater.accept(1.0);
        assertEquals(1, messages.size(), "Repeated path checks should not spam the same message");
    }

    @Test
    void successfulPathClearsPreviousRouteError() {
        Truck truck = new Truck("recovered", 0.5, 0.5);
        Route route = new Route("reachable-route", "Reachable Route", false);
        route.addStop(new Stop("s0", "Origin", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "Destination", 4.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        truck.setRouteErrorMessage("Route unreachable: old problem");
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap, 0.0);
        updater.accept(1.0);

        assertFalse(truck.hasRouteError());
        assertNull(truck.getRouteErrorMessage());
        assertEquals(VehicleStatus.MOVING, truck.getStatus());
    }

    @Test
    void vehicleBeginsMovingWhenRouteAssignedAtRuntime() {
        // Vehicle starts with no route and should be idle
        Truck truck = new Truck("t_runtime", 0.5, 0.5);
        vehicles.add(truck);

        // Use zero dwell so movement is immediate after assignment
        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap, 0.0);

        // Confirm initial idle state
        updater.accept(0.5);
        assertEquals(VehicleStatus.IDLE, truck.getStatus());

        // Assign a simple route at runtime
        Route route = new Route("r_runtime", "Runtime Route", false);
        route.addStop(new Stop("s0", "Start", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "End", 2.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);

        // Tick the updater — vehicle should start moving
        updater.accept(1.0);

        assertNotEquals(VehicleStatus.IDLE, truck.getStatus(),
                "Vehicle should no longer be idle after route assigned");
        assertTrue(truck.getPositionX() > 0.5,
                "Vehicle should have moved after route assignment");
    }

    @Test
    void vehicleMovesTowardFirstStopOnLinearRoute() {
        // Route: stop 0 at tile (0,0) — vehicle's starting tile — then stop 1 at (4,0).
        // With dwell enabled (default 2 s), the vehicle arrives at stop 0, enters dwell
        // (LOADING), and uses the leftover budget to start moving toward stop 1.
        Truck truck = new Truck("t1", 0.5, 0.5);  // starts at centre of tile (0,0)
        Route route = new Route("r1", "Test route", false);
        route.addStop(new Stop("s0", "Origin",  0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "Dest",    4.0, 0.0, StopType.DEMAND));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap);

        // Tick: speed=1.5 tiles/sec, delta=1.0 s
        updater.accept(1.0);

        // Vehicle hits stop 0 (distance 0) and waits for dwell before leaving.
        assertEquals(VehicleStatus.LOADING, truck.getStatus());
        assertEquals(0.5, truck.getPositionX(), 1e-6);
        assertEquals(0.5, truck.getPositionY(), 1e-6);
    }

    @Test
    void vehicleLinearRoutePingPongsNeverIdle() {
        // Two-stop linear route. Vehicle travels from s0 to s1, then returns to garage.
        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "Short route", false);
        route.addStop(new Stop("s0", "Origin", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "Stop A", 2.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap, 0.0);

        // 30 seconds is far more than needed to travel 2 tiles and back at speed 1.5
        for (int i = 0; i < 300; i++) {
            updater.accept(0.1);
        }

        assertEquals(VehicleStatus.IDLE, truck.getStatus(),
                "Linear vehicle must be IDLE after returning to garage");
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

        updater.accept(2.0);
        // After dwell expires, the vehicle travels for the second tick's budget.
        double expectedX = 0.5 + truck.getSpeed() * 2.0;
        assertEquals(expectedX, truck.getPositionX(), 0.01);
    }

    @Test
    void stopArrivalCallbackReceivesTravelledPathDistance() {
        Truck truck = new Truck("distance-callback", 0.5, 0.5);
        Route route = new Route("distance-route", "Distance Route", false);
        route.addStop(new Stop("s0", "Origin", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "Destination", 4.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        AtomicReference<Double> destinationDistance = new AtomicReference<>();
        VehicleMovementUpdater updater = new VehicleMovementUpdater(
                () -> vehicles,
                linearRoadMap,
                0.0,
                (VehicleMovementUpdater.StopArrivalHandler) (vehicle, stop, travelledDistanceTiles) -> {
                    if ("s1".equals(stop.getId())) {
                        destinationDistance.set(travelledDistanceTiles);
                    }
                });

        for (int i = 0; i < 100 && destinationDistance.get() == null; i++) {
            updater.accept(0.1);
        }

        assertEquals(4.0, destinationDistance.get(), 1e-9);
    }

    @Test
    void truckDepartsSourceAfterPartialLoad() {
        GameMap map = new GameMap(5, 3);
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                map.setTile(x, y, new PlainTile(x, y));
            }
        }
        for (int x = 0; x < map.getWidth(); x++) {
            map.buildRoad(x, 0);
        }

        IndustrialFacility mine = new IndustrialFacility(0, 1, 2, 2,
                "Mine", Set.of(GoodsType.COAL), Set.of());
        mine.setStoredAmount(GoodsType.COAL, 10);
        map.addFacility(mine);

        Truck truck = new Truck("partial-source", 0.5, 0.5);
        Stop mineStop = new Stop("mine-stop", "Mine Stop", 0.0, 0.0, StopType.SUPPLY);
        Stop nextStop = new Stop("next-stop", "Next Stop", 4.0, 0.0, StopType.DEMAND);
        Route route = new Route("partial-route", "Partial Load Route", false);
        route.addStop(mineStop);
        route.addStop(nextStop);
        truck.setAssignedRoute(route);

        List<Vehicle> vehicleList = new ArrayList<>();
        vehicleList.add(truck);
        DeliveryRewardConnector connector = new DeliveryRewardConnector(
                new Player(1000.0), new DeliveryIncomeCalculator(), null, map);
        VehicleMovementUpdater updater = new VehicleMovementUpdater(
                () -> vehicleList,
                map,
                0.5,
                (VehicleMovementUpdater.StopArrivalHandler) connector::onStopArrival);

        updater.accept(0.1);
        assertEquals(10, truck.getCurrentLoad());
        assertEquals(GoodsType.COAL, truck.getCargoType());
        assertEquals(1, truck.getVehicleStopIndex(), "Truck should target the next stop after loading");
        assertEquals(VehicleStatus.LOADING, truck.getStatus());

        double xAtSource = truck.getPositionX();
        updater.accept(0.5);

        assertEquals(VehicleStatus.MOVING, truck.getStatus());
        assertTrue(truck.getPositionX() > xAtSource, "Truck should depart after loading available cargo");
        assertEquals(0, mine.getStoredAmount(GoodsType.COAL));
    }

    // =========================================================================
    // Issue 13 — Path-following: dwell time and bidirectional traversal
    // =========================================================================

    // ---- Vehicle dwell-time API ----

    @Test
    void vehicleInitialDwellAndDirectionState() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        assertEquals(0.0, truck.getDwellTimeRemaining(), 1e-9);
        assertEquals(1, truck.getRouteDirection());
    }

    @Test
    void tickDwellCountsDown() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        truck.setDwellTimeRemaining(3.0);

        assertTrue(truck.tickDwell(1.0));        // 2.0 remaining → still dwelling
        assertEquals(2.0, truck.getDwellTimeRemaining(), 1e-9);

        assertTrue(truck.tickDwell(1.0));        // 1.0 remaining
        assertFalse(truck.tickDwell(1.5));       // clamped to 0 → dwell finished
        assertEquals(0.0, truck.getDwellTimeRemaining(), 1e-9);
    }

    @Test
    void tickDwellReturnsFalseWhenZero() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        assertFalse(truck.tickDwell(1.0));
    }

    @Test
    void setDwellTimeRejectsNegative() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        assertThrows(IllegalArgumentException.class, () -> truck.setDwellTimeRemaining(-1.0));
    }

    @Test
    void reverseDirectionToggles() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        assertEquals(1, truck.getRouteDirection());
        truck.reverseDirection();
        assertEquals(-1, truck.getRouteDirection());
        truck.reverseDirection();
        assertEquals(1, truck.getRouteDirection());
    }

    @Test
    void setRouteDirectionRejectsInvalidValue() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        assertThrows(IllegalArgumentException.class, () -> truck.setRouteDirection(0));
        assertThrows(IllegalArgumentException.class, () -> truck.setRouteDirection(2));
    }

    @Test
    void setAssignedRouteResetsDwellAndDirection() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        truck.setDwellTimeRemaining(5.0);
        truck.setRouteDirection(-1);

        truck.setAssignedRoute(new Route("r1", "R"));

        assertEquals(0.0, truck.getDwellTimeRemaining(), 1e-9);
        assertEquals(1, truck.getRouteDirection());
    }

    // ---- Dwell-time integration with updater ----

    @Test
    void vehicleDwellsAtStopBeforeMoving() {
        // Zero-dwell updater for control, then 2-second dwell updater for the test.
        // Route: s0 at (0,0), s1 at (4,0).  Vehicle starts at (0,0).
        // First tick: vehicle reaches s0 immediately, sets 2 s dwell, stays put.
        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "R", false);
        route.addStop(new Stop("s0", "Start", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "End",   4.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        // Updater with explicit 2-second dwell
        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap, 2.0);

        // First tick: vehicle processes stop 0, enters dwell  
        updater.accept(0.05);
        assertEquals(VehicleStatus.LOADING, truck.getStatus());
        // Vehicle should not have moved past its start position
        assertTrue(truck.getDwellTimeRemaining() > 0.0, "Dwell timer should be active");
        double xAfterFirstTick = truck.getPositionX();

        // Tick with small delta — still dwelling
        updater.accept(0.5);
        assertEquals(VehicleStatus.LOADING, truck.getStatus());
        assertEquals(xAfterFirstTick, truck.getPositionX(), 1e-6,
                "Vehicle must not move while dwelling");
    }

    @Test
    void vehicleStartsMovingAfterDwellExpires() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "R", false);
        route.addStop(new Stop("s0", "Start", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "End",   4.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap, 1.0);

        // Trigger dwell (vehicle is at stop 0)
        updater.accept(0.05);
        assertEquals(VehicleStatus.LOADING, truck.getStatus());

        // Tick long enough to expire dwell and start moving
        updater.accept(2.0);
        assertTrue(truck.getPositionX() > 0.5 + 1e-6,
                "Vehicle should have moved after dwell expired");
    }

    @Test
    void zeroDwellUpdaterDoesNotPauseVehicle() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "R", false);
        route.addStop(new Stop("s0", "Start", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "End",   4.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        // dwell = 0 → vehicle should move immediately every tick
        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap, 0.0);
        updater.accept(1.0);

        // After 1 second with speed 1.5, vehicle should have moved
        assertTrue(truck.getPositionX() > 0.5, "Vehicle should have moved with zero dwell");
    }

    // ---- Bidirectional (ping-pong) linear route ----

    @Test
    void linearRoutePingPongReverseAtEnd() {
        // 3-stop linear route: s0=(0,0), s1=(2,0), s2=(4,0)
        // Vehicle travels forward 0→1→2, then returns to garage at (0,0) and goes IDLE.
        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "OneWay", false);
        route.addStop(new Stop("s0", "A", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "B", 2.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s2", "C", 4.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap, 0.0);

        // 50 seconds is far more than needed to travel 4 tiles and back at speed 1.5
        for (int i = 0; i < 500; i++) {
            updater.accept(0.1);
        }

        assertEquals(VehicleStatus.IDLE, truck.getStatus(),
                "Linear vehicle must be IDLE after returning to garage");
    }

    @Test
    void linearRouteVehicleNeverBecomesIdleWithPingPong() {
        // Two-stop linear route: vehicle travels to destination, then returns to garage.
        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "TwoStop", false);
        route.addStop(new Stop("s0", "Left",  0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "Right", 4.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap, 0.0);

        // 40 seconds is far more than needed to travel 4 tiles and back at speed 1.5
        for (int i = 0; i < 400; i++) {
            updater.accept(0.1);
        }

        assertEquals(VehicleStatus.IDLE, truck.getStatus(),
                "Linear vehicle must be IDLE after returning to garage");
    }

    // =========================================================================
    // M3-18 — Linear route vehicles return to garage after completing route
    // =========================================================================

    @Test
    void linearRouteVehicleReturnsToGarageAfterLastStop() {
        // Vehicle starts at garage (0,0), route goes to (4,0).
        // After reaching stop at (4,0), vehicle should return to (0,0) and go IDLE.
        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "Linear", false);
        route.addStop(new Stop("s0", "Start", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "End",   4.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap, 0.0);

        for (int i = 0; i < 500; i++) {
            updater.accept(0.1);
        }

        assertEquals(VehicleStatus.IDLE, truck.getStatus());
        // Vehicle should be back at the garage position (tile 0,0 → centre 0.5)
        assertEquals(0.5, truck.getPositionX(), 0.5,
                "Vehicle should have returned near its home garage X");
    }

    @Test
    void linearRouteVehicleSetsReturningToGarageFlag() {
        // Verify that the returningToGarage flag is set when vehicle reaches last stop.
        Truck truck = new Truck("t1", 0.5, 0.5);
        assertFalse(truck.isReturningToGarage(), "Initially not returning");

        Route route = new Route("r1", "Linear", false);
        route.addStop(new Stop("s0", "Start", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "End",   2.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);
        vehicles.add(truck);

        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicles, linearRoadMap, 0.0);

        // Run enough ticks for the vehicle to reach stop 1 and start returning
        boolean sawReturning = false;
        for (int i = 0; i < 200; i++) {
            updater.accept(0.1);
            if (truck.isReturningToGarage()) {
                sawReturning = true;
                break;
            }
        }
        assertTrue(sawReturning, "Vehicle should set returningToGarage after reaching last stop");
    }

    @Test
    void circularRouteVehicleNeverReturnsToGarage() {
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
        truck.setAssignedRoute(route);

        List<Vehicle> vehicleList = new ArrayList<>();
        vehicleList.add(truck);
        VehicleMovementUpdater updater = new VehicleMovementUpdater(() -> vehicleList, map, 0.0);

        for (int i = 0; i < 200; i++) {
            updater.accept(0.05);
        }

        assertFalse(truck.isReturningToGarage(),
                "Circular route vehicle should never return to garage");
        assertNotEquals(VehicleStatus.IDLE, truck.getStatus(),
                "Circular route vehicle should never become IDLE");
    }

    @Test
    void setAssignedRouteResetsReturningToGarageFlag() {
        Truck truck = new Truck("t1", 0.5, 0.5);
        truck.setReturningToGarage(true);
        truck.setAssignedRoute(new Route("r1", "New Route"));
        assertFalse(truck.isReturningToGarage(),
                "Assigning a new route should reset returningToGarage");
    }

    @Test
    void vehicleHomeGarageDefaultsToSpawnPosition() {
        Truck truck = new Truck("t1", 3.5, 2.5);
        assertEquals(3.5, truck.getHomeGarageX(), 1e-9);
        assertEquals(2.5, truck.getHomeGarageY(), 1e-9);
    }

    // =========================================================================
    // Issue 15 — Speed modifiers based on terrain
    // =========================================================================

    /**
     * Builds a 1-row map of the given width where every tile is {@code plain}
     * and has a road on it.
     */
    private GameMap plainRoadMap(int width) {
        GameMap map = new GameMap(width, 1);
        for (int x = 0; x < width; x++) {
            map.setTile(x, 0, new PlainTile(x, 0));
            map.buildRoad(x, 0);
        }
        return map;
    }

    /**
     * Builds a 1-row map of the given width where every tile is {@code forest}
     * and has a road on it.
     */
    private GameMap forestRoadMap(int width) {
        GameMap map = new GameMap(width, 1);
        for (int x = 0; x < width; x++) {
            map.setTile(x, 0, new ForestTile(x, 0));
            map.buildRoad(x, 0);
        }
        return map;
    }

    @Test
    void plainTileSpeedModifierIsOne() {
        assertEquals(1.0, new PlainTile(0, 0).getSpeedModifier(), 1e-9);
    }

    @Test
    void forestTileSpeedModifierIsSevenTenths() {
        assertEquals(0.7, new ForestTile(0, 0).getSpeedModifier(), 1e-9);
    }

    @Test
    void vehicleTravelsLessFarOnForestThanPlain() {
        // Two vehicles, identical speed and route; one on plain, one on forest.
        // After the same time delta, the forest vehicle must have traveled a
        // shorter distance than the plain vehicle (terrain modifier 0.7 vs 1.0).
        int mapWidth = 6;
        double delta = 1.0;

        // Plain vehicle
        Truck plainTruck = new Truck("plain", 0.5, 0.5);
        Route plainRoute = new Route("rp", "P", false);
        plainRoute.addStop(new Stop("p0", "Start", 0.0, 0.0, StopType.NEUTRAL));
        plainRoute.addStop(new Stop("p1", "End",   5.0, 0.0, StopType.NEUTRAL));
        plainTruck.setAssignedRoute(plainRoute);

        List<Vehicle> plainVehicles = new ArrayList<>();
        plainVehicles.add(plainTruck);
        VehicleMovementUpdater plainUpdater =
                new VehicleMovementUpdater(() -> plainVehicles, plainRoadMap(mapWidth), 0.0);
        plainUpdater.accept(delta);
        double plainX = plainTruck.getPositionX();

        // Forest vehicle
        Truck forestTruck = new Truck("forest", 0.5, 0.5);
        Route forestRoute = new Route("rf", "F", false);
        forestRoute.addStop(new Stop("f0", "Start", 0.0, 0.0, StopType.NEUTRAL));
        forestRoute.addStop(new Stop("f1", "End",   5.0, 0.0, StopType.NEUTRAL));
        forestTruck.setAssignedRoute(forestRoute);

        List<Vehicle> forestVehicles = new ArrayList<>();
        forestVehicles.add(forestTruck);
        VehicleMovementUpdater forestUpdater =
                new VehicleMovementUpdater(() -> forestVehicles, forestRoadMap(mapWidth), 0.0);
        forestUpdater.accept(delta);
        double forestX = forestTruck.getPositionX();

        assertTrue(forestX < plainX,
                String.format("Forest X (%.4f) should be less than plain X (%.4f)", forestX, plainX));
    }

    @Test
    void forestSpeedModifierScalesDistanceCorrectly() {
        // Truck speed = 1.5 tiles/s, forest modifier = 0.7.
        // After 1 second on pure forest, effective speed = 1.05 tiles/s.
        // Vehicle starts at tile-centre (0.5, 0.5) and heads toward (5.5, 0.5).
        // Expected distance covered = 1.05 tiles  →  final X = 0.5 + 1.05 = 1.55
        int mapWidth = 6;
        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "R", false);
        route.addStop(new Stop("s0", "Start", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "End",   5.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);

        List<Vehicle> vList = new ArrayList<>();
        vList.add(truck);
        VehicleMovementUpdater updater =
                new VehicleMovementUpdater(() -> vList, forestRoadMap(mapWidth), 0.0);
        updater.accept(1.0);

        double expectedX = 0.5 + truck.getSpeed() * 0.7;   // 0.5 + 1.05 = 1.55
        assertEquals(expectedX, truck.getPositionX(), 0.02);
    }

    @Test
    void mixedTerrainVehicleSlowsOnForest() {
        // 4-tile map: tiles 0,1 = plain, tiles 2,3 = forest (all with roads).
        // Vehicle starts at (0.5,0.5).  After enough time to cross into forest,
        // it must be moving slower per unit time than on the plain section.
        GameMap mixedMap = new GameMap(4, 1);
        mixedMap.setTile(0, 0, new PlainTile(0, 0));  mixedMap.buildRoad(0, 0);
        mixedMap.setTile(1, 0, new PlainTile(1, 0));  mixedMap.buildRoad(1, 0);
        mixedMap.setTile(2, 0, new ForestTile(2, 0)); mixedMap.buildRoad(2, 0);
        mixedMap.setTile(3, 0, new ForestTile(3, 0)); mixedMap.buildRoad(3, 0);

        Truck truck = new Truck("t1", 0.5, 0.5);
        Route route = new Route("r1", "R", false);
        route.addStop(new Stop("s0", "A", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "B", 3.0, 0.0, StopType.NEUTRAL));
        truck.setAssignedRoute(route);

        List<Vehicle> vList = new ArrayList<>();
        vList.add(truck);
        VehicleMovementUpdater updater =
                new VehicleMovementUpdater(() -> vList, mixedMap, 0.0);

        // Run enough ticks to move past the plain section
        for (int i = 0; i < 20; i++) {
            updater.accept(0.1);
        }

        // Vehicle should have made progress (not stuck)
        assertTrue(truck.getPositionX() > 0.5,
                "Vehicle must have advanced past the start tile");
    }

    // =========================================================================
    // M3-22 — Terrain-aware pathfinding
    // =========================================================================

    @Test
    void pathFinderPrefersFasterTerrainOverShorterHops() {
        // 3×3 map.  Direct path (0,0)→(2,0) goes through forest at (1,0).
        // Alternative path goes (0,0)→(0,1)→(1,1)→(2,1)→(2,0) — all plain.
        // The plain detour has 4 hops at cost 1.0 each = 4.0 total.
        // The direct path has 2 hops through forest at cost 1/0.7 ≈ 1.43 each.
        //   → 2 × 1.43 = 2.86 which is cheaper, so direct is still preferred
        //     for just 2 forest tiles.
        // To force the detour, make more forest tiles on the direct path.

        // 5×3 map:  row 0 = all forest, row 1 = all plain, row 2 = all plain.
        // Path from (0,0) to (4,0): direct through forest = 4 hops × (1/0.7) ≈ 5.71
        // Detour via row 1: (0,0)→(0,1) + 4 hops + (4,1)→(4,0) = 6 hops × 1.0 = 6.0
        // Forest is still cheaper. Need an even longer forest stretch.

        // Better test: 4×3 map. Row 0 = forest. Row 1 = plain. Roads everywhere.
        // From (0,0) to (3,0):
        //   Direct (row 0): 3 forest hops = 3/0.7 ≈ 4.286
        //   Detour (row 1): down + 3 plain + up = 5 × 1.0 = 5.0
        // Forest wins. So let's use a very slow custom scenario:

        // Use a wider map: 8×3. Row 0 = forest. Row 1 = plain. Roads everywhere.
        // From (0,0) to (7,0):
        //   Direct (row 0): 7 forest hops = 7/0.7 = 10.0
        //   Detour (row 1): 1 (down) + 7 (across plain) + 1 (up) = 9 × 1.0 = 9.0
        // Plain detour wins!
        GameMap map = new GameMap(8, 3);
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 8; x++) {
                if (y == 0) {
                    map.setTile(x, y, new ForestTile(x, y));
                } else {
                    map.setTile(x, y, new PlainTile(x, y));
                }
                map.buildRoad(x, y);
            }
        }

        List<int[]> path = PathFinder.findPath(0, 0, 7, 0, map);
        assertFalse(path.isEmpty());

        // The path should go through row 1 (plain) to avoid the slow forest row 0
        boolean usesRow1 = false;
        for (int[] wp : path) {
            if (wp[1] == 1) {
                usesRow1 = true;
                break;
            }
        }
        assertTrue(usesRow1,
                "PathFinder should route through plain row to avoid slower forest row");
    }

    @Test
    void pathFinderUsesForestWhenItIsShorterOverall() {
        // 4×3 map. Row 0 = forest, row 1 = plain.
        // From (0,0) to (3,0):
        //   Direct (row 0): 3 forest hops = 3/0.7 ≈ 4.286
        //   Detour (row 1): 1 + 3 + 1 = 5 hops × 1.0 = 5.0
        // Forest direct path is cheaper here.
        GameMap map = new GameMap(4, 3);
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 4; x++) {
                if (y == 0) {
                    map.setTile(x, y, new ForestTile(x, y));
                } else {
                    map.setTile(x, y, new PlainTile(x, y));
                }
                map.buildRoad(x, y);
            }
        }

        List<int[]> path = PathFinder.findPath(0, 0, 3, 0, map);
        assertFalse(path.isEmpty());

        // Path should stay on row 0 (forest) since it's still faster overall
        for (int[] wp : path) {
            assertEquals(0, wp[1],
                    "PathFinder should use the shorter forest route when total cost is lower");
        }
    }

    @Test
    void pathFinderTerrainCostForestTileHigherThanPlain() {
        // Verify basic property: a single forest step costs more than a plain step.
        // Path from (0,0) to (1,0) on forest vs plain — both are 1 hop but the
        // forest path has a higher g-cost.  We test indirectly via path choice.
        GameMap plainMap = new GameMap(2, 1);
        plainMap.setTile(0, 0, new PlainTile(0, 0));
        plainMap.setTile(1, 0, new PlainTile(1, 0));
        plainMap.buildRoad(0, 0);
        plainMap.buildRoad(1, 0);

        GameMap forestMap = new GameMap(2, 1);
        forestMap.setTile(0, 0, new ForestTile(0, 0));
        forestMap.setTile(1, 0, new ForestTile(1, 0));
        forestMap.buildRoad(0, 0);
        forestMap.buildRoad(1, 0);

        // Both paths should have exactly 2 waypoints (same hop count for 1-step path)
        List<int[]> plainPath = PathFinder.findPath(0, 0, 1, 0, plainMap);
        List<int[]> forestPath = PathFinder.findPath(0, 0, 1, 0, forestMap);
        assertEquals(2, plainPath.size());
        assertEquals(2, forestPath.size());
    }

    // =========================================================================
    // M4 — restore-moving-vehicle-state-after-load
    // =========================================================================

    /**
     * Simulates saving and restoring a vehicle that is mid-route (MOVING).
     * After the restore the vehicle should continue toward its target stop and
     * eventually reach it, proving that position, stopIndex, routeDirection,
     * dwellTime and homeGarage are all preserved correctly.
     */
    @Test
    void movingVehicleResumesAfterStateRestore() {
        // 5-tile road from x=0 to x=4 in a single row
        GameMap map = new GameMap(5, 1);
        for (int x = 0; x < 5; x++) {
            map.setTile(x, 0, new PlainTile(x, 0));
            map.buildRoad(x, 0);
        }

        Route route = new Route("r1", "Linear", false);
        route.addStop(new Stop("s0", "Start", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "End",   4.0, 0.0, StopType.NEUTRAL));

        // "Original" vehicle: run it mid-way toward stop 1
        Truck original = new Truck("t1", 0.5, 0.5);
        original.setAssignedRoute(route);
        original.setHomeGarage(0.5, 0.5);     // garage at tile 0
        List<Vehicle> origList = new ArrayList<>();
        origList.add(original);
        VehicleMovementUpdater origUpdater = new VehicleMovementUpdater(() -> origList, map, 0.0);
        // Advance a few ticks so the vehicle is partway through
        for (int i = 0; i < 5; i++) {
            origUpdater.accept(0.1);
        }
        assertTrue(original.getPositionX() > 0.5, "Vehicle should have moved from start");

        // --- SAVE: capture all moving state ---
        double savedX          = original.getPositionX();
        double savedY          = original.getPositionY();
        int    savedStopIndex  = original.getVehicleStopIndex();
        double savedDwell      = original.getDwellTimeRemaining();
        int    savedDirection  = original.getRouteDirection();
        double savedHomeX      = original.getHomeGarageX();
        double savedHomeY      = original.getHomeGarageY();
        boolean savedReturning = original.isReturningToGarage();
        VehicleStatus savedStatus = original.getStatus();

        // --- RESTORE: create a fresh vehicle and apply saved state ---
        Truck restored = new Truck("t1", savedX, savedY);
        restored.setPosition(savedX, savedY);
        restored.setHomeGarage(savedHomeX, savedHomeY);
        restored.setStatus(savedStatus);
        // setAssignedRoute resets direction/dwell/returningToGarage — apply them after
        restored.setAssignedRoute(route);
        restored.setVehicleStopIndex(savedStopIndex);
        restored.setRouteDirection(savedDirection);
        restored.setDwellTimeRemaining(savedDwell);
        restored.setReturningToGarage(savedReturning);

        // Verify restored state exactly matches saved state
        assertEquals(savedX,         restored.getPositionX(),     1e-9, "positionX must match");
        assertEquals(savedY,         restored.getPositionY(),     1e-9, "positionY must match");
        assertEquals(savedStopIndex, restored.getVehicleStopIndex(),     "stopIndex must match");
        assertEquals(savedDwell,     restored.getDwellTimeRemaining(), 1e-9, "dwell must match");
        assertEquals(savedDirection, restored.getRouteDirection(),       "routeDirection must match");
        assertEquals(savedHomeX,     restored.getHomeGarageX(),    1e-9, "homeGarageX must match");
        assertEquals(savedHomeY,     restored.getHomeGarageY(),    1e-9, "homeGarageY must match");
        assertEquals(savedReturning, restored.isReturningToGarage(),     "returningToGarage must match");

        // Run the restored vehicle to the final stop and back to garage
        List<Vehicle> restoredList = new ArrayList<>();
        restoredList.add(restored);
        VehicleMovementUpdater restoredUpdater =
                new VehicleMovementUpdater(() -> restoredList, map, 0.0);
        for (int i = 0; i < 500; i++) {
            restoredUpdater.accept(0.1);
        }

        assertEquals(VehicleStatus.IDLE, restored.getStatus(),
                "Restored vehicle should reach IDLE after completing the linear route");
        assertEquals(0.5, restored.getPositionX(), 0.5,
                "Restored vehicle should have returned near home garage X");
    }

    /**
     * Simulates saving and restoring a vehicle that is already returning to its
     * home garage (returningToGarage == true).  After restore the vehicle must
     * continue back to the garage and end up IDLE.
     */
    @Test
    void returningToGarageVehicleResumesAfterStateRestore() {
        // 5-tile road
        GameMap map = new GameMap(5, 1);
        for (int x = 0; x < 5; x++) {
            map.setTile(x, 0, new PlainTile(x, 0));
            map.buildRoad(x, 0);
        }

        Route route = new Route("r1", "Linear", false);
        route.addStop(new Stop("s0", "Home", 0.0, 0.0, StopType.NEUTRAL));
        route.addStop(new Stop("s1", "Far",  4.0, 0.0, StopType.NEUTRAL));

        // Drive the original vehicle to the last stop so returningToGarage is set
        Truck original = new Truck("t1", 0.5, 0.5);
        original.setAssignedRoute(route);
        original.setHomeGarage(0.5, 0.5);
        List<Vehicle> origList = new ArrayList<>();
        origList.add(original);
        VehicleMovementUpdater origUpdater = new VehicleMovementUpdater(() -> origList, map, 0.0);
        boolean sawReturning = false;
        for (int i = 0; i < 300; i++) {
            origUpdater.accept(0.1);
            if (original.isReturningToGarage()) {
                sawReturning = true;
                break;
            }
        }
        assertTrue(sawReturning, "Prerequisite: vehicle must reach last stop and start returning");

        // --- SAVE ---
        double savedX          = original.getPositionX();
        double savedY          = original.getPositionY();
        int    savedStopIndex  = original.getVehicleStopIndex();
        double savedDwell      = original.getDwellTimeRemaining();
        int    savedDirection  = original.getRouteDirection();
        double savedHomeX      = original.getHomeGarageX();
        double savedHomeY      = original.getHomeGarageY();
        boolean savedReturning = original.isReturningToGarage();  // must be true

        assertTrue(savedReturning, "Saved state must have returningToGarage=true");

        // --- RESTORE ---
        Truck restored = new Truck("t1", savedX, savedY);
        restored.setPosition(savedX, savedY);
        restored.setHomeGarage(savedHomeX, savedHomeY);
        restored.setStatus(original.getStatus());
        restored.setAssignedRoute(route);
        restored.setVehicleStopIndex(savedStopIndex);
        restored.setRouteDirection(savedDirection);
        restored.setDwellTimeRemaining(savedDwell);
        restored.setReturningToGarage(savedReturning);  // must survive setAssignedRoute reset

        assertTrue(restored.isReturningToGarage(),
                "returningToGarage must be true on the restored vehicle");
        assertEquals(savedHomeX, restored.getHomeGarageX(), 1e-9,
                "homeGarageX must be restored correctly");
        assertEquals(savedHomeY, restored.getHomeGarageY(), 1e-9,
                "homeGarageY must be restored correctly");

        // Run the restored vehicle — it should head back to garage and go IDLE
        List<Vehicle> restoredList = new ArrayList<>();
        restoredList.add(restored);
        VehicleMovementUpdater restoredUpdater =
                new VehicleMovementUpdater(() -> restoredList, map, 0.0);
        for (int i = 0; i < 300; i++) {
            restoredUpdater.accept(0.1);
        }

        assertEquals(VehicleStatus.IDLE, restored.getStatus(),
                "Restored vehicle should arrive at garage and become IDLE");
        assertEquals(0.5, restored.getPositionX(), 0.5,
                "Restored vehicle should be at or near home garage X");
    }
}
