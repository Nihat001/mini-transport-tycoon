package com.transporttycoon.engine;

import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.tile.PlainTile;
import com.transporttycoon.model.vehicle.Bus;
import com.transporttycoon.model.vehicle.Truck;
import com.transporttycoon.service.DeliveryIncomeCalculator;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeliveryRewardConnectorTest {

    @Test
    void successfulPassengerDeliveryShouldTriggerReward() {
        Player player = new Player(1000.0);
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, calculator, null);

        Bus bus = new Bus("bus-1", 0, 0);
        bus.load(12);

        Stop demandStop = new Stop("d1", "City Demand", 5, 0, StopType.DEMAND);
        DeliveryIncomeCalculator.DeliveryOutcome outcome = connector.onStopArrival(bus, demandStop);

        assertTrue(outcome.successful());
        assertTrue(outcome.income() > 0.0);
        assertEquals(12, outcome.deliveredAmount());
    }

    @Test
    void successfulGoodsDeliveryShouldTriggerReward() {
        Player player = new Player(800.0);
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, calculator, null);

        Truck truck = new Truck("truck-1", 0, 0);
        truck.load(20);

        Stop demandStop = new Stop("d2", "Factory Demand", 4, 0, StopType.DEMAND);
        DeliveryIncomeCalculator.DeliveryOutcome outcome = connector.onStopArrival(truck, demandStop);

        assertTrue(outcome.successful());
        assertTrue(outcome.income() > 0.0);
        assertEquals(20, outcome.deliveredAmount());
    }

    @Test
    void invalidDeliveryShouldNotTriggerReward() {
        Player player = new Player(500.0);
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, new DeliveryIncomeCalculator(), null);

        Truck truck = new Truck("truck-2", 0, 0);
        truck.load(15);

        Stop invalidStop = new Stop("supply", "Supply", 1, 1, StopType.SUPPLY);
        DeliveryIncomeCalculator.DeliveryOutcome outcome = connector.onStopArrival(truck, invalidStop);

        assertFalse(outcome.successful());
        assertEquals(0.0, outcome.income(), 1e-9);
        assertEquals(500.0, player.getMoney(), 1e-9);
        assertEquals(15, truck.getCurrentLoad());
    }

    @Test
    void loadingCargoShouldNotGenerateIncome() {
        GameMap map = new GameMap(5, 5);
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                map.setTile(x, y, new PlainTile(x, y));
            }
        }
        IndustrialFacility farm = new IndustrialFacility(0, 0, 2, 2, "Farm",
                Set.of(GoodsType.FOOD), Set.of());
        farm.setStoredAmount(GoodsType.FOOD, 50);
        map.addFacility(farm);

        Player player = new Player(500.0);
        DeliveryRewardConnector connector = new DeliveryRewardConnector(
                player, new DeliveryIncomeCalculator(), null, map);
        Truck truck = new Truck("truck-loading", 0, 0);
        Stop farmStop = new Stop("farm", "Farm Stop", 1, 0, StopType.SUPPLY);

        DeliveryIncomeCalculator.DeliveryOutcome outcome = connector.onStopArrival(truck, farmStop);

        assertFalse(outcome.successful());
        assertEquals(0.0, outcome.income(), 1e-9);
        assertEquals(500.0, player.getMoney(), 1e-9);
        assertEquals(GoodsType.FOOD, truck.getCargoType());
        assertEquals(50, truck.getCurrentLoad());
    }

    @Test
    void vehicleShouldPayMaintenanceOnceWhenArrivingAtStop() {
        Player player = new Player(1000.0);
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, new DeliveryIncomeCalculator(), null);
        Truck truck = new Truck("truck-maint-arrival", 0, 0);

        Stop origin = new Stop("origin", "Origin", 0, 0, StopType.NEUTRAL);
        Stop destination = new Stop("destination", "Destination", 4, 0, StopType.NEUTRAL);

        connector.onStopArrival(truck, origin, 0.0);
        connector.onStopArrival(truck, destination, 4.0);

        assertEquals(996.0, player.getMoney(), 1e-9);
    }

    @Test
    void maintenanceShouldBeBasedOnTravelledDistance() {
        Player player = new Player(1000.0);
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, new DeliveryIncomeCalculator(), null);
        Truck shortTruck = new Truck("truck-short", 0, 0);
        Truck longTruck = new Truck("truck-long", 0, 0);
        Stop origin = new Stop("origin", "Origin", 0, 0, StopType.NEUTRAL);
        Stop destination = new Stop("destination", "Destination", 6, 0, StopType.NEUTRAL);

        connector.onStopArrival(shortTruck, origin, 0.0);
        connector.onStopArrival(shortTruck, destination, 2.0);
        double afterShortLeg = player.getMoney();

        connector.onStopArrival(longTruck, origin, 0.0);
        connector.onStopArrival(longTruck, destination, 5.0);

        assertEquals(998.0, afterShortLeg, 1e-9);
        assertEquals(993.0, player.getMoney(), 1e-9);
    }

    @Test
    void emptyArrivalShouldStillDeductMaintenance() {
        Player player = new Player(1000.0);
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, new DeliveryIncomeCalculator(), null);
        Truck truck = new Truck("truck-empty", 0, 0);
        Stop origin = new Stop("origin", "Origin", 0, 0, StopType.NEUTRAL);
        Stop destination = new Stop("destination", "Destination", 3, 0, StopType.DEMAND);

        connector.onStopArrival(truck, origin, 0.0);
        DeliveryIncomeCalculator.DeliveryOutcome outcome = connector.onStopArrival(truck, destination, 3.0);

        assertFalse(outcome.successful());
        assertEquals(997.0, player.getMoney(), 1e-9);
    }

    @Test
    void invalidDeliveryArrivalShouldStillDeductMaintenance() {
        Player player = new Player(1000.0);
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, new DeliveryIncomeCalculator(), null);
        Truck truck = new Truck("truck-invalid", 0, 0);
        truck.load(10);
        Stop origin = new Stop("origin", "Origin", 0, 0, StopType.SUPPLY);
        Stop invalidStop = new Stop("invalid", "Invalid", 4, 0, StopType.SUPPLY);

        connector.onStopArrival(truck, origin, 0.0);
        DeliveryIncomeCalculator.DeliveryOutcome outcome = connector.onStopArrival(truck, invalidStop, 4.0);

        assertFalse(outcome.successful());
        assertEquals(996.0, player.getMoney(), 1e-9);
        assertEquals(10, truck.getCurrentLoad());
    }

    @Test
    void successfulDeliveryShouldPayIncomeAndDeductArrivalMaintenance() {
        Player player = new Player(1000.0);
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, calculator, null);
        Truck truck = new Truck("truck-net-delivery", 0, 0);
        truck.load(10);
        Stop origin = new Stop("origin", "Origin", 0, 0, StopType.SUPPLY);
        Stop destination = new Stop("destination", "Destination", 5, 0, StopType.DEMAND);

        connector.onStopArrival(truck, origin, 0.0);
        DeliveryIncomeCalculator.DeliveryOutcome outcome = connector.onStopArrival(truck, destination, 5.0);

        double expectedIncome = calculator.calculateCityDeliveryIncome(GoodsType.FOOD, 10, 5.0);
        double expectedMaintenance = Math.ceil(truck.getType().getRunningCostPerTile() * 5.0);
        assertEquals(expectedIncome, outcome.income(), 1e-9);
        assertEquals(1000.0 + expectedIncome - expectedMaintenance, player.getMoney(), 1e-9);
    }

    @Test
    void emptyArrivalShouldRecordCostWithoutDelivery() {
        Player player = new Player(1000.0);
        RouteEconomyTracker tracker = new RouteEconomyTracker();
        DeliveryRewardConnector connector = new DeliveryRewardConnector(
                player, new DeliveryIncomeCalculator(), null, null, tracker);
        Truck truck = new Truck("truck-route-empty", 0, 0);
        Stop origin = new Stop("origin", "Origin", 0, 0, StopType.NEUTRAL);
        Stop destination = new Stop("destination", "Destination", 4, 0, StopType.NEUTRAL);
        com.transporttycoon.model.route.Route route = new com.transporttycoon.model.route.Route("route-empty", "Empty Run");
        route.addStop(origin);
        route.addStop(destination);
        truck.setAssignedRoute(route);

        connector.onStopArrival(truck, origin, 0.0);
        connector.onStopArrival(truck, destination, 4.0);

        RouteEconomyTracker.RouteEconomySnapshot snapshot = tracker.getSnapshots().get(0);
        assertEquals(0, snapshot.deliveries());
        assertEquals(0.0, snapshot.revenue(), 1e-9);
        assertEquals(4.0, snapshot.runningCost(), 1e-9);
    }

    @Test
    void successfulDeliveryShouldRecordRevenueAndCostOnce() {
        Player player = new Player(1000.0);
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        RouteEconomyTracker tracker = new RouteEconomyTracker();
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, calculator, null, null, tracker);
        Truck truck = new Truck("truck-route-profit", 0, 0);
        truck.load(10);
        Stop origin = new Stop("origin", "Origin", 0, 0, StopType.SUPPLY);
        Stop destination = new Stop("destination", "Destination", 5, 0, StopType.DEMAND);
        com.transporttycoon.model.route.Route route = new com.transporttycoon.model.route.Route("route-profit", "Profit Run");
        route.addStop(origin);
        route.addStop(destination);
        truck.setAssignedRoute(route);

        connector.onStopArrival(truck, origin, 0.0);
        connector.onStopArrival(truck, destination, 5.0);

        double expectedIncome = calculator.calculateCityDeliveryIncome(GoodsType.FOOD, 10, 5.0);
        RouteEconomyTracker.RouteEconomySnapshot snapshot = tracker.getSnapshots().get(0);
        assertEquals(1, snapshot.deliveries());
        assertEquals(expectedIncome, snapshot.revenue(), 1e-9);
        assertEquals(5.0, snapshot.runningCost(), 1e-9);
        assertEquals(expectedIncome - 5.0, snapshot.netProfit(), 1e-9);
    }

    @Test
    void sameStopShouldNotChargeMaintenanceRepeatedlyWithoutMovement() {
        Player player = new Player(1000.0);
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, new DeliveryIncomeCalculator(), null);
        Truck truck = new Truck("truck-same-stop", 0, 0);
        Stop origin = new Stop("origin", "Origin", 0, 0, StopType.NEUTRAL);
        Stop destination = new Stop("destination", "Destination", 5, 0, StopType.NEUTRAL);

        connector.onStopArrival(truck, origin, 0.0);
        connector.onStopArrival(truck, destination, 5.0);
        double afterArrival = player.getMoney();
        connector.onStopArrival(truck, destination, 0.0);

        assertEquals(995.0, afterArrival, 1e-9);
        assertEquals(afterArrival, player.getMoney(), 1e-9);
    }

    @Test
    void zeroDeliveredAmountShouldNotTriggerReward() {
        Player player = new Player(500.0);
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, new DeliveryIncomeCalculator(), null);

        Bus bus = new Bus("bus-2", 0, 0);
        Stop demandStop = new Stop("d3", "Demand", 3, 3, StopType.DEMAND);

        DeliveryIncomeCalculator.DeliveryOutcome outcome = connector.onStopArrival(bus, demandStop);

        assertFalse(outcome.successful());
        assertEquals(0.0, outcome.income(), 1e-9);
        assertEquals(500.0, player.getMoney(), 1e-9);
    }

    @Test
    void sameDeliveryShouldNotBeRewardedTwice() {
        Player player = new Player(600.0);
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, new DeliveryIncomeCalculator(), null);

        Bus bus = new Bus("bus-3", 0, 0);
        bus.load(8);
        Stop demandStop = new Stop("d4", "Demand", 2, 2, StopType.DEMAND);

        DeliveryIncomeCalculator.DeliveryOutcome first = connector.onStopArrival(bus, demandStop);
        DeliveryIncomeCalculator.DeliveryOutcome second = connector.onStopArrival(bus, demandStop);

        assertTrue(first.successful());
        assertFalse(second.successful());
        assertEquals(0.0, second.income(), 1e-9);
    }

    @Test
    void moneyShouldIncreaseExactlyByExpectedRewardForSuccessfulDelivery() {
        Player player = new Player(750.0);
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, calculator, null);

        Bus bus = new Bus("bus-4", 0, 0);

        Stop supplyStop = new Stop("supply", "Supply", 0, 0, StopType.SUPPLY);
        connector.onStopArrival(bus, supplyStop);

        bus.load(10);
        Stop demandStop = new Stop("d5", "Demand", 10, 0, StopType.DEMAND);

        DeliveryIncomeCalculator.DeliveryOutcome outcome = connector.onStopArrival(bus, demandStop);
        double expectedIncome = calculator.calculateCityDeliveryIncome(
                com.transporttycoon.model.goods.GoodsType.PASSENGERS,
                10,
                supplyStop.distanceTo(demandStop));

        double expectedMaintenance = Math.ceil(bus.getType().getRunningCostPerTile() * supplyStop.distanceTo(demandStop));

        assertEquals(expectedIncome, outcome.income(), 1e-9);
        assertEquals(750.0 + expectedIncome - expectedMaintenance, player.getMoney(), 1e-9);
    }

    @Test
    void coalToFactoryThenConsumerGoodsToCityShouldGenerateIncome() {
        GameMap map = new GameMap(12, 4);
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                map.setTile(x, y, new PlainTile(x, y));
            }
        }

        IndustrialFacility mine = new IndustrialFacility(0, 0, 2, 2, "Mine",
                Set.of(GoodsType.COAL), Set.of());
        mine.setStoredAmount(GoodsType.COAL, 50);
        IndustrialFacility factory = new IndustrialFacility(4, 0, 2, 2, "Factory",
                Set.of(GoodsType.CONSUMER_GOODS), Set.of(GoodsType.COAL));
        City city = new City(8, 0, 3, 3, "City");
        city.setDemandFor(GoodsType.CONSUMER_GOODS, 50);

        map.addFacility(mine);
        map.addFacility(factory);
        map.addCity(city);

        Player player = new Player(1000.0);
        DeliveryRewardConnector connector = new DeliveryRewardConnector(
                player, new DeliveryIncomeCalculator(), null, map);
        Truck truck = new Truck("truck-flow", 0, 0);

        Stop mineStop = new Stop("mine", "Mine Stop", 1, 0, StopType.SUPPLY);
        Stop factoryStop = new Stop("factory", "Factory Stop", 3, 0, StopType.SUPPLY);
        Stop cityStop = new Stop("city", "City Stop", 7, 0, StopType.DEMAND);

        connector.onStopArrival(truck, mineStop);
        assertEquals(GoodsType.COAL, truck.getCargoType());

        DeliveryIncomeCalculator.DeliveryOutcome factoryDelivery = connector.onStopArrival(truck, factoryStop);
        assertTrue(factoryDelivery.successful());
        assertEquals(GoodsType.CONSUMER_GOODS, truck.getCargoType());

        double moneyAfterFactory = player.getMoney();
        DeliveryIncomeCalculator.DeliveryOutcome cityDelivery = connector.onStopArrival(truck, cityStop);

        assertTrue(cityDelivery.successful());
        assertTrue(player.getMoney() > moneyAfterFactory);
        assertTrue(city.getDemandFor(GoodsType.CONSUMER_GOODS) < 50);
        assertEquals(0, truck.getCurrentLoad());
    }
}
