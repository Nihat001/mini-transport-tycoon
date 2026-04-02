package com.transporttycoon.model.facility;

import com.transporttycoon.model.goods.GoodsType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Represents a multi-tile industrial facility that produces and/or consumes goods.
 */
public class IndustrialFacility {
    private static final int DEFAULT_MAX_STORED_UNITS_PER_GOOD = 500;

    private final int startX;
    private final int startY;
    private final int width;
    private final int height;
    private final String name;
    private final EnumSet<GoodsType> producedGoods;
    private final EnumSet<GoodsType> consumedGoods;
    private final int maxStoredUnitsPerGood;
    private final EnumMap<GoodsType, Integer> storedGoods;
    private final EnumMap<GoodsType, Double> productionRatePerSecond;
    private final EnumMap<GoodsType, Double> productionCarry;

    /**
     * Creates an industrial facility with footprint and goods profile.
     */
    public IndustrialFacility(
            int startX,
            int startY,
            int width,
            int height,
            String name,
            Set<GoodsType> producedGoods,
            Set<GoodsType> consumedGoods
    ) {
        if (width <= 0) {
            throw new IllegalArgumentException("Width must be positive");
        }
        if (height <= 0) {
            throw new IllegalArgumentException("Height must be positive");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Facility name cannot be empty");
        }
        if (producedGoods == null || consumedGoods == null) {
            throw new IllegalArgumentException("Goods sets cannot be null");
        }

        this.startX = startX;
        this.startY = startY;
        this.width = width;
        this.height = height;
        this.name = name;
        this.producedGoods = producedGoods.isEmpty() ? EnumSet.noneOf(GoodsType.class) : EnumSet.copyOf(producedGoods);
        this.consumedGoods = consumedGoods.isEmpty() ? EnumSet.noneOf(GoodsType.class) : EnumSet.copyOf(consumedGoods);
        this.maxStoredUnitsPerGood = DEFAULT_MAX_STORED_UNITS_PER_GOOD;
        this.storedGoods = new EnumMap<>(GoodsType.class);
        this.productionRatePerSecond = new EnumMap<>(GoodsType.class);
        this.productionCarry = new EnumMap<>(GoodsType.class);

        validateIndustrialGoodsOnly(this.producedGoods, "Produced");
        validateIndustrialGoodsOnly(this.consumedGoods, "Consumed");
        initializeProductionRules();
    }

    private void validateIndustrialGoodsOnly(Set<GoodsType> goods, String label) {
        for (GoodsType type : goods) {
            if (type == GoodsType.PASSENGERS) {
                throw new IllegalArgumentException(label + " goods cannot include PASSENGERS in IndustrialFacility");
            }
        }
    }

    private void initializeProductionRules() {
        for (GoodsType goodsType : producedGoods) {
            storedGoods.put(goodsType, 0);
            productionCarry.put(goodsType, 0.0);
            productionRatePerSecond.put(goodsType, defaultProductionRate(goodsType));
        }
    }

    private double defaultProductionRate(GoodsType goodsType) {
        return switch (goodsType) {
            case COAL -> 2.0;
            case STEEL -> 1.2;
            case FOOD -> 1.6;
            case PASSENGERS -> 0.0;
        };
    }

    public int getStartX() {
        return startX;
    }

    public int getStartY() {
        return startY;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getEndX() {
        return startX + width;
    }

    public int getEndY() {
        return startY + height;
    }

    public String getName() {
        return name;
    }

    public Set<GoodsType> getProducedGoods() {
        return Collections.unmodifiableSet(producedGoods);
    }

    public Set<GoodsType> getConsumedGoods() {
        return Collections.unmodifiableSet(consumedGoods);
    }

    /**
     * Returns configured production rate per second for a produced goods type.
     */
    public double getProductionRatePerSecond(GoodsType goodsType) {
        validateProducedGoods(goodsType);
        return productionRatePerSecond.get(goodsType);
    }

    /**
     * Sets production rate per second for a produced goods type.
     */
    public void setProductionRatePerSecond(GoodsType goodsType, double rate) {
        validateProducedGoods(goodsType);
        if (rate < 0.0) {
            throw new IllegalArgumentException("Production rate cannot be negative");
        }
        productionRatePerSecond.put(goodsType, rate);
    }

    /**
     * Returns current stored amount of a goods type.
     */
    public int getStoredAmount(GoodsType goodsType) {
        if (goodsType == null) {
            throw new IllegalArgumentException("Goods type cannot be null");
        }
        return storedGoods.getOrDefault(goodsType, 0);
    }

    /**
     * Returns immutable snapshot of produced goods inventory.
     */
    public Map<GoodsType, Integer> getStoredGoodsSnapshot() {
        return Collections.unmodifiableMap(storedGoods);
    }

    /**
     * Produces goods according to configured rates.
     *
     * @param deltaSeconds elapsed simulation time
     */
    public void applyProduction(double deltaSeconds) {
        if (deltaSeconds <= 0.0 || producedGoods.isEmpty()) {
            return;
        }

        for (GoodsType goodsType : producedGoods) {
            double produced = productionRatePerSecond.get(goodsType) * deltaSeconds + productionCarry.get(goodsType);
            int wholeUnits = (int) Math.floor(produced);
            productionCarry.put(goodsType, produced - wholeUnits);

            if (wholeUnits <= 0) {
                continue;
            }

            int current = storedGoods.get(goodsType);
            int next = Math.min(maxStoredUnitsPerGood, current + wholeUnits);
            storedGoods.put(goodsType, next);
        }
    }

    /**
     * Removes up to {@code amount} units of produced goods from storage.
     *
     * @return actual removed units
     */
    public int takeProducedGoods(GoodsType goodsType, int amount) {
        validateProducedGoods(goodsType);
        if (amount < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        int current = storedGoods.get(goodsType);
        int removed = Math.min(current, amount);
        storedGoods.put(goodsType, current - removed);
        return removed;
    }

    private void validateProducedGoods(GoodsType goodsType) {
        if (goodsType == null) {
            throw new IllegalArgumentException("Goods type cannot be null");
        }
        if (!producedGoods.contains(goodsType)) {
            throw new IllegalArgumentException("Goods type is not produced by this facility: " + goodsType);
        }
    }

    public boolean contains(int x, int y) {
        return x >= startX && x < getEndX() && y >= startY && y < getEndY();
    }

    public boolean overlaps(IndustrialFacility other) {
        return !(getEndX() <= other.startX || startX >= other.getEndX()
                || getEndY() <= other.startY || startY >= other.getEndY());
    }
}
