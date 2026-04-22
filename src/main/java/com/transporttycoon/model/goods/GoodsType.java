package com.transporttycoon.model.goods;

import java.util.Arrays;
import java.util.List;

/**
 * Defines transportable goods in the simulation.
 *
 * <p>Milestone 3 requires passenger transport plus industrial goods.
 * This model is intentionally simple so later demand/production issues can
 * build directly on top of it.</p>
 */
public enum GoodsType {
    PASSENGERS("Passengers", false, 1.0),
    COAL("Coal", true, 0.9),
    STEEL("Steel", true, 1.6),
    CONSUMER_GOODS("Consumer Goods", true, 1.4),
    FOOD("Food", true, 1.2);

    private final String displayName;
    private final boolean industrial;
    private final double baseUnitValue;

    GoodsType(String displayName, boolean industrial, double baseUnitValue) {
        this.displayName = displayName;
        this.industrial = industrial;
        this.baseUnitValue = baseUnitValue;
    }

    /**
     * Human-readable name shown in UI and logs.
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * True for industrial goods, false for passengers.
     */
    public boolean isIndustrial() {
        return industrial;
    }

    /**
     * Baseline value multiplier for economy calculations.
     */
    public double getBaseUnitValue() {
        return baseUnitValue;
    }

    /**
     * Returns all industrial (non-passenger) goods.
     */
    public static List<GoodsType> industrialGoods() {
        return Arrays.stream(values())
                .filter(GoodsType::isIndustrial)
                .toList();
    }
}
