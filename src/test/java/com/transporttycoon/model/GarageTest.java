package com.transporttycoon.model;

import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Garage class.
 *
 * Tests verify that:
 * - Garage objects store position, name, and capacity correctly
 * - Garage validates all input parameters during construction
 * - Vehicle storage and capacity management works properly
 * - Maintenance cost calculations are accurate
 * - Garage equality and hashing work based on position
 * - Invalid operations throw appropriate exceptions
 *
 * @author Member 2
 * @since Milestone 2
 * @see Garage
 * @see Vehicle
 */
class GarageTest {

    private Garage garage;
    private Vehicle testVehicle1;
    private Vehicle testVehicle2;

    @BeforeEach
    void setUp() {
        garage = new Garage("Test Garage", 5, 10, 3);
        testVehicle1 = createTestVehicle("V1");
        testVehicle2 = createTestVehicle("V2");
    }

    private Vehicle createTestVehicle(String id) {
        return new TestVehicle(id, 50.0, 100, 1.0, 5.0, 10.0);
    }

    // Constructor Tests

    @Test
    void constructorShouldStoreAllParameters() {
        Garage g = new Garage("My Garage", 7, 8, 5);
        assertEquals("My Garage", g.getName());
        assertEquals(7, g.getX());
        assertEquals(8, g.getY());
        assertEquals(5, g.getCapacity());
    }

    @Test
    void constructorShouldRejectNullName() {
        assertThrows(IllegalArgumentException.class, () -> new Garage(null, 5, 5, 3));
    }

    @Test
    void constructorShouldRejectBlankName() {
        assertThrows(IllegalArgumentException.class, () -> new Garage("   ", 5, 5, 3));
    }

    @Test
    void constructorShouldRejectNegativeX() {
        assertThrows(IllegalArgumentException.class, () -> new Garage("Garage", -1, 5, 3));
    }

    @Test
    void constructorShouldRejectNegativeY() {
        assertThrows(IllegalArgumentException.class, () -> new Garage("Garage", 5, -1, 3));
    }

    @Test
    void constructorShouldAcceptZeroCoordinates() {
        Garage g = new Garage("Origin Garage", 0, 0, 2);
        assertEquals(0, g.getX());
        assertEquals(0, g.getY());
    }

