package com.transporttycoon.model.road;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for BridgeType enum.
 * Tests bridge type metadata, costs, speed multipliers, and helper methods.
 *
 * @author Team
 * @since Milestone 4
 */
public class BridgeTypeTest {

    // =========================================================================
    // Wooden Bridge Tests
    // =========================================================================

    @Test
    void woodenBridgeHasCorrectDisplayName() {
        assertEquals("Wooden Bridge", BridgeType.WOOD.getDisplayName());
    }

    @Test
    void woodenBridgeHasCorrectBaseCost() {
        assertEquals(500.0, BridgeType.WOOD.getBaseCost());
    }

    @Test
    void woodenBridgeHasCorrectConstructionCost() {
        // calculateBuildCost(1) = 500 + 150*1 = 650.0
        assertEquals(650.0, BridgeType.WOOD.getConstructionCost());
    }

    @Test
    void woodenBridgeHasSlowerSpeed() {
        assertEquals(0.9, BridgeType.WOOD.getSpeedMultiplier());
    }

    @Test
    void woodenBridgeHasLimitedRange() {
        assertEquals(3, BridgeType.WOOD.getMaxBridgeDistance());
    }

    @Test
    void woodenBridgeHasConstructionModifier() {
        assertEquals(2.0, BridgeType.WOOD.getConstructionModifier());
    }

    // =========================================================================
    // Stone Bridge Tests
    // =========================================================================

    @Test
    void stoneBridgeHasCorrectDisplayName() {
        assertEquals("Stone Bridge", BridgeType.STONE.getDisplayName());
    }

    @Test
    void stoneBridgeHasCorrectBaseCost() {
        assertEquals(1000.0, BridgeType.STONE.getBaseCost());
    }

    @Test
    void stoneBridgeHasCorrectConstructionCost() {
        // calculateBuildCost(1) = 1000 + 300*1 = 1300.0
        assertEquals(1300.0, BridgeType.STONE.getConstructionCost());
    }

    @Test
    void stoneBridgeHasNormalSpeed() {
        assertEquals(1.0, BridgeType.STONE.getSpeedMultiplier());
    }

    @Test
    void stoneBridgeHasMediumRange() {
        assertEquals(5, BridgeType.STONE.getMaxBridgeDistance());
    }

    @Test
    void stoneBridgeHasConstructionModifier() {
        assertEquals(2.0, BridgeType.STONE.getConstructionModifier());
    }

    // =========================================================================
    // Steel Bridge Tests
    // =========================================================================

    @Test
    void steelBridgeHasCorrectDisplayName() {
        assertEquals("Steel Bridge", BridgeType.STEEL.getDisplayName());
    }

    @Test
    void steelBridgeHasCorrectBaseCost() {
        assertEquals(2000.0, BridgeType.STEEL.getBaseCost());
    }

    @Test
    void steelBridgeHasCorrectConstructionCost() {
        // calculateBuildCost(1) = 2000 + 500*1 = 2500.0
        assertEquals(2500.0, BridgeType.STEEL.getConstructionCost());
    }

    @Test
    void steelBridgeHasFasterSpeed() {
        assertEquals(1.1, BridgeType.STEEL.getSpeedMultiplier());
    }

    @Test
    void steelBridgeHasLongestRange() {
        assertEquals(10, BridgeType.STEEL.getMaxBridgeDistance());
    }

    @Test
    void steelBridgeHasConstructionModifier() {
        assertEquals(2.0, BridgeType.STEEL.getConstructionModifier());
    }

    // =========================================================================
    // Cost Differences Tests
    // =========================================================================

    @Test
    void bridgeTypesCostDifferentAmounts() {
        double woodCost = BridgeType.WOOD.getConstructionCost();
        double stoneCost = BridgeType.STONE.getConstructionCost();
        double steelCost = BridgeType.STEEL.getConstructionCost();

        assertNotEquals(woodCost, stoneCost, "Wood and Stone costs should differ");
        assertNotEquals(stoneCost, steelCost, "Stone and Steel costs should differ");
        assertNotEquals(woodCost, steelCost, "Wood and Steel costs should differ");

        assertTrue(woodCost < stoneCost, "Wood should be cheaper than Stone");
        assertTrue(stoneCost < steelCost, "Stone should be cheaper than Steel");
    }

    @Test
    void steelBridgeIsMostExpensive() {
        double steelCost = BridgeType.STEEL.getConstructionCost();
        assertTrue(steelCost > BridgeType.STONE.getConstructionCost());
        assertTrue(steelCost > BridgeType.WOOD.getConstructionCost());
    }

