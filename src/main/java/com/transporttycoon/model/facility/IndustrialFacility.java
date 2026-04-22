package com.transporttycoon.model.facility;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import com.transporttycoon.model.goods.GoodsType;

/**
 * Represents a multi-tile industrial facility that produces and/or consumes goods.
 */
public class IndustrialFacility {
    public static final int MIN_FACILITY_WIDTH = 2;
    public static final int MIN_FACILITY_HEIGHT = 2;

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
    private final EnumMap<GoodsType, Integer> consumedGoodsInventory;
    private final EnumMap<GoodsType, Double> consumptionRatePerSecond;
    private final EnumMap<GoodsType, Double> consumptionCarry;
    private final EnumMap<GoodsType, Integer> totalConsumedGoods;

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
        if (width < MIN_FACILITY_WIDTH) {
            throw new IllegalArgumentException("Facility width must be at least "
                    + MIN_FACILITY_WIDTH + " tiles");
        }
        if (height < MIN_FACILITY_HEIGHT) {
            throw new IllegalArgumentException("Facility height must be at least "
                    + MIN_FACILITY_HEIGHT + " tiles");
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
        this.consumedGoodsInventory = new EnumMap<>(GoodsType.class);
        this.consumptionRatePerSecond = new EnumMap<>(GoodsType.class);
        this.consumptionCarry = new EnumMap<>(GoodsType.class);
        this.totalConsumedGoods = new EnumMap<>(GoodsType.class);

        validateIndustrialGoodsOnly(this.producedGoods, "Produced");
        validateIndustrialGoodsOnly(this.consumedGoods, "Consumed");
        initializeProductionRules();
        initializeConsumptionRules();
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
            case CONSUMER_GOODS -> 1.4;
            case FOOD -> 1.6;
            case PASSENGERS -> 0.0;
        };
    }

    private void initializeConsumptionRules() {
        for (GoodsType goodsType : consumedGoods) {
            consumedGoodsInventory.put(goodsType, 0);
            consumptionCarry.put(goodsType, 0.0);
            consumptionRatePerSecond.put(goodsType, defaultConsumptionRate(goodsType));
            totalConsumedGoods.put(goodsType, 0);
        }
    }

    private double defaultConsumptionRate(GoodsType goodsType) {
        return switch (goodsType) {
            case COAL -> 1.5;
            case STEEL -> 0.8;
            case CONSUMER_GOODS -> 0.8;
            case FOOD -> 1.0;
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
     * Returns configured consumption rate per second for a consumed goods type.
     */
    public double getConsumptionRatePerSecond(GoodsType goodsType) {
        validateConsumedGoods(goodsType);
        return consumptionRatePerSecond.get(goodsType);
    }

    /**
     * Sets consumption rate per second for a consumed goods type.
     */
    public void setConsumptionRatePerSecond(GoodsType goodsType, double rate) {
        validateConsumedGoods(goodsType);
        if (rate < 0.0) {
            throw new IllegalArgumentException("Consumption rate cannot be negative");
        }
        consumptionRatePerSecond.put(goodsType, rate);
    }

    /**
     * Adds input goods for future consumption.
     *
     * @param goodsType consumed goods type to add
     * @param amount amount to add
     * @return accepted amount (may be less due to storage cap)
     */
    public int supplyConsumedGoods(GoodsType goodsType, int amount) {
        validateConsumedGoods(goodsType);
        if (amount < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        int current = consumedGoodsInventory.get(goodsType);
        int accepted = Math.min(amount, maxStoredUnitsPerGood - current);
        consumedGoodsInventory.put(goodsType, current + accepted);
        return accepted;
    }

    /**
     * Returns currently stored amount for a consumed goods type.
     */
    public int getConsumedInventoryAmount(GoodsType goodsType) {
        validateConsumedGoods(goodsType);
        return consumedGoodsInventory.get(goodsType);
    }

    /**
     * Returns cumulative amount consumed for the given goods type.
     */
    public int getTotalConsumedAmount(GoodsType goodsType) {
        validateConsumedGoods(goodsType);
        return totalConsumedGoods.get(goodsType);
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
     * Consumes input goods according to configured rates.
     *
     * @param deltaSeconds elapsed simulation time in seconds
     */
    public void applyConsumption(double deltaSeconds) {
        consumeInputGoods(deltaSeconds);
    }

    private int consumeInputGoods(double deltaSeconds) {
        if (deltaSeconds <= 0.0 || consumedGoods.isEmpty()) {
            return 0;
        }

        int totalConsumedThisTick = 0;
        for (GoodsType goodsType : consumedGoods) {
            double requested = consumptionRatePerSecond.get(goodsType) * deltaSeconds + consumptionCarry.get(goodsType);
            int wholeUnitsRequested = (int) Math.floor(requested);
            consumptionCarry.put(goodsType, requested - wholeUnitsRequested);

            if (wholeUnitsRequested <= 0) {
                continue;
            }

            int currentInventory = consumedGoodsInventory.get(goodsType);
            int consumed = Math.min(currentInventory, wholeUnitsRequested);
            if (consumed <= 0) {
                continue;
            }

            consumedGoodsInventory.put(goodsType, currentInventory - consumed);
            totalConsumedGoods.put(goodsType, totalConsumedGoods.get(goodsType) + consumed);
            totalConsumedThisTick += consumed;
        }
        return totalConsumedThisTick;
    }

    /**
     * Applies one facility simulation tick.
     *
     * <p>The default order is consumption first, then production.</p>
     *
     * @param deltaSeconds elapsed simulation time in seconds
     */
    public void applyFacilityTick(double deltaSeconds) {
        if (deltaSeconds <= 0.0) {
            return;
        }
        if (consumedGoods.isEmpty()) {
            applyProduction(deltaSeconds);
            return;
        }
        int consumed = consumeInputGoods(deltaSeconds);
        if (consumed > 0) {
            applyProduction(deltaSeconds);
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

    /**
     * Restores produced goods inventory for persistence restore.
     */
    public void setStoredAmount(GoodsType goodsType, int amount) {
        validateProducedGoods(goodsType);
        if (amount < 0 || amount > maxStoredUnitsPerGood) {
            throw new IllegalArgumentException("Stored amount must be between 0 and " + maxStoredUnitsPerGood);
        }
        storedGoods.put(goodsType, amount);
    }

    /**
     * Restores consumed goods inventory for persistence restore.
     */
    public void setConsumedInventoryAmount(GoodsType goodsType, int amount) {
        validateConsumedGoods(goodsType);
        if (amount < 0 || amount > maxStoredUnitsPerGood) {
            throw new IllegalArgumentException("Consumed inventory must be between 0 and " + maxStoredUnitsPerGood);
        }
        consumedGoodsInventory.put(goodsType, amount);
    }

    private void validateProducedGoods(GoodsType goodsType) {
        if (goodsType == null) {
            throw new IllegalArgumentException("Goods type cannot be null");
        }
        if (!producedGoods.contains(goodsType)) {
            throw new IllegalArgumentException("Goods type is not produced by this facility: " + goodsType);
        }
    }

    private void validateConsumedGoods(GoodsType goodsType) {
        if (goodsType == null) {
            throw new IllegalArgumentException("Goods type cannot be null");
        }
        if (!consumedGoods.contains(goodsType)) {
            throw new IllegalArgumentException("Goods type is not consumed by this facility: " + goodsType);
        }
    }

    public boolean contains(int x, int y) {
        return x >= startX && x < getEndX() && y >= startY && y < getEndY();
    }

    public boolean overlaps(IndustrialFacility other) {
        return !(getEndX() <= other.startX || startX >= other.getEndX()
                || getEndY() <= other.startY || startY >= other.getEndY());
    }

    /**
     * Checks if this facility overlaps with a city.
     *
     * @param city the city to check
     * @return true if this facility overlaps with the city, false otherwise
     */
    public boolean overlaps(City city) {
        return !(getEndX() <= city.getStartX() || startX >= city.getEndX() ||
                getEndY() <= city.getStartY() || startY >= city.getEndY());
    }
}
