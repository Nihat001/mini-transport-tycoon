package com.transporttycoon.model.vehicle;

import com.transporttycoon.model.goods.GoodsType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Focused edge-case tests for Vehicle cargo loading and unloading.
 *
 * <p>Covers: negative unload, empty unload, full-capacity rejection,
 * wrong-cargo-type rejection, and rejected-cargo-type preservation.</p>
 */
class VehicleCargoEdgeCaseTest {

    private Truck truck;  // capacity 50, default cargo FOOD
    private Bus bus;      // capacity 40, default cargo PASSENGERS

    @BeforeEach
    void setUp() {
        truck = new Truck("truck-edge", 0.0, 0.0);
        bus = new Bus("bus-edge", 0.0, 0.0);
    }

    // =========================================================================
    // Negative unload
    // =========================================================================

    @Test
    void negativeUnloadOnLoadedVehicleReturnsZeroAndPreservesLoad() {
        truck.loadCargo(GoodsType.FOOD, 30);
        assertEquals(30, truck.getCurrentLoad());

        int result = truck.unload(-1);

        assertEquals(0, result);
        assertEquals(30, truck.getCurrentLoad());
    }

    @Test
    void negativeUnloadPreservesCargoType() {
        truck.loadCargo(GoodsType.STEEL, 20);
        truck.unload(-10);

        assertEquals(GoodsType.STEEL, truck.getCargoType());
        assertEquals(20, truck.getCurrentLoad());
    }

    @Test
    void largeNegativeUnloadIsStillANoOp() {
        truck.loadCargo(GoodsType.COAL, 15);

        int result = truck.unload(Integer.MIN_VALUE);

        assertEquals(0, result);
        assertEquals(15, truck.getCurrentLoad());
        assertEquals(GoodsType.COAL, truck.getCargoType());
    }

    @Test
    void negativeUnloadOnEmptyVehicleReturnsZeroAndCargoTypeRemainsNull() {
        assertTrue(truck.isEmpty());

        int result = truck.unload(-5);

        assertEquals(0, result);
        assertTrue(truck.isEmpty());
        assertNull(truck.getCargoType());
    }

    // =========================================================================
    // Empty unload
    // =========================================================================

    @Test
    void positiveUnloadOnEmptyVehicleReturnsZero() {
        assertTrue(truck.isEmpty());

        int result = truck.unload(10);

        assertEquals(0, result);
        assertEquals(0, truck.getCurrentLoad());
    }

    @Test
    void unloadOnEmptyVehicleDoesNotSetCargoType() {
        assertNull(truck.getCargoType());

        truck.unload(5);

        assertNull(truck.getCargoType());
        assertTrue(truck.isEmpty());
    }

    @Test
    void busEmptyUnloadReturnsZeroWithNullCargoType() {
        assertTrue(bus.isEmpty());
        assertNull(bus.getCargoType());

        int result = bus.unload(20);

        assertEquals(0, result);
        assertNull(bus.getCargoType());
    }

    @Test
    void unloadExactCapacityOnEmptyVehicleReturnsZero() {
        int result = truck.unload(truck.getCapacity());

        assertEquals(0, result);
        assertTrue(truck.isEmpty());
    }

    // =========================================================================
    // Full capacity rejection
    // =========================================================================

    @Test
    void loadCargoWhenFullReturnsZero() {
        int capacity = truck.getCapacity();
        truck.loadCargo(GoodsType.FOOD, capacity);
        assertTrue(truck.isFull());

        int loaded = truck.loadCargo(GoodsType.FOOD, 1);

        assertEquals(0, loaded);
        assertEquals(capacity, truck.getCurrentLoad());
    }

    @Test
    void loadCargoWhenFullDoesNotChangeCargoType() {
        truck.loadCargo(GoodsType.FOOD, truck.getCapacity());

        GoodsType typeBefore = truck.getCargoType();
        truck.loadCargo(GoodsType.FOOD, 10);

        assertEquals(typeBefore, truck.getCargoType());
    }

