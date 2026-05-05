package com.transporttycoon.engine;

import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.vehicle.Truck;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RouteEconomyTrackerTest {

    @Test
    void recordDeliveryShouldIncreaseRevenueAndDeliveryCount() {
        RouteEconomyTracker tracker = new RouteEconomyTracker();
        Route route = route();
        Truck truck = assignedTruck(route);

        tracker.recordDelivery(route, truck, 125.0);

        RouteEconomyTracker.RouteEconomySnapshot snapshot = onlySnapshot(tracker);
        assertEquals(1, snapshot.deliveries());
        assertEquals(125.0, snapshot.revenue(), 1e-9);
        assertEquals(125.0, snapshot.lastDeliveryIncome(), 1e-9);
    }

    @Test
    void recordRunningCostShouldIncreaseCostOnly() {
        RouteEconomyTracker tracker = new RouteEconomyTracker();
        Route route = route();
        Truck truck = assignedTruck(route);

        tracker.recordRunningCost(route, truck, 9.0);

        RouteEconomyTracker.RouteEconomySnapshot snapshot = onlySnapshot(tracker);
        assertEquals(0, snapshot.deliveries());
        assertEquals(0.0, snapshot.revenue(), 1e-9);
        assertEquals(9.0, snapshot.runningCost(), 1e-9);
        assertEquals(9.0, snapshot.lastRunningCost(), 1e-9);
    }

    @Test
    void netProfitShouldBeRevenueMinusRunningCost() {
        RouteEconomyTracker tracker = new RouteEconomyTracker();
        Route route = route();
        Truck truck = assignedTruck(route);

        tracker.recordDelivery(route, truck, 80.0);
        tracker.recordRunningCost(route, truck, 25.0);

        assertEquals(55.0, onlySnapshot(tracker).netProfit(), 1e-9);
    }

    @Test
    void snapshotsShouldBeSafeWhenNoRoutesExist() {
        RouteEconomyTracker tracker = new RouteEconomyTracker();

        assertTrue(tracker.getSnapshots().isEmpty());
    }

    @Test
    void trackerShouldNotDoubleCountSameArrivalIfExistingFlowAlreadyPreventsIt() {
        RouteEconomyTracker tracker = new RouteEconomyTracker();
        Route route = route();
        Truck truck = assignedTruck(route);

        tracker.recordDelivery(route, truck, 50.0);
        tracker.recordRunningCost(route, truck, 5.0);

        RouteEconomyTracker.RouteEconomySnapshot snapshot = onlySnapshot(tracker);
        assertEquals(1, snapshot.deliveries());
        assertEquals(50.0, snapshot.revenue(), 1e-9);
        assertEquals(5.0, snapshot.runningCost(), 1e-9);
    }

    @Test
    void clearShouldRemoveSnapshots() {
        RouteEconomyTracker tracker = new RouteEconomyTracker();
        Route route = route();
        Truck truck = assignedTruck(route);
        tracker.recordDelivery(route, truck, 30.0);

        tracker.clear();

        assertTrue(tracker.getSnapshots().isEmpty());
    }

    private RouteEconomyTracker.RouteEconomySnapshot onlySnapshot(RouteEconomyTracker tracker) {
        List<RouteEconomyTracker.RouteEconomySnapshot> snapshots = tracker.getSnapshots();
        assertEquals(1, snapshots.size());
        return snapshots.get(0);
    }

    private Route route() {
        Route route = new Route("route-1", "Food Shuttle");
        route.addStop(new Stop("s1", "Farm", 0, 0, StopType.SUPPLY));
        route.addStop(new Stop("s2", "Town", 5, 0, StopType.DEMAND));
        return route;
    }

    private Truck assignedTruck(Route route) {
        Truck truck = new Truck("truck-1", 0, 0);
        truck.setAssignedRoute(route);
        return truck;
    }
}
