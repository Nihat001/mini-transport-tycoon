package com.transporttycoon.service;

import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.vehicle.Bus;
import com.transporttycoon.model.vehicle.Truck;
import com.transporttycoon.model.vehicle.Vehicle;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeliveryIncomeCalculatorTest {

    @Test
    void validPassengerDeliveryToCityShouldGivePositiveIncome() {
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        Player player = new Player(1000.0);
        Vehicle bus = new Bus("bus-1", 0, 0);
        bus.load(20);
        City city = new City(0, 0, 4, 4, "Northport");
        city.setDemandFor(GoodsType.PASSENGERS, 50);

        DeliveryIncomeCalculator.DeliveryOutcome outcome = calculator.processCityDelivery(
                player, bus, city, GoodsType.PASSENGERS, 10, 5.0);

        assertTrue(outcome.successful());
        assertTrue(outcome.income() > 0.0);
        assertEquals(10, outcome.deliveredAmount());
        assertEquals(10, bus.getCurrentLoad());
        assertEquals(40, city.getDemandFor(GoodsType.PASSENGERS));
    }

    @Test
    void validGoodsDeliveryShouldGivePositiveIncome() {
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        Player player = new Player(500.0);
        Vehicle truck = new Truck("truck-1", 0, 0);
        truck.load(15);
        City city = new City(1, 1, 4, 4, "Delta");
        city.setDemandFor(GoodsType.FOOD, 30);

        DeliveryIncomeCalculator.DeliveryOutcome outcome = calculator.processCityDelivery(
                player, truck, city, GoodsType.FOOD, 12, 3.0);

        assertTrue(outcome.successful());
        assertTrue(outcome.income() > 0.0);
        assertEquals(12, outcome.deliveredAmount());
        assertEquals(3, truck.getCurrentLoad());
        assertEquals(18, city.getDemandFor(GoodsType.FOOD));
    }

    @Test
    void invalidDeliveryShouldGiveZeroIncome() {
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        Player player = new Player(400.0);
        Vehicle truck = new Truck("truck-2", 0, 0);
        truck.load(10);
        City city = new City(2, 2, 3, 3, "Westfield");

        DeliveryIncomeCalculator.DeliveryOutcome outcome = calculator.processCityDelivery(
                player, truck, city, GoodsType.COAL, 10, 4.0);

        assertFalse(outcome.successful());
        assertEquals(0, outcome.deliveredAmount());
        assertEquals(0.0, outcome.income(), 1e-9);
        assertEquals(10, truck.getCurrentLoad());
        assertEquals(400.0, player.getMoney(), 1e-9);
    }

    @Test
    void zeroDeliveredAmountShouldGiveZeroIncome() {
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        Player player = new Player(200.0);
        Vehicle bus = new Bus("bus-2", 0, 0);
        bus.load(8);
        City city = new City(0, 0, 3, 3, "Harbor");

        DeliveryIncomeCalculator.DeliveryOutcome outcome = calculator.processCityDelivery(
                player, bus, city, GoodsType.PASSENGERS, 0, 2.0);

        assertFalse(outcome.successful());
        assertEquals(0, outcome.deliveredAmount());
        assertEquals(0.0, outcome.income(), 1e-9);
        assertEquals(8, bus.getCurrentLoad());
        assertEquals(200.0, player.getMoney(), 1e-9);
    }

    @Test
    void playerMoneyShouldIncreaseExactlyByCalculatedIncomeAfterSuccessfulDelivery() {
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        Player player = new Player(750.0);
        Vehicle bus = new Bus("bus-3", 0, 0);
        bus.load(10);
        City city = new City(0, 0, 4, 4, "Central");
        city.setDemandFor(GoodsType.PASSENGERS, 20);

        DeliveryIncomeCalculator.DeliveryOutcome outcome = calculator.processCityDelivery(
                player, bus, city, GoodsType.PASSENGERS, 5, 8.0);

        double expectedIncome = calculator.calculateCityDeliveryIncome(
                GoodsType.PASSENGERS, outcome.deliveredAmount(), 8.0);

        assertEquals(expectedIncome, outcome.income(), 1e-9);
        assertEquals(750.0 + expectedIncome, player.getMoney(), 1e-9);
    }

    @Test
    void repeatedProcessingShouldNotDoubleAwardSameCargoUnits() {
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        Player player = new Player(300.0);
        Vehicle bus = new Bus("bus-4", 0, 0);
        bus.load(6);
        City city = new City(0, 0, 4, 4, "Northport");
        city.setDemandFor(GoodsType.PASSENGERS, 6);

        DeliveryIncomeCalculator.DeliveryOutcome first = calculator.processCityDelivery(
                player, bus, city, GoodsType.PASSENGERS, 6, 1.0);
        DeliveryIncomeCalculator.DeliveryOutcome second = calculator.processCityDelivery(
                player, bus, city, GoodsType.PASSENGERS, 6, 1.0);

        assertTrue(first.successful());
        assertFalse(second.successful());
        assertEquals(0.0, second.income(), 1e-9);
    }

    // --- Regression: rejected cargo must keep its original type ---

    @Test
    void rejectedCargoCityDelivery_shouldPreserveOriginalCargoType() {
        // Truck carries 10 STEEL; city only demands 5 → 5 are rejected and reloaded.
        // Before fix: vehicle.load(rejected) uses defaultCargoType() = FOOD for trucks.
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        Player player = new Player(1000.0);
        Vehicle truck = new Truck("truck-steel", 0, 0);
        truck.loadCargo(GoodsType.STEEL, 10);
        City city = new City(0, 0, 4, 4, "Steel City");
        city.setDemandFor(GoodsType.STEEL, 5);

        DeliveryIncomeCalculator.DeliveryOutcome outcome = calculator.processCityDelivery(
                player, truck, city, GoodsType.STEEL, 10, 5.0);

        assertEquals(5, outcome.deliveredAmount());
        assertEquals(5, truck.getCurrentLoad());
        assertEquals(GoodsType.STEEL, truck.getCargoType(),
                "Rejected STEEL cargo must stay STEEL after partial city delivery");
    }

    @Test
    void rejectedCargoFacilityDelivery_shouldPreserveOriginalCargoType() {
        // Truck carries 10 COAL; facility inventory is nearly full (only 5 slots remain).
        // 5 are accepted, 5 rejected and reloaded.
        // Before fix: vehicle.load(rejected) defaults to FOOD for trucks.
        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        Player player = new Player(1000.0);
        Vehicle truck = new Truck("truck-coal", 0, 0);
        truck.loadCargo(GoodsType.COAL, 10);
        IndustrialFacility factory = new IndustrialFacility(
                0, 0, 3, 3, "Coal Factory",
                Set.of(),
                Set.of(GoodsType.COAL));
        factory.setConsumedInventoryAmount(GoodsType.COAL, 495); // 500 max − 495 = 5 free slots

        DeliveryIncomeCalculator.DeliveryOutcome outcome = calculator.processFacilityDelivery(
                player, truck, factory, GoodsType.COAL, 10, 5.0);

        assertEquals(5, outcome.deliveredAmount());
        assertEquals(5, truck.getCurrentLoad());
        assertEquals(GoodsType.COAL, truck.getCargoType(),
                "Rejected COAL cargo must stay COAL after partial facility delivery");
    }
}
