package com.transporttycoon.model.vehicle;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for VehicleVariant enum.
 * Tests variant metadata, helper methods, and variant categorization.
 */
public class VehicleVariantTest {

    // =========================================================================
    // Truck Variants - Metadata Tests
    // =========================================================================

    @Test
    void basicTruckHasCorrectMetadata() {
        VehicleVariant variant = VehicleVariant.BASIC_TRUCK;
        assertEquals("Basic Truck", variant.getDisplayName());
        assertEquals(VehicleType.TRUCK, variant.getCategory());
        assertEquals(1.5, variant.getSpeed());
        assertEquals(50, variant.getCapacity());
        assertEquals(500.0, variant.getPurchaseCost());
        assertEquals(1.0, variant.getMaintenanceCost());
        assertEquals(0.8, variant.getRunningCostPerTile());
    }

    @Test
    void expressTruckHasCorrectMetadata() {
        VehicleVariant variant = VehicleVariant.EXPRESS_TRUCK;
        assertEquals("Express Truck", variant.getDisplayName());
        assertEquals(VehicleType.TRUCK, variant.getCategory());
        assertEquals(2.2, variant.getSpeed());
        assertEquals(40, variant.getCapacity());
        assertEquals(750.0, variant.getPurchaseCost());
        assertEquals(1.3, variant.getMaintenanceCost());
        assertEquals(1.0, variant.getRunningCostPerTile());
    }

    // =========================================================================
    // Bus Variants - Metadata Tests
    // =========================================================================

    @Test
    void standardBusHasCorrectMetadata() {
        VehicleVariant variant = VehicleVariant.STANDARD_BUS;
        assertEquals("Standard Bus", variant.getDisplayName());
        assertEquals(VehicleType.BUS, variant.getCategory());
        assertEquals(2.0, variant.getSpeed());
        assertEquals(40, variant.getCapacity());
        assertEquals(400.0, variant.getPurchaseCost());
        assertEquals(0.8, variant.getMaintenanceCost());
        assertEquals(0.8, variant.getRunningCostPerTile());
    }

    @Test
    void luxuryBusHasCorrectMetadata() {
        VehicleVariant variant = VehicleVariant.LUXURY_BUS;
        assertEquals("Luxury Bus", variant.getDisplayName());
        assertEquals(VehicleType.BUS, variant.getCategory());
        assertEquals(2.5, variant.getSpeed());
        assertEquals(30, variant.getCapacity());
        assertEquals(600.0, variant.getPurchaseCost());
        assertEquals(1.1, variant.getMaintenanceCost());
        assertEquals(1.0, variant.getRunningCostPerTile());
    }

    // =========================================================================
    // Variant Differences - Speed Tests
    // =========================================================================

    @Test
    void truckVariantsHaveDifferentSpeeds() {
        double basicSpeed = VehicleVariant.BASIC_TRUCK.getSpeed();
        double expressSpeed = VehicleVariant.EXPRESS_TRUCK.getSpeed();
        assertNotEquals(basicSpeed, expressSpeed, 
                "Truck variants should have different speeds");
        assertTrue(expressSpeed > basicSpeed,
                "Express truck should be faster than basic truck");
    }

    @Test
    void busVariantsHaveDifferentSpeeds() {
        double standardSpeed = VehicleVariant.STANDARD_BUS.getSpeed();
        double luxurySpeed = VehicleVariant.LUXURY_BUS.getSpeed();
        assertNotEquals(standardSpeed, luxurySpeed,
                "Bus variants should have different speeds");
        assertTrue(luxurySpeed > standardSpeed,
                "Luxury bus should be faster than standard bus");
    }

    // =========================================================================
    // Variant Differences - Capacity Tests
    // =========================================================================

    @Test
    void truckVariantsHaveDifferentCapacities() {
        int basicCapacity = VehicleVariant.BASIC_TRUCK.getCapacity();
        int expressCapacity = VehicleVariant.EXPRESS_TRUCK.getCapacity();
        assertNotEquals(basicCapacity, expressCapacity,
                "Truck variants should have different capacities");
        assertTrue(basicCapacity > expressCapacity,
                "Basic truck should have more capacity than express truck");
    }

