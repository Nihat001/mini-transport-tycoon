package com.transporttycoon.engine;

import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.vehicle.Bus;
import com.transporttycoon.model.vehicle.Truck;
import com.transporttycoon.service.DeliveryIncomeCalculator;
import org.junit.jupiter.api.Test;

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

        assertEquals(expectedIncome, outcome.income(), 1e-9);
        assertEquals(750.0 + expectedIncome, player.getMoney(), 1e-9);
    }
}