    @Test
    void woodenBridgeIsCheapest() {
        double woodCost = BridgeType.WOOD.getConstructionCost();
        assertTrue(woodCost < BridgeType.STONE.getConstructionCost());
        assertTrue(woodCost < BridgeType.STEEL.getConstructionCost());
    }

    // =========================================================================
    // Speed Multiplier Differences Tests
    // =========================================================================

    @Test
    void bridgeTypesHaveDifferentSpeeds() {
        double woodSpeed = BridgeType.WOOD.getSpeedMultiplier();
        double stoneSpeed = BridgeType.STONE.getSpeedMultiplier();
        double steelSpeed = BridgeType.STEEL.getSpeedMultiplier();

        assertNotEquals(woodSpeed, stoneSpeed, "Wood and Stone speeds should differ");
        assertNotEquals(stoneSpeed, steelSpeed, "Stone and Steel speeds should differ");
        assertNotEquals(woodSpeed, steelSpeed, "Wood and Steel speeds should differ");

        assertTrue(woodSpeed < stoneSpeed, "Wood should be slower than Stone");
        assertTrue(stoneSpeed < steelSpeed, "Stone should be slower than Steel");
    }

    @Test
    void steelBridgeIsFastest() {
        double steelSpeed = BridgeType.STEEL.getSpeedMultiplier();
        assertTrue(steelSpeed > BridgeType.STONE.getSpeedMultiplier());
        assertTrue(steelSpeed > BridgeType.WOOD.getSpeedMultiplier());
    }

    @Test
    void woodenBridgeIsSlowest() {
        double woodSpeed = BridgeType.WOOD.getSpeedMultiplier();
        assertTrue(woodSpeed < BridgeType.STONE.getSpeedMultiplier());
        assertTrue(woodSpeed < BridgeType.STEEL.getSpeedMultiplier());
    }

    // =========================================================================
    // Range Differences Tests
    // =========================================================================

    @Test
    void bridgeTypesHaveDifferentRanges() {
        int woodRange = BridgeType.WOOD.getMaxBridgeDistance();
        int stoneRange = BridgeType.STONE.getMaxBridgeDistance();
        int steelRange = BridgeType.STEEL.getMaxBridgeDistance();

        assertNotEquals(woodRange, stoneRange, "Wood and Stone ranges should differ");
        assertNotEquals(stoneRange, steelRange, "Stone and Steel ranges should differ");
        assertNotEquals(woodRange, steelRange, "Wood and Steel ranges should differ");

        assertTrue(woodRange < stoneRange, "Wood range should be less than Stone");
        assertTrue(stoneRange < steelRange, "Stone range should be less than Steel");
    }

    @Test
    void steelBridgeHasLongestMaxDistance() {
        int steelRange = BridgeType.STEEL.getMaxBridgeDistance();
        assertTrue(steelRange > BridgeType.STONE.getMaxBridgeDistance());
        assertTrue(steelRange > BridgeType.WOOD.getMaxBridgeDistance());
    }

    @Test
    void woodenBridgeHasShortestMaxDistance() {
        int woodRange = BridgeType.WOOD.getMaxBridgeDistance();
        assertTrue(woodRange < BridgeType.STONE.getMaxBridgeDistance());
        assertTrue(woodRange < BridgeType.STEEL.getMaxBridgeDistance());
    }

    // =========================================================================
    // Helper Method Tests
    // =========================================================================

    @Test
    void getAllTypesReturnsAllBridgeTypes() {
        BridgeType[] types = BridgeType.getAllTypes();
        assertNotNull(types);
        assertEquals(3, types.length, "Should have exactly 3 bridge types");
    }

    @Test
    void getAllTypesContainsWood() {
        BridgeType[] types = BridgeType.getAllTypes();
        boolean hasWood = false;
        for (BridgeType type : types) {
            if (type == BridgeType.WOOD) {
                hasWood = true;
                break;
            }
        }
        assertTrue(hasWood, "getAllTypes() should contain WOOD");
    }

    @Test
    void getAllTypesContainsStone() {
        BridgeType[] types = BridgeType.getAllTypes();
        boolean hasStone = false;
        for (BridgeType type : types) {
            if (type == BridgeType.STONE) {
                hasStone = true;
                break;
            }
        }
        assertTrue(hasStone, "getAllTypes() should contain STONE");
    }

    @Test
    void getAllTypesContainsSteel() {
        BridgeType[] types = BridgeType.getAllTypes();
        boolean hasSteel = false;
        for (BridgeType type : types) {
            if (type == BridgeType.STEEL) {
                hasSteel = true;
                break;
            }
        }
        assertTrue(hasSteel, "getAllTypes() should contain STEEL");
    }