    @Test
    void busVariantsHaveDifferentCapacities() {
        int standardCapacity = VehicleVariant.STANDARD_BUS.getCapacity();
        int luxuryCapacity = VehicleVariant.LUXURY_BUS.getCapacity();
        assertNotEquals(standardCapacity, luxuryCapacity,
                "Bus variants should have different capacities");
        assertTrue(standardCapacity > luxuryCapacity,
                "Standard bus should have more capacity than luxury bus");
    }

    // =========================================================================
    // Variant Differences - Cost Tests
    // =========================================================================

    @Test
    void truckVariantsHaveDifferentPurchaseCosts() {
        double basicCost = VehicleVariant.BASIC_TRUCK.getPurchaseCost();
        double expressCost = VehicleVariant.EXPRESS_TRUCK.getPurchaseCost();
        assertNotEquals(basicCost, expressCost,
                "Truck variants should have different purchase costs");
        assertTrue(expressCost > basicCost,
                "Express truck should cost more than basic truck");
    }

    @Test
    void busVariantsHaveDifferentPurchaseCosts() {
        double standardCost = VehicleVariant.STANDARD_BUS.getPurchaseCost();
        double luxuryCost = VehicleVariant.LUXURY_BUS.getPurchaseCost();
        assertNotEquals(standardCost, luxuryCost,
                "Bus variants should have different purchase costs");
        assertTrue(luxuryCost > standardCost,
                "Luxury bus should cost more than standard bus");
    }

    @Test
    void truckVariantsHaveDifferentMaintenanceCosts() {
        double basicMaint = VehicleVariant.BASIC_TRUCK.getMaintenanceCost();
        double expressMaint = VehicleVariant.EXPRESS_TRUCK.getMaintenanceCost();
        assertNotEquals(basicMaint, expressMaint,
                "Truck variants should have different maintenance costs");
        assertTrue(expressMaint > basicMaint,
                "Express truck should have higher maintenance than basic truck");
    }

    @Test
    void busVariantsHaveDifferentMaintenanceCosts() {
        double standardMaint = VehicleVariant.STANDARD_BUS.getMaintenanceCost();
        double luxuryMaint = VehicleVariant.LUXURY_BUS.getMaintenanceCost();
        assertNotEquals(standardMaint, luxuryMaint,
                "Bus variants should have different maintenance costs");
        assertTrue(luxuryMaint > standardMaint,
                "Luxury bus should have higher maintenance than standard bus");
    }

    // =========================================================================
    // Helper Method Tests - getTruckVariants()
    // =========================================================================

    @Test
    void getTruckVariantsReturnsAllTruckVariants() {
        VehicleVariant[] trucks = VehicleVariant.getTruckVariants();
        assertNotNull(trucks, "getTruckVariants() should not return null");
        assertEquals(2, trucks.length, "Should have exactly 2 truck variants");
    }

    @Test
    void getTruckVariantsContainsBasicTruck() {
        VehicleVariant[] trucks = VehicleVariant.getTruckVariants();
        boolean hasBasic = false;
        for (VehicleVariant v : trucks) {
            if (v == VehicleVariant.BASIC_TRUCK) {
                hasBasic = true;
                break;
            }
        }
        assertTrue(hasBasic, "getTruckVariants() should contain BASIC_TRUCK");
    }

    @Test
    void getTruckVariantsContainsExpressTruck() {
        VehicleVariant[] trucks = VehicleVariant.getTruckVariants();
        boolean hasExpress = false;
        for (VehicleVariant v : trucks) {
            if (v == VehicleVariant.EXPRESS_TRUCK) {
                hasExpress = true;
                break;
            }
        }
        assertTrue(hasExpress, "getTruckVariants() should contain EXPRESS_TRUCK");
    }

    @Test
    void getTruckVariantsDoesNotContainBusVariants() {
        VehicleVariant[] trucks = VehicleVariant.getTruckVariants();
        for (VehicleVariant v : trucks) {
            assertNotEquals(VehicleType.BUS, v.getCategory(),
                    "getTruckVariants() should not contain BUS variants");
        }
    }