    @Test
    void loadCargoWhenFullWithLargeAmountStillReturnsZero() {
        truck.loadCargo(GoodsType.COAL, truck.getCapacity());

        int loaded = truck.loadCargo(GoodsType.COAL, 9999);

        assertEquals(0, loaded);
        assertEquals(truck.getCapacity(), truck.getCurrentLoad());
    }

    @Test
    void busAtFullCapacityRejectsAdditionalPassengers() {
        int capacity = bus.getCapacity();
        bus.loadCargo(GoodsType.PASSENGERS, capacity);
        assertTrue(bus.isFull());

        int loaded = bus.loadCargo(GoodsType.PASSENGERS, 5);

        assertEquals(0, loaded);
        assertEquals(capacity, bus.getCurrentLoad());
    }

    // =========================================================================
    // Wrong cargo type rejection
    // =========================================================================

    @Test
    void loadCargoWithDifferentTypeReturnsZeroWhenLoaded() {
        truck.loadCargo(GoodsType.COAL, 10);

        int loaded = truck.loadCargo(GoodsType.FOOD, 5);

        assertEquals(0, loaded);
    }

    @Test
    void loadCargoWithDifferentTypeDoesNotChangeCurrentLoad() {
        truck.loadCargo(GoodsType.STEEL, 20);
        int loadBefore = truck.getCurrentLoad();

        truck.loadCargo(GoodsType.COAL, 10);

        assertEquals(loadBefore, truck.getCurrentLoad());
    }

    @Test
    void busRejectsNonPassengerCargoWhenCarryingPassengers() {
        bus.loadCargo(GoodsType.PASSENGERS, 15);

        int loaded = bus.loadCargo(GoodsType.FOOD, 5);

        assertEquals(0, loaded);
        assertEquals(15, bus.getCurrentLoad());
    }

    @Test
    void truckCannotLoadPassengersWhenCarryingGoods() {
        truck.loadCargo(GoodsType.FOOD, 10);

        int loaded = truck.loadCargo(GoodsType.PASSENGERS, 5);

        assertEquals(0, loaded);
        assertEquals(10, truck.getCurrentLoad());
    }

    // =========================================================================
    // Rejected cargo type preservation
    // =========================================================================

    @Test
    void originalCargoTypePreservedAfterWrongTypeRejection() {
        truck.loadCargo(GoodsType.STEEL, 25);

        truck.loadCargo(GoodsType.FOOD, 10);   // wrong type — must be rejected

        assertEquals(GoodsType.STEEL, truck.getCargoType(),
                "Cargo type must remain STEEL after a wrong-type loadCargo rejection");
    }

    @Test
    void multipleWrongTypeAttemptsDoNotCorruptCargoType() {
        truck.loadCargo(GoodsType.COAL, 10);

        truck.loadCargo(GoodsType.FOOD, 5);
        truck.loadCargo(GoodsType.STEEL, 5);
        truck.loadCargo(GoodsType.PASSENGERS, 1);

        assertEquals(GoodsType.COAL, truck.getCargoType());
        assertEquals(10, truck.getCurrentLoad());
    }

    @Test
    void cargoTypeResetsAfterFullUnloadAndCanAcceptNewType() {
        truck.loadCargo(GoodsType.COAL, 10);
        assertEquals(GoodsType.COAL, truck.getCargoType());

        truck.unload(10);
        assertNull(truck.getCargoType(), "Cargo type must be null after full unload");

        int loaded = truck.loadCargo(GoodsType.FOOD, 15);
        assertEquals(15, loaded);
        assertEquals(GoodsType.FOOD, truck.getCargoType(),
                "Vehicle should accept a new cargo type once it is empty");
    }

    @Test
    void cargoTypePreservedAfterRejectionAndPartialOriginalLoad() {
        // Load 30 STEEL; try to sneak in 10 COAL; load 5 more STEEL — total 35
        truck.loadCargo(GoodsType.STEEL, 30);
        truck.loadCargo(GoodsType.COAL, 10);   // rejected
        int added = truck.loadCargo(GoodsType.STEEL, 5);

        assertEquals(5, added);
        assertEquals(35, truck.getCurrentLoad());
        assertEquals(GoodsType.STEEL, truck.getCargoType());
    }
}
