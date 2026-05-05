package com.transporttycoon.engine;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.vehicle.Truck;
import com.transporttycoon.model.vehicle.VehicleStatus;
import com.transporttycoon.service.DeliveryIncomeCalculator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EconomyUpdaterTest {

    private static Route createActiveRoute() {
        Route route = new Route("route-maint", "Maintenance route");
        route.addStop(new Stop("s1", "Origin", 0, 0, StopType.SUPPLY));
        route.addStop(new Stop("s2", "Dest", 1, 0, StopType.DEMAND));
        return route;
    }

    private static Truck createMaintenanceActiveTruck(String id) {
        Truck truck = new Truck(id, 0, 0);
        truck.setAssignedRoute(createActiveRoute());
        truck.setStatus(VehicleStatus.MOVING);
        return truck;
    }

    @Test
    void carryingCargoShouldNotGenerateTickIncome() {
        Player player = new Player(1000);
        Garage garage = new Garage("Central", 0, 0, 2);
        Truck truck = new Truck("truck-1", 0, 0);
        truck.load(30);
        truck.setStatus(VehicleStatus.MOVING);

        Route route = new Route("route-1", "Main route");
        route.addStop(new Stop("s1", "Origin", 0, 0, StopType.SUPPLY));
        route.addStop(new Stop("s2", "Dest", 1, 0, StopType.DEMAND));
        truck.setAssignedRoute(route);

        garage.addVehicle(truck);

        EconomyUpdater updater = new EconomyUpdater(() -> List.of(garage), player, null, 60.0);
        updater.accept(1.0);

        assertEquals(1000.0, player.getMoney(), 1e-9);
        assertEquals(0.0, updater.getLastTickIncome(), 1e-9);
        assertEquals(0.0, updater.getLastTickCosts(), 1e-9);
        assertEquals(0.0, updater.getLastTickNetChange(), 1e-9);
    }

    @Test
    void acceptShouldIgnoreNonPositiveDelta() {
        Player player = new Player(500);
        Garage garage = new Garage("Empty", 0, 0, 1);
        garage.addVehicle(new Truck("truck-2", 0, 0));

        EconomyUpdater updater = new EconomyUpdater(() -> List.of(garage), player, null);
        updater.accept(0.0);

        assertEquals(500.0, player.getMoney(), 1e-9);
        assertEquals(0.0, updater.getLastTickIncome(), 1e-9);
        assertEquals(0.0, updater.getLastTickCosts(), 1e-9);
        assertEquals(0.0, updater.getLastTickNetChange(), 1e-9);
    }

    @Test
    void acceptShouldNotChargeIdleParkedVehicles() {
        Player player = new Player(750);
        Garage garage = new Garage("Depot", 0, 0, 1);
        Truck truck = new Truck("truck-3", 0, 0);
        truck.load(20);
        truck.setAssignedRoute(new Route("route-2", "Idle route"));
        garage.addVehicle(truck);

        EconomyUpdater updater = new EconomyUpdater(() -> List.of(garage), player, null);
        updater.accept(1.0);

        assertEquals(750.0, player.getMoney(), 1e-9);
    }

    @Test
    void acceptShouldNotChargeMovingVehiclesWithoutRouteOrLoad() {
        Player player = new Player(800);
        Garage garage = new Garage("Depot", 0, 0, 1);
        Truck truck = new Truck("truck-4", 0, 0);
        truck.setStatus(VehicleStatus.MOVING);
        garage.addVehicle(truck);

        EconomyUpdater updater = new EconomyUpdater(() -> List.of(garage), player, null);
        updater.accept(1.0);

        assertEquals(800.0, player.getMoney(), 1e-9);
    }

    @Test
    void constructorShouldRejectNullDependencies() {
        Player player = new Player(100);

        assertThrows(IllegalArgumentException.class,
                () -> new EconomyUpdater(null, player, null));
        assertThrows(IllegalArgumentException.class,
                () -> new EconomyUpdater(() -> List.of(), null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new EconomyUpdater(() -> List.of(), player, null, 0.0));
    }

    @Test
    void movingVehicleShouldNotPayMaintenanceBeforeArrival() {
        Player player = new Player(1000);
        Garage garage = new Garage("Central", 0, 0, 1);
        Truck truck = createMaintenanceActiveTruck("truck-maint-1");
        garage.addVehicle(truck);

        EconomyUpdater updater = new EconomyUpdater(() -> List.of(garage), player, null, 2.0);
        updater.accept(2.0);

        assertEquals(1000.0, player.getMoney(), 1e-9);
        assertEquals(0.0, updater.getLastTickCosts(), 1e-9);
    }

    @Test
    void deliveryAndEconomyUpdaterShouldNotDoublePay() {
        Player player = new Player(1000.0);
        Garage garage = new Garage("Central", 0, 0, 1);
        Truck truck = new Truck("truck-delivery", 0, 0);
        truck.load(10);
        truck.setAssignedRoute(createActiveRoute());
        truck.setStatus(VehicleStatus.MOVING);
        garage.addVehicle(truck);

        DeliveryIncomeCalculator calculator = new DeliveryIncomeCalculator();
        DeliveryRewardConnector connector = new DeliveryRewardConnector(player, calculator, null);
        Stop demandStop = new Stop("demand", "Demand", 5, 0, StopType.DEMAND);

        DeliveryIncomeCalculator.DeliveryOutcome outcome = connector.onStopArrival(truck, demandStop);
        double expectedIncome = calculator.calculateCityDeliveryIncome(GoodsType.FOOD, 10, 0.0);
        assertEquals(expectedIncome, outcome.income(), 1e-9);
        assertEquals(1000.0 + expectedIncome, player.getMoney(), 1e-9);

        EconomyUpdater updater = new EconomyUpdater(() -> List.of(garage), player, null, 60.0);
        updater.accept(1.0);

        assertEquals(1000.0 + expectedIncome, player.getMoney(), 1e-9);
        assertEquals(0.0, updater.getLastTickIncome(), 1e-9);
    }

    @Test
    void activeVehicleShouldNotPayMaintenanceOnPartialTick() {
        Player player = new Player(1000);
        Garage garage = new Garage("Central", 0, 0, 1);
        Truck truck = createMaintenanceActiveTruck("truck-maint-2");
        garage.addVehicle(truck);

        EconomyUpdater updater = new EconomyUpdater(() -> List.of(garage), player, null, 2.0);
        updater.accept(1.99);

        assertEquals(1000.0, player.getMoney(), 1e-9);
    }

    @Test
    void multipleMovingVehiclesShouldNotPayTickMaintenance() {
        Player player = new Player(1000);
        Garage garage = new Garage("Central", 0, 0, 2);
        garage.addVehicle(createMaintenanceActiveTruck("truck-maint-a"));
        garage.addVehicle(createMaintenanceActiveTruck("truck-maint-b"));

        EconomyUpdater updater = new EconomyUpdater(() -> List.of(garage), player, null, 1.0);
        updater.accept(1.0);

        assertEquals(1000.0, player.getMoney(), 1e-9);
    }

    @Test
    void pausedSimulationShouldNotChargeMaintenanceWhenNoTimeElapses() {
        Player player = new Player(1000);
        Garage garage = new Garage("Central", 0, 0, 1);
        garage.addVehicle(createMaintenanceActiveTruck("truck-maint-3"));

        EconomyUpdater updater = new EconomyUpdater(() -> List.of(garage), player, null, 1.0);
        updater.accept(0.0);

        assertEquals(1000.0, player.getMoney(), 1e-9);
    }

    @Test
    void longEconomyTickShouldNotDeductArrivalMaintenance() {
        Player player = new Player(1000);
        Garage garage = new Garage("Central", 0, 0, 1);
        garage.addVehicle(createMaintenanceActiveTruck("truck-maint-4"));

        EconomyUpdater updater = new EconomyUpdater(() -> List.of(garage), player, null, 3.0);
        updater.accept(7.0);

        assertEquals(1000.0, player.getMoney(), 1e-9);
    }

    @Test
    void repeatedEconomyTicksShouldNotDeductMaintenance() {
        Player player = new Player(1000);
        Garage garage = new Garage("Central", 0, 0, 1);
        garage.addVehicle(createMaintenanceActiveTruck("truck-maint-5"));

        EconomyUpdater updater = new EconomyUpdater(() -> List.of(garage), player, null, 2.0);
        updater.accept(2.0);
        updater.accept(0.5);

        assertEquals(1000.0, player.getMoney(), 1e-9);
    }
}