    // =========================================================================
    // Helper Method Tests - getBusVariants()
    // =========================================================================

    @Test
    void getBusVariantsReturnsAllBusVariants() {
        VehicleVariant[] buses = VehicleVariant.getBusVariants();
        assertNotNull(buses, "getBusVariants() should not return null");
        assertEquals(2, buses.length, "Should have exactly 2 bus variants");
    }

    @Test
    void getBusVariantsContainsStandardBus() {
        VehicleVariant[] buses = VehicleVariant.getBusVariants();
        boolean hasStandard = false;
        for (VehicleVariant v : buses) {
            if (v == VehicleVariant.STANDARD_BUS) {
                hasStandard = true;
                break;
            }
        }
        assertTrue(hasStandard, "getBusVariants() should contain STANDARD_BUS");
    }

    @Test
    void getBusVariantsContainsLuxuryBus() {
        VehicleVariant[] buses = VehicleVariant.getBusVariants();
        boolean hasLuxury = false;
        for (VehicleVariant v : buses) {
            if (v == VehicleVariant.LUXURY_BUS) {
                hasLuxury = true;
                break;
            }
        }
        assertTrue(hasLuxury, "getBusVariants() should contain LUXURY_BUS");
    }

    @Test
    void getBusVariantsDoesNotContainTruckVariants() {
        VehicleVariant[] buses = VehicleVariant.getBusVariants();
        for (VehicleVariant v : buses) {
            assertNotEquals(VehicleType.TRUCK, v.getCategory(),
                    "getBusVariants() should not contain TRUCK variants");
        }
    }

    // =========================================================================
    // Helper Method Tests - getVariantsForType()
    // =========================================================================

    @Test
    void getVariantsForTypeTruckReturnsTruckVariants() {
        VehicleVariant[] variants = VehicleVariant.getVariantsForType(VehicleType.TRUCK);
        assertNotNull(variants, "getVariantsForType(TRUCK) should not return null");
        assertEquals(2, variants.length, "TRUCK type should have exactly 2 variants");
        for (VehicleVariant v : variants) {
            assertEquals(VehicleType.TRUCK, v.getCategory(),
                    "All variants should be TRUCK type");
        }
    }

    @Test
    void getVariantsForTypeBusReturnsBusVariants() {
        VehicleVariant[] variants = VehicleVariant.getVariantsForType(VehicleType.BUS);
        assertNotNull(variants, "getVariantsForType(BUS) should not return null");
        assertEquals(2, variants.length, "BUS type should have exactly 2 variants");
        for (VehicleVariant v : variants) {
            assertEquals(VehicleType.BUS, v.getCategory(),
                    "All variants should be BUS type");
        }
    }

    @Test
    void getVariantsForTypeTruckMatchesTruckVariantsArray() {
        VehicleVariant[] fromMethod = VehicleVariant.getVariantsForType(VehicleType.TRUCK);
        VehicleVariant[] fromTruckMethod = VehicleVariant.getTruckVariants();
        assertEquals(fromMethod.length, fromTruckMethod.length,
                "getVariantsForType(TRUCK) should match getTruckVariants() length");
    }

    @Test
    void getVariantsForTypeBusMatchesBusVariantsArray() {
        VehicleVariant[] fromMethod = VehicleVariant.getVariantsForType(VehicleType.BUS);
        VehicleVariant[] fromBusMethod = VehicleVariant.getBusVariants();
        assertEquals(fromMethod.length, fromBusMethod.length,
                "getVariantsForType(BUS) should match getBusVariants() length");
    }

    // =========================================================================
    // Categorization Tests
    // =========================================================================

    @Test
    void allVariantsAreCorrectlyCategories() {
        VehicleVariant[] trucks = VehicleVariant.getTruckVariants();
        VehicleVariant[] buses = VehicleVariant.getBusVariants();

        for (VehicleVariant v : trucks) {
            assertEquals(VehicleType.TRUCK, v.getCategory(),
                    "All truck variants should be categorized as TRUCK");
        }

        for (VehicleVariant v : buses) {
            assertEquals(VehicleType.BUS, v.getCategory(),
                    "All bus variants should be categorized as BUS");
        }
    }

