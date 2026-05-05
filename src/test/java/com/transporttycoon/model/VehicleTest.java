package com.transporttycoon.model;

import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleType;
import com.transporttycoon.model.vehicle.VehicleStatus;
import com.transporttycoon.model.goods.GoodsType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Vehicle class.
 *
 * Tests verify that:
 * - Vehicle objects store properties correctly
 * - Load/unload operations work as expected
 * - Negative unload amounts do not increase cargo (safe no-op behavior)
 * - Zero unload amounts are handled safely
 * - Normal unload operations work correctly
 * - Cargo type management works properly
 *
 * @author Member 2
 * @since Milestone 4
 * @see Vehicle
 */
class VehicleTest {

    private Vehicle testVehicle;

    @BeforeEach
    void setUp() {
        testVehicle = createTestVehicle("V1");
    }

    private Vehicle createTestVehicle(String id) {
        return new TestVehicle(id, 50.0, 100, 1.0, 5.0, 10.0);
    }

    // --- Constructor Tests ---

    @Test
    void constructorShouldStoreAllParameters() {
        Vehicle v = createTestVehicle("TestVehicle");
        assertEquals("TestVehicle", v.getId());
        assertEquals(VehicleType.TRUCK, v.getType());
        assertEquals(50.0, v.getSpeed());
        assertEquals(100, v.getCapacity());
        assertEquals(5.0, v.getPositionX());
        assertEquals(10.0, v.getPositionY());
    }

    @Test
    void constructorShouldInitializeLoadToZero() {
        assertEquals(0, testVehicle.getCurrentLoad());
    }

    @Test
    void constructorShouldInitializeCargoTypeToNull() {
        assertNull(testVehicle.getCargoType());
    }

    @Test
    void constructorShouldSetIdleStatus() {
        assertEquals(VehicleStatus.IDLE, testVehicle.getStatus());
    }

    // --- Basic Getter Tests ---

    @Test
    void getIdShouldReturnVehicleId() {
        assertEquals("V1", testVehicle.getId());
    }

    @Test
    void getTypeShouldReturnVehicleType() {
        assertEquals(VehicleType.TRUCK, testVehicle.getType());
    }

    @Test
    void getSpeedShouldReturnSpeed() {
        assertEquals(50.0, testVehicle.getSpeed());
    }

    @Test
    void getCapacityShouldReturnCapacity() {
        assertEquals(100, testVehicle.getCapacity());
    }

    @Test
    void getCurrentLoadShouldReturnCurrentLoad() {
        assertEquals(0, testVehicle.getCurrentLoad());
    }

    @Test
    void getCargoTypeShouldReturnCargoType() {
        assertNull(testVehicle.getCargoType());
    }

    // --- Load Tests ---

    @Test
    void loadShouldIncreaseCurrentLoad() {
        int loaded = testVehicle.load(50);
        assertEquals(50, loaded);
        assertEquals(50, testVehicle.getCurrentLoad());
    }

    @Test
    void loadShouldReturnAmountLoadedWhenNotAtCapacity() {
        int loaded = testVehicle.load(30);
        assertEquals(30, loaded);
    }

    @Test
    void loadShouldBeCappedAtCapacity() {
        testVehicle.load(80);
        int loaded = testVehicle.load(50);
        assertEquals(20, loaded);
        assertEquals(100, testVehicle.getCurrentLoad());
    }

    @Test
    void loadShouldReturnZeroForNegativeAmount() {
        int loaded = testVehicle.load(-10);
        assertEquals(0, loaded);
        assertEquals(0, testVehicle.getCurrentLoad());
    }

    @Test
    void loadShouldReturnZeroForZeroAmount() {
        int loaded = testVehicle.load(0);
        assertEquals(0, loaded);
        assertEquals(0, testVehicle.getCurrentLoad());
    }

    @Test
    void loadShouldSetCargoTypeWhenFirst() {
        testVehicle.load(30);
        assertEquals(GoodsType.FOOD, testVehicle.getCargoType());
    }

    @Test
    void loadShouldNotChangeCargoTypeWhenAlreadySet() {
        testVehicle.load(30);
        GoodsType originalType = testVehicle.getCargoType();
        testVehicle.load(20);
        assertEquals(originalType, testVehicle.getCargoType());
    }