    @Test
    void constructorShouldRejectZeroCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new Garage("Garage", 5, 5, 0));
    }

    @Test
    void constructorShouldRejectNegativeCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new Garage("Garage", 5, 5, -5));
    }

    @Test
    void constructorShouldStartWithEmptyVehicleList() {
        assertEquals(0, garage.getVehicleCount());
        assertTrue(garage.getStoredVehicles().isEmpty());
    }

    // Getters Tests

    @Test
    void getNameShouldReturnGarageName() {
        assertEquals("Test Garage", garage.getName());
    }

    @Test
    void getXShouldReturnXCoordinate() {
        assertEquals(5, garage.getX());
    }

    @Test
    void getYShouldReturnYCoordinate() {
        assertEquals(10, garage.getY());
    }

    @Test
    void getCapacityShouldReturnMaxVehicles() {
        assertEquals(3, garage.getCapacity());
    }

    // Vehicle Storage Tests

    @Test
    void addVehicleShouldStoreVehicle() {
        garage.addVehicle(testVehicle1);
        assertEquals(1, garage.getVehicleCount());
        assertTrue(garage.getStoredVehicles().contains(testVehicle1));
    }

    @Test
    void addVehicleShouldRejectNullVehicle() {
        assertThrows(IllegalArgumentException.class, () -> garage.addVehicle(null));
    }

    @Test
    void canAcceptVehicleShouldReturnTrueWhenBelowCapacity() {
        garage.addVehicle(testVehicle1);
        assertTrue(garage.canAcceptVehicle());
    }

    @Test
    void canAcceptVehicleShouldReturnFalseWhenAtCapacity() {
        garage.addVehicle(testVehicle1);
        garage.addVehicle(testVehicle2);
        garage.addVehicle(createTestVehicle("V3"));
        assertFalse(garage.canAcceptVehicle());
    }

    @Test
    void addVehicleShouldThrowWhenGarageIsFull() {
        garage.addVehicle(testVehicle1);
        garage.addVehicle(testVehicle2);
        garage.addVehicle(createTestVehicle("V3"));
        assertThrows(IllegalStateException.class, () -> garage.addVehicle(createTestVehicle("V4")));
    }

    @Test
    void removeVehicleShouldRemoveStoredVehicle() {
        garage.addVehicle(testVehicle1);
        assertEquals(1, garage.getVehicleCount());

        boolean removed = garage.removeVehicle(testVehicle1);

        assertTrue(removed);
        assertEquals(0, garage.getVehicleCount());
        assertFalse(garage.getStoredVehicles().contains(testVehicle1));
    }

    @Test
    void removeVehicleShouldReturnFalseIfVehicleNotInGarage() {
        boolean removed = garage.removeVehicle(testVehicle1);
        assertFalse(removed);
    }

    @Test
    void removeVehicleShouldRejectNull() {
        assertThrows(IllegalArgumentException.class, () -> garage.removeVehicle(null));
    }

    @Test
    void getStoredVehiclesShouldReturnUnmodifiableList() {
        garage.addVehicle(testVehicle1);
        java.util.List<Vehicle> list = garage.getStoredVehicles();
        assertThrows(UnsupportedOperationException.class, () -> list.add(testVehicle2));
    }

    @Test
    void multipleVehiclesCanBeStored() {
        garage.addVehicle(testVehicle1);
        garage.addVehicle(testVehicle2);
        Vehicle v3 = createTestVehicle("V3");
        garage.addVehicle(v3);

        assertEquals(3, garage.getVehicleCount());
        assertTrue(garage.getStoredVehicles().contains(testVehicle1));
        assertTrue(garage.getStoredVehicles().contains(testVehicle2));
        assertTrue(garage.getStoredVehicles().contains(v3));
    }

    // Capacity Tests

    @Test
    void getRemainingCapacityShouldReturnCorrectValue() {
        assertEquals(3, garage.getRemainingCapacity());
        garage.addVehicle(testVehicle1);
        assertEquals(2, garage.getRemainingCapacity());
        garage.addVehicle(testVehicle2);
        assertEquals(1, garage.getRemainingCapacity());
    }

    @Test
    void isFullShouldReturnTrueWhenAtCapacity() {
        assertFalse(garage.isFull());
        garage.addVehicle(testVehicle1);
        garage.addVehicle(testVehicle2);
        assertFalse(garage.isFull());
        garage.addVehicle(createTestVehicle("V3"));
        assertTrue(garage.isFull());
    }

    // Maintenance Cost Tests

    @Test
    void calculateMaintenanceCostShouldBeZeroForEmptyGarage() {
        assertEquals(0.0, garage.calculateMaintenanceCost());
    }

    @Test
    void calculateMaintenanceCostShouldScaleWithVehicleCount() {
        garage.addVehicle(testVehicle1);
        assertEquals(0.5, garage.calculateMaintenanceCost());
        garage.addVehicle(testVehicle2);
        assertEquals(1.0, garage.calculateMaintenanceCost());
        garage.addVehicle(createTestVehicle("V3"));
        assertEquals(1.5, garage.calculateMaintenanceCost());
    }

    @Test
    void maintenanceCostShouldUpdateAfterRemoval() {
        garage.addVehicle(testVehicle1);
        garage.addVehicle(testVehicle2);
        assertEquals(1.0, garage.calculateMaintenanceCost());
        garage.removeVehicle(testVehicle1);
        assertEquals(0.5, garage.calculateMaintenanceCost());
    }

    // Equality and Hashing Tests

    @Test
    void garagesAtSamePositionShouldBeEqual() {
        Garage g1 = new Garage("Garage A", 5, 10, 3);
        Garage g2 = new Garage("Garage B", 5, 10, 5);
        assertEquals(g1, g2);
    }

    @Test
    void garagesAtDifferentPositionsShouldNotBeEqual() {
        Garage g1 = new Garage("Garage A", 5, 10, 3);
        Garage g2 = new Garage("Garage A", 5, 11, 3);
        assertNotEquals(g1, g2);
    }

    @Test
    void garagesAtSamePositionShouldHaveSameHashCode() {
        Garage g1 = new Garage("Garage A", 8, 12, 3);
        Garage g2 = new Garage("Garage B", 8, 12, 5);
        assertEquals(g1.hashCode(), g2.hashCode());
    }

    @Test
    void garageShouldNotBeEqualToNull() {
        assertNotEquals(garage, null);
    }

    @Test
    void garageShouldNotBeEqualToOtherTypes() {
        assertNotEquals(garage, "Not a garage");
        assertNotEquals(garage, 42);
    }

    // String Representation Tests

    @Test
    void toStringShouldIncludeNameAndPosition() {
        String str = garage.toString();
        assertTrue(str.contains("Test Garage"));
        assertTrue(str.contains("5"));
        assertTrue(str.contains("10"));
    }

    @Test
    void toStringShouldIncludeVehicleCountAndCapacity() {
        garage.addVehicle(testVehicle1);
        garage.addVehicle(testVehicle2);
        String str = garage.toString();
        assertTrue(str.contains("2/3"));
    }

    @Test
    void toStringForEmptyGarageShouldShowZeroVehicles() {
        String str = garage.toString();
        assertTrue(str.contains("0/3"));
    }

    // Edge Cases

    @Test
    void garageWithCapacityOneShouldWork() {
        Garage smallGarage = new Garage("Single Bay", 0, 0, 1);
        assertTrue(smallGarage.canAcceptVehicle());
        smallGarage.addVehicle(testVehicle1);
        assertFalse(smallGarage.canAcceptVehicle());
    }

    @Test
    void garageWithLargeCapacityShouldWork() {
        Garage largeGarage = new Garage("Mega Depot", 0, 0, 100);
        for (int i = 0; i < 100; i++) {
            largeGarage.addVehicle(createTestVehicle("V" + i));
        }
        assertEquals(100, largeGarage.getVehicleCount());
        assertFalse(largeGarage.canAcceptVehicle());
    }

    @Test
    void getVehicleCountShouldAlwaysMatchListSize() {
        assertEquals(0, garage.getVehicleCount());
        garage.addVehicle(testVehicle1);
        assertEquals(garage.getStoredVehicles().size(), garage.getVehicleCount());
        garage.addVehicle(testVehicle2);
        assertEquals(garage.getStoredVehicles().size(), garage.getVehicleCount());
        garage.removeVehicle(testVehicle1);
        assertEquals(garage.getStoredVehicles().size(), garage.getVehicleCount());
    }

    // Test Vehicle Implementation

    /**
     * Minimal test implementation of Vehicle for testing purposes.
     */
    public static class TestVehicle extends Vehicle {
        /**
         * Creates a test vehicle.
         */
        public TestVehicle(String id, double speed, int capacity, double maintenanceCost,
                          double x, double y) {
            super(id, VehicleType.TRUCK, speed, capacity, maintenanceCost, x, y);
        }
    }
}