    @Test
    void eachVariantHasSameTypeAndCategory() {
        assertEquals(VehicleVariant.BASIC_TRUCK.getCategory(), VehicleType.TRUCK);
        assertEquals(VehicleVariant.EXPRESS_TRUCK.getCategory(), VehicleType.TRUCK);
        assertEquals(VehicleVariant.STANDARD_BUS.getCategory(), VehicleType.BUS);
        assertEquals(VehicleVariant.LUXURY_BUS.getCategory(), VehicleType.BUS);
    }

    // =========================================================================
    // Metadata Validation Tests
    // =========================================================================

    @Test
    void allVariantsHavePositiveSpeed() {
        assertTrue(VehicleVariant.BASIC_TRUCK.getSpeed() > 0);
        assertTrue(VehicleVariant.EXPRESS_TRUCK.getSpeed() > 0);
        assertTrue(VehicleVariant.STANDARD_BUS.getSpeed() > 0);
        assertTrue(VehicleVariant.LUXURY_BUS.getSpeed() > 0);
    }

    @Test
    void allVariantsHavePositiveCapacity() {
        assertTrue(VehicleVariant.BASIC_TRUCK.getCapacity() > 0);
        assertTrue(VehicleVariant.EXPRESS_TRUCK.getCapacity() > 0);
        assertTrue(VehicleVariant.STANDARD_BUS.getCapacity() > 0);
        assertTrue(VehicleVariant.LUXURY_BUS.getCapacity() > 0);
    }

    @Test
    void allVariantsHavePositivePurchaseCost() {
        assertTrue(VehicleVariant.BASIC_TRUCK.getPurchaseCost() > 0);
        assertTrue(VehicleVariant.EXPRESS_TRUCK.getPurchaseCost() > 0);
        assertTrue(VehicleVariant.STANDARD_BUS.getPurchaseCost() > 0);
        assertTrue(VehicleVariant.LUXURY_BUS.getPurchaseCost() > 0);
    }

    @Test
    void allVariantsHavePositiveMaintenanceCost() {
        assertTrue(VehicleVariant.BASIC_TRUCK.getMaintenanceCost() > 0);
        assertTrue(VehicleVariant.EXPRESS_TRUCK.getMaintenanceCost() > 0);
        assertTrue(VehicleVariant.STANDARD_BUS.getMaintenanceCost() > 0);
        assertTrue(VehicleVariant.LUXURY_BUS.getMaintenanceCost() > 0);
    }

    @Test
    void allVariantsHavePositiveRunningCost() {
        assertTrue(VehicleVariant.BASIC_TRUCK.getRunningCostPerTile() > 0);
        assertTrue(VehicleVariant.EXPRESS_TRUCK.getRunningCostPerTile() > 0);
        assertTrue(VehicleVariant.STANDARD_BUS.getRunningCostPerTile() > 0);
        assertTrue(VehicleVariant.LUXURY_BUS.getRunningCostPerTile() > 0);
    }

    @Test
    void allVariantsHaveNonNullDisplayName() {
        assertNotNull(VehicleVariant.BASIC_TRUCK.getDisplayName());
        assertNotNull(VehicleVariant.EXPRESS_TRUCK.getDisplayName());
        assertNotNull(VehicleVariant.STANDARD_BUS.getDisplayName());
        assertNotNull(VehicleVariant.LUXURY_BUS.getDisplayName());
    }

    @Test
    void allVariantsHaveNonEmptyDisplayName() {
        assertFalse(VehicleVariant.BASIC_TRUCK.getDisplayName().isEmpty());
        assertFalse(VehicleVariant.EXPRESS_TRUCK.getDisplayName().isEmpty());
        assertFalse(VehicleVariant.STANDARD_BUS.getDisplayName().isEmpty());
        assertFalse(VehicleVariant.LUXURY_BUS.getDisplayName().isEmpty());
    }
}