    @Test
    void getCheapestReturnWood() {
        BridgeType cheapest = BridgeType.getCheapest();
        assertEquals(BridgeType.WOOD, cheapest);
    }

    @Test
    void getFastestReturnSteel() {
        BridgeType fastest = BridgeType.getFastest();
        assertEquals(BridgeType.STEEL, fastest);
    }

    @Test
    void getLongestRangeReturnSteel() {
        BridgeType longest = BridgeType.getLongestRange();
        assertEquals(BridgeType.STEEL, longest);
    }

    // =========================================================================
    // Metadata Validation Tests
    // =========================================================================

    @Test
    void allBridgeTypesHavePositiveBaseCost() {
        assertTrue(BridgeType.WOOD.getBaseCost() > 0);
        assertTrue(BridgeType.STONE.getBaseCost() > 0);
        assertTrue(BridgeType.STEEL.getBaseCost() > 0);
    }

    @Test
    void allBridgeTypesHavePositiveConstructionCost() {
        assertTrue(BridgeType.WOOD.getConstructionCost() > 0);
        assertTrue(BridgeType.STONE.getConstructionCost() > 0);
        assertTrue(BridgeType.STEEL.getConstructionCost() > 0);
    }

    @Test
    void allBridgeTypesHavePositiveSpeedMultiplier() {
        assertTrue(BridgeType.WOOD.getSpeedMultiplier() > 0);
        assertTrue(BridgeType.STONE.getSpeedMultiplier() > 0);
        assertTrue(BridgeType.STEEL.getSpeedMultiplier() > 0);
    }

    @Test
    void allBridgeTypesHavePositiveMaxDistance() {
        assertTrue(BridgeType.WOOD.getMaxBridgeDistance() > 0);
        assertTrue(BridgeType.STONE.getMaxBridgeDistance() > 0);
        assertTrue(BridgeType.STEEL.getMaxBridgeDistance() > 0);
    }

    @Test
    void allBridgeTypesHaveNonNullDisplayName() {
        assertNotNull(BridgeType.WOOD.getDisplayName());
        assertNotNull(BridgeType.STONE.getDisplayName());
        assertNotNull(BridgeType.STEEL.getDisplayName());
    }

    @Test
    void allBridgeTypesHaveNonEmptyDisplayName() {
        assertFalse(BridgeType.WOOD.getDisplayName().isEmpty());
        assertFalse(BridgeType.STONE.getDisplayName().isEmpty());
        assertFalse(BridgeType.STEEL.getDisplayName().isEmpty());
    }

    @Test
    void allBridgeTypesHaveSameConstructionModifier() {
        assertEquals(2.0, BridgeType.WOOD.getConstructionModifier());
        assertEquals(2.0, BridgeType.STONE.getConstructionModifier());
        assertEquals(2.0, BridgeType.STEEL.getConstructionModifier());
    }

    // =========================================================================
    // Cost-to-Range Trade-off Tests
    // =========================================================================

    @Test
    void expensiveBridgesHaveLongerRange() {
        // Steel is most expensive and has longest range
        assertTrue(BridgeType.STEEL.getConstructionCost() > BridgeType.WOOD.getConstructionCost());
        assertTrue(BridgeType.STEEL.getMaxBridgeDistance() > BridgeType.WOOD.getMaxBridgeDistance());

        // Stone is more expensive than wood and has more range
        assertTrue(BridgeType.STONE.getConstructionCost() > BridgeType.WOOD.getConstructionCost());
        assertTrue(BridgeType.STONE.getMaxBridgeDistance() > BridgeType.WOOD.getMaxBridgeDistance());
    }

    // =========================================================================
    // Cost-to-Speed Trade-off Tests
    // =========================================================================

    @Test
    void expensiveBridgesAreFaster() {
        // Steel is most expensive and fastest
        assertTrue(BridgeType.STEEL.getConstructionCost() > BridgeType.WOOD.getConstructionCost());
        assertTrue(BridgeType.STEEL.getSpeedMultiplier() > BridgeType.WOOD.getSpeedMultiplier());

        // Stone is more expensive than wood and faster
        assertTrue(BridgeType.STONE.getConstructionCost() > BridgeType.WOOD.getConstructionCost());
        assertTrue(BridgeType.STONE.getSpeedMultiplier() > BridgeType.WOOD.getSpeedMultiplier());
    }

    // =========================================================================
    // Enum Enumeration Tests
    // =========================================================================

    @Test
    void canIterateOverAllBridgeTypes() {
        int count = 0;
        for (BridgeType type : BridgeType.values()) {
            assertNotNull(type);
            count++;
        }
        assertEquals(3, count, "Should be able to iterate over 3 bridge types");
    }
}
