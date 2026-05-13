package com.transporttycoon.model.road;

/**
 * Represents different types of bridges with varying costs, speeds, and construction ranges.
 *
 * <p>Players can choose different bridge types based on budget and performance requirements:
 * <ul>
 *   <li>WOOD - Budget option, slower, limited range</li>
 *   <li>STONE - Balanced option, normal speed, medium range</li>
 *   <li>STEEL - Premium option, faster, longest range</li>
 * </ul>
 *
 * <p>Each bridge type has:
 * <ul>
 *   <li>Display name for UI</li>
 *   <li>Base cost (fixed component of bridge cost)</li>
 *   <li>Cost per tile (variable component based on span length)</li>
 *   <li>Speed multiplier (affects vehicle crossing speed)</li>
 *   <li>Max bridge distance (maximum consecutive tiles)</li>
 * </ul>
 *
 * <p>Full cost calculation:
 * <ul>
 *   <li>fullCost = baseCost + (costPerTile * spanLength)</li>
 * </ul>
 *
 * @author Team
 * @since Milestone 4
 */
public enum BridgeType {
    // Wooden bridges - budget option
    WOOD("Wooden Bridge", 500.0, 150.0, 0.9, 3),

    // Stone bridges - balanced option
    STONE("Stone Bridge", 1000.0, 300.0, 1.0, 5),

    // Steel bridges - premium option
    STEEL("Steel Bridge", 2000.0, 500.0, 1.1, 10);

    private final String displayName;
    private final double baseCost;
    private final double costPerTile;
    private final double speedMultiplier;
    private final int maxBridgeDistance;

    BridgeType(String displayName, double baseCost, double costPerTile, double speedMultiplier, int maxBridgeDistance) {
        this.displayName = displayName;
        this.baseCost = baseCost;
        this.costPerTile = costPerTile;
        this.speedMultiplier = speedMultiplier;
        this.maxBridgeDistance = maxBridgeDistance;
    }

    /**
     * Get the display name of this bridge type.
     * Examples: "Wooden Bridge", "Stone Bridge", "Steel Bridge"
     *
     * @return the display name
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Get the base construction cost for this bridge type.
     *
     * <p>This is the fixed component of the bridge cost (before considering span length).</p>
     *
     * @return base cost in coins
     */
    public double getBaseCost() {
        return baseCost;
    }

    /**
     * Get the per-tile cost for this bridge type.
     *
     * <p>This cost is multiplied by the span length to get the variable component of the total cost.</p>
     *
     * @return cost per tile in coins
     */
    public double getCostPerTile() {
        return costPerTile;
    }

    /**
     * Calculate the full construction cost for a bridge of this type with the given span length.
     *
     * <p>Formula: fullCost = baseCost + (costPerTile * spanLength)</p>
     *
     * @param spanLength the number of tiles the bridge spans
     * @return total construction cost for the bridge
     * @throws IllegalArgumentException if spanLength is not supported by this bridge type
     */
    public double calculateBuildCost(int spanLength) {
        if (!canSpan(spanLength)) {
            throw new IllegalArgumentException(
                    "Bridge type " + this + " cannot span " + spanLength + " tiles (max: " + maxBridgeDistance + ")");
        }
        return baseCost + (costPerTile * spanLength);
    }

    /**
     * Check if this bridge type can span the given distance.
     *
     * @param spanLength the span length in tiles
     * @return {@code true} if {@code spanLength <= maxBridgeDistance}, {@code false} otherwise
     */
    public boolean canSpan(int spanLength) {
        return spanLength > 0 && spanLength <= maxBridgeDistance;
    }

    /**
     * Get the speed multiplier for vehicles crossing this bridge type.
     *
     * <p>Examples:
     * <ul>
     *   <li>0.9 - vehicles 10% slower (wooden, more fragile)</li>
     *   <li>1.0 - normal speed (stone, stable)</li>
     *   <li>1.1 - vehicles 10% faster (steel, engineered for speed)</li>
     * </ul>
     *
     * @return speed multiplier (1.0 = normal)
     */
    public double getSpeedMultiplier() {
        return speedMultiplier;
    }

    /**
     * Get the maximum number of consecutive bridge tiles this type can span.
     *
     * <p>Examples:
     * <ul>
     *   <li>3 - wooden bridges can be at most 3 tiles long</li>
     *   <li>5 - stone bridges can be at most 5 tiles long</li>
     *   <li>10 - steel bridges can span up to 10 tiles</li>
     * </ul>
     *
     * @return maximum bridge distance in tiles
     */
    public int getMaxBridgeDistance() {
        return maxBridgeDistance;
    }

    /**
     * Get the next upgrade tier for this bridge type.
     *
     * <p>Progression: WOOD → STONE → STEEL. STEEL cannot be upgraded further.</p>
     *
     * @return the next bridge type, or null if already at the highest tier (STEEL)
     */
    public BridgeType nextUpgrade() {
        return switch (this) {
            case WOOD -> STONE;
            case STONE -> STEEL;
            case STEEL -> null;
        };
    }

    /**
     * @deprecated Use {@link #calculateBuildCost(int)} instead with actual span length.
     * Get the construction cost multiplier for bridges (always 2.0x).
     *
     * @return construction cost multiplier (always 2.0)
     */
    @Deprecated(since = "4.0", forRemoval = false)
    public double getConstructionModifier() {
        return 2.0;
    }

    /**
     * @deprecated Use {@link #calculateBuildCost(int)} instead with actual span length.
     * Calculate the actual construction cost for this bridge type.
     *
     * <p>This method assumes a span length of 1 tile and is kept for backward compatibility.</p>
     *
     * @return construction cost for a 1-tile bridge
     */
    @Deprecated(since = "4.0", forRemoval = false)
    public double getConstructionCost() {
        return calculateBuildCost(1); // Assume 1-tile span for backward compatibility
    }

    /**
     * Get all available bridge types.
     *
     * @return array of all bridge types
     */
    public static BridgeType[] getAllTypes() {
        return values();
    }

    /**
     * Get the cheapest bridge type.
     *
     * @return WOOD (most affordable option)
     */
    public static BridgeType getCheapest() {
        return WOOD;
    }

    /**
     * Get the fastest bridge type.
     *
     * @return STEEL (highest speed multiplier)
     */
    public static BridgeType getFastest() {
        return STEEL;
    }

    /**
     * Get the bridge type with the longest range.
     *
     * @return STEEL (maximum bridge distance)
     */
    public static BridgeType getLongestRange() {
        return STEEL;
    }
}
