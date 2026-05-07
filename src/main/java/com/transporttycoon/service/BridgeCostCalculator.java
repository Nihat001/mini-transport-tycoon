package com.transporttycoon.service;

import com.transporttycoon.model.road.BridgeType;

/**
 * Calculates construction and upgrade costs for bridges based on type and span length.
 *
 * <p>This service implements span-aware cost calculation using the formula:
 * <pre>
 *   fullCost(type, spanLength) = type.baseCost + (type.costPerTile * spanLength)
 *   upgradeCost = fullCost(targetType, spanLength) - fullCost(currentType, spanLength)
 * </pre>
 *
 * <p>The cost calculation takes into account both the fixed base cost and the variable
 * per-tile cost, ensuring that longer bridges cost more and different types have
 * appropriate economic trade-offs.
 *
 * @author Team
 * @since Milestone 4
 */
public class BridgeCostCalculator {
    /**
     * Calculate the full construction cost for a bridge of the given type and span length.
     *
     * <p>Formula: fullCost = baseCost + (costPerTile * spanLength)
     *
     * @param bridgeType the type of bridge
     * @param spanLength the span length in tiles
     * @return the total construction cost
     * @throws IllegalArgumentException if the bridge type cannot span the given length
     * @throws IllegalArgumentException if spanLength is less than 1
     */
    public static double calculateBuildCost(BridgeType bridgeType, int spanLength) {
        if (spanLength < 1) {
            throw new IllegalArgumentException("spanLength must be >= 1");
        }
        return bridgeType.calculateBuildCost(spanLength);
    }

    /**
     * Calculate the cost to upgrade a bridge from one type to another.
     *
     * <p>The upgrade cost is the difference between the full cost of the target type
     * and the full cost of the current type, both calculated for the same span length.
     * This ensures that upgrades maintain the same bridge span.</p>
     *
     * <p>Formula: upgradeCost = fullCost(targetType, spanLength) - fullCost(currentType, spanLength)
     *
     * @param currentType the current bridge type
     * @param targetType the target bridge type to upgrade to
     * @param spanLength the span length in tiles
     * @return the upgrade cost (positive if upgrading, 0 if same type, negative if downgrading)
     * @throws IllegalArgumentException if targetType cannot span the given length
     * @throws IllegalArgumentException if spanLength is less than 1
     * @throws IllegalArgumentException if targetType is null
     * @throws IllegalArgumentException if currentType is null
     */
    public static double calculateUpgradeCost(BridgeType currentType, BridgeType targetType, int spanLength) {
        if (currentType == null) {
            throw new IllegalArgumentException("currentType cannot be null");
        }
        if (targetType == null) {
            throw new IllegalArgumentException("targetType cannot be null");
        }
        if (spanLength < 1) {
            throw new IllegalArgumentException("spanLength must be >= 1");
        }

        // Validate that target type can support the span
        if (!targetType.canSpan(spanLength)) {
            throw new IllegalArgumentException(
                    "Bridge type " + targetType + " cannot span " + spanLength + " tiles (max: " + targetType.getMaxBridgeDistance() + ")");
        }

        double currentCost = calculateBuildCost(currentType, spanLength);
        double targetCost = calculateBuildCost(targetType, spanLength);

        return targetCost - currentCost;
    }

    /**
     * Check if a bridge can be upgraded from its current type.
     *
     * <p>A bridge can be upgraded if its current type has a next upgrade tier available.</p>
     *
     * @param currentType the current bridge type
     * @return true if the bridge can be upgraded, false otherwise (e.g., already at STEEL)
     */
    public static boolean canUpgrade(BridgeType currentType) {
        return currentType.nextUpgrade() != null;
    }

    /**
     * Get the next upgrade type for a bridge.
     *
     * <p>Progression: WOOD → STONE → STEEL. STEEL cannot be upgraded further.</p>
     *
     * @param currentType the current bridge type
     * @return the next upgrade type, or null if already at the highest tier
     */
    public static BridgeType getNextUpgradeType(BridgeType currentType) {
        return currentType.nextUpgrade();
    }
}