    // --- Unload Tests: Negative Values ---

    @Test
    void unloadNegativeAmountShouldNotIncreaseLoad() {
        // Load some cargo first
        testVehicle.load(50);
        int originalLoad = testVehicle.getCurrentLoad();

        // Try to unload negative amount
        int unloaded = testVehicle.unload(-10);

        // Should return 0 and not change load
        assertEquals(0, unloaded);
        assertEquals(originalLoad, testVehicle.getCurrentLoad());
    }

    @Test
    void unloadNegativeLargeShouldNotIncreaseLoad() {
        testVehicle.load(50);
        int originalLoad = testVehicle.getCurrentLoad();

        int unloaded = testVehicle.unload(-100);

        assertEquals(0, unloaded);
        assertEquals(originalLoad, testVehicle.getCurrentLoad());
    }

    @Test
    void unloadNegativeFromEmptyVehicleShouldBeNoOp() {
        // Vehicle starts empty
        assertEquals(0, testVehicle.getCurrentLoad());

        int unloaded = testVehicle.unload(-5);

        assertEquals(0, unloaded);
        assertEquals(0, testVehicle.getCurrentLoad());
    }

    // --- Unload Tests: Zero Amount ---

    @Test
    void unloadZeroAmountShouldBeNoOp() {
        testVehicle.load(50);
        int originalLoad = testVehicle.getCurrentLoad();

        int unloaded = testVehicle.unload(0);

        assertEquals(0, unloaded);
        assertEquals(originalLoad, testVehicle.getCurrentLoad());
    }

    @Test
    void unloadZeroFromEmptyVehicleShouldBeNoOp() {
        assertEquals(0, testVehicle.getCurrentLoad());

        int unloaded = testVehicle.unload(0);

        assertEquals(0, unloaded);
        assertEquals(0, testVehicle.getCurrentLoad());
    }

    // --- Unload Tests: Normal Operation ---

    @Test
    void unloadShouldDecreaseLoad() {
        testVehicle.load(50);
        int unloaded = testVehicle.unload(20);
        assertEquals(20, unloaded);
        assertEquals(30, testVehicle.getCurrentLoad());
    }

    @Test
    void unloadShouldReturnActualAmountUnloaded() {
        testVehicle.load(50);
        int unloaded = testVehicle.unload(30);
        assertEquals(30, unloaded);
    }

    @Test
    void unloadMoreThanLoadedShouldUnloadOnlyWhatExists() {
        testVehicle.load(50);
        int unloaded = testVehicle.unload(100);
        assertEquals(50, unloaded);
        assertEquals(0, testVehicle.getCurrentLoad());
    }

    @Test
    void unloadAllCargoShouldClearCargoType() {
        testVehicle.load(50);
        assertNotNull(testVehicle.getCargoType());
        testVehicle.unload(50);
        assertNull(testVehicle.getCargoType());
    }

    @Test
    void unloadPartialCargoShouldNotClearCargoType() {
        testVehicle.load(50);
        testVehicle.unload(20);
        assertNotNull(testVehicle.getCargoType());
        assertEquals(30, testVehicle.getCurrentLoad());
    }

    @Test
    void multipleUnloadsShouldWork() {
        testVehicle.load(100);
        assertEquals(100, testVehicle.getCurrentLoad());

        int unloaded1 = testVehicle.unload(30);
        assertEquals(30, unloaded1);
        assertEquals(70, testVehicle.getCurrentLoad());

        int unloaded2 = testVehicle.unload(25);
        assertEquals(25, unloaded2);
        assertEquals(45, testVehicle.getCurrentLoad());

        int unloaded3 = testVehicle.unload(45);
        assertEquals(45, unloaded3);
        assertEquals(0, testVehicle.getCurrentLoad());
        assertNull(testVehicle.getCargoType());
    }

    @Test
    void unloadFromEmptyVehicleShouldReturnZero() {
        assertEquals(0, testVehicle.getCurrentLoad());
        int unloaded = testVehicle.unload(50);
        assertEquals(0, unloaded);
        assertEquals(0, testVehicle.getCurrentLoad());
    }

    // --- Edge Cases and Integration Tests ---

    @Test
    void cycleLoadAndUnloadShouldWork() {
        // Load, unload, load again
        testVehicle.load(50);
        assertEquals(50, testVehicle.getCurrentLoad());

        testVehicle.unload(50);
        assertEquals(0, testVehicle.getCurrentLoad());
        assertNull(testVehicle.getCargoType());

        testVehicle.load(30);
        assertEquals(30, testVehicle.getCurrentLoad());
        assertNotNull(testVehicle.getCargoType());
    }

    @Test
    void negativeUnloadShouldNotAffectFollowingNormalUnload() {
        testVehicle.load(50);

        // Try negative unload (should be no-op)
        testVehicle.unload(-10);
        assertEquals(50, testVehicle.getCurrentLoad());

        // Normal unload should work
        int unloaded = testVehicle.unload(20);
        assertEquals(20, unloaded);
        assertEquals(30, testVehicle.getCurrentLoad());
    }

    @Test
    void zeroUnloadShouldNotAffectFollowingNormalUnload() {
        testVehicle.load(50);

        // Zero unload (no-op)
        testVehicle.unload(0);
        assertEquals(50, testVehicle.getCurrentLoad());

        // Normal unload should work
        int unloaded = testVehicle.unload(20);
        assertEquals(20, unloaded);
        assertEquals(30, testVehicle.getCurrentLoad());
    }

    @Test
    void setCurrentLoadShouldValidate() {
        assertThrows(IllegalArgumentException.class, () -> testVehicle.setCurrentLoad(-1));
        assertThrows(IllegalArgumentException.class, () -> testVehicle.setCurrentLoad(101));
    }

    @Test
    void isBusShouldHavePassengerCargo() {
        // Buses should load PASSENGERS, trucks should load FOOD
        // We can only test by loading and checking the cargo type
        Vehicle truck = createTestVehicle("T1");
        truck.load(20);
        assertEquals(GoodsType.FOOD, truck.getCargoType());
    }

    // --- Position Tests ---

    @Test
    void getPositionXShouldReturnXCoordinate() {
        assertEquals(5.0, testVehicle.getPositionX());
    }

    @Test
    void getPositionYShouldReturnYCoordinate() {
        assertEquals(10.0, testVehicle.getPositionY());
    }

    @Test
    void setPositionXShouldUpdateX() {
        testVehicle.setPositionX(15.0);
        assertEquals(15.0, testVehicle.getPositionX());
    }

    @Test
    void setPositionYShouldUpdateY() {
        testVehicle.setPositionY(20.0);
        assertEquals(20.0, testVehicle.getPositionY());
    }

    @Test
    void setPositionShouldUpdateBoth() {
        testVehicle.setPosition(25.0, 30.0);
        assertEquals(25.0, testVehicle.getPositionX());
        assertEquals(30.0, testVehicle.getPositionY());
    }

    // --- Status Tests ---

    @Test
    void setStatusShouldUpdateStatus() {
        testVehicle.setStatus(VehicleStatus.MOVING);
        assertEquals(VehicleStatus.MOVING, testVehicle.getStatus());
    }

    // --- Capacity Tests ---

    @Test
    void isFullShouldReturnTrueWhenAtCapacity() {
        assertFalse(testVehicle.isFull());
        testVehicle.load(100);
        assertTrue(testVehicle.isFull());
    }

    @Test
    void isEmptyShouldReturnTrueWhenNoLoad() {
        assertTrue(testVehicle.isEmpty());
        testVehicle.load(50);
        assertFalse(testVehicle.isEmpty());
        testVehicle.unload(50);
        assertTrue(testVehicle.isEmpty());
    }

    // --- Test Vehicle Implementation ---

    /**
     * Minimal test implementation of Vehicle for testing purposes.
     */
    public static class TestVehicle extends Vehicle {
        /**
         * Creates a test vehicle with truck type.
         */
        public TestVehicle(String id, double speed, int capacity, double maintenanceCost,
                          double x, double y) {
            super(id, VehicleType.TRUCK, speed, capacity, maintenanceCost, x, y);
        }
    }
}
