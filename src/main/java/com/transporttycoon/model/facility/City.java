package com.transporttycoon.model.facility;

import com.transporttycoon.model.goods.GoodsType;

import java.util.Collections;
import java.util.EnumSet;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Represents a city on the game map with a multi-tile footprint.
 * 
 * <p>Cities occupy a rectangular area on the map and cannot overlap with other cities
 * or water tiles. Each city has specific placement rules enforced during generation.</p>
 * 
 * @author Kanan
 */
public class City {
    public static final int MIN_CITY_WIDTH = 3;
    public static final int MIN_CITY_HEIGHT = 3;

    private static final Set<GoodsType> SUPPORTED_DEMAND_GOODS =
            EnumSet.of(GoodsType.PASSENGERS, GoodsType.FOOD, GoodsType.STEEL, GoodsType.CONSUMER_GOODS);

    private final int startX;
    private final int startY;
    private final int width;
    private final int height;
    private final String name;
    private final EnumMap<GoodsType, Integer> demandProfile;
    private final EnumMap<GoodsType, Integer> maxDemandProfile;
    private final EnumMap<GoodsType, Double> demandIncreaseRatePerSecond;
    private final EnumMap<GoodsType, Double> demandIncreaseCarry;

    /**
     * Creates a city at the given coordinates with specified dimensions.
     *
     * @param startX the leftmost x-coordinate of the city footprint
     * @param startY the topmost y-coordinate of the city footprint
     * @param width the width of the city in tiles
     * @param height the height of the city in tiles
     * @param name the name of the city
     * @throws IllegalArgumentException if dimensions are smaller than 3x3 or name is empty
     */
    public City(int startX, int startY, int width, int height, String name) {
        if (width < MIN_CITY_WIDTH) {
            throw new IllegalArgumentException("City width must be at least " + MIN_CITY_WIDTH + " tiles");
        }
        if (height < MIN_CITY_HEIGHT) {
            throw new IllegalArgumentException("City height must be at least " + MIN_CITY_HEIGHT + " tiles");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("City name cannot be empty");
        }
        
        this.startX = startX;
        this.startY = startY;
        this.width = width;
        this.height = height;
        this.name = name;
        this.demandProfile = createDefaultDemandProfile();
        this.maxDemandProfile = createDefaultMaxDemandProfile();
        this.demandIncreaseRatePerSecond = createDefaultDemandIncreaseRatePerSecond();
        this.demandIncreaseCarry = createInitialDemandIncreaseCarry();
    }

    private EnumMap<GoodsType, Integer> createDefaultDemandProfile() {
        EnumMap<GoodsType, Integer> profile = new EnumMap<>(GoodsType.class);
        profile.put(GoodsType.PASSENGERS, 120);
        profile.put(GoodsType.FOOD, 60);
        profile.put(GoodsType.CONSUMER_GOODS, 60);
        profile.put(GoodsType.STEEL, 25);
        return profile;
    }

    private EnumMap<GoodsType, Integer> createDefaultMaxDemandProfile() {
        EnumMap<GoodsType, Integer> profile = new EnumMap<>(GoodsType.class);
        profile.put(GoodsType.PASSENGERS, 220);
        profile.put(GoodsType.FOOD, 120);
        profile.put(GoodsType.CONSUMER_GOODS, 120);
        profile.put(GoodsType.STEEL, 60);
        return profile;
    }

    private EnumMap<GoodsType, Double> createDefaultDemandIncreaseRatePerSecond() {
        EnumMap<GoodsType, Double> rates = new EnumMap<>(GoodsType.class);
        rates.put(GoodsType.PASSENGERS, 1.5);
        rates.put(GoodsType.FOOD, 0.8);
        rates.put(GoodsType.CONSUMER_GOODS, 0.8);
        rates.put(GoodsType.STEEL, 0.4);
        return rates;
    }

    private EnumMap<GoodsType, Double> createInitialDemandIncreaseCarry() {
        EnumMap<GoodsType, Double> carry = new EnumMap<>(GoodsType.class);
        for (GoodsType goodsType : SUPPORTED_DEMAND_GOODS) {
            carry.put(goodsType, 0.0);
        }
        return carry;
    }

    /**
     * Gets the leftmost x-coordinate of the city area.
     *
     * @return the start x-coordinate
     */
    public int getStartX() {
        return startX;
    }

    /**
     * Gets the topmost y-coordinate of the city area.
     *
     * @return the start y-coordinate
     */
    public int getStartY() {
        return startY;
    }

    /**
     * Gets the rightmost x-coordinate of the city area (exclusive).
     *
     * @return the end x-coordinate (startX + width)
     */
    public int getEndX() {
        return startX + width;
    }

    /**
     * Gets the bottommost y-coordinate of the city area (exclusive).
     *
     * @return the end y-coordinate (startY + height)
     */
    public int getEndY() {
        return startY + height;
    }

    /**
     * Gets the width of the city in tiles.
     *
     * @return the width
     */
    public int getWidth() {
        return width;
    }

    /**
     * Gets the height of the city in tiles.
     *
     * @return the height
     */
    public int getHeight() {
        return height;
    }

    /**
     * Gets the name of the city.
     *
     * @return the city name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns an unmodifiable view of city demand values by goods type.
     */
    public Map<GoodsType, Integer> getDemandProfile() {
        return Collections.unmodifiableMap(demandProfile);
    }

    /**
     * Returns true when this city tracks demand for the provided goods type.
     */
    public boolean supportsDemandFor(GoodsType goodsType) {
        return goodsType != null && SUPPORTED_DEMAND_GOODS.contains(goodsType);
    }

    /**
     * Returns current demand value for the given goods type.
     *
     * @param goodsType goods type to query
     * @return demand amount, or 0 when no demand is set
     */
    public int getDemandFor(GoodsType goodsType) {
        if (goodsType == null) {
            throw new IllegalArgumentException("Goods type cannot be null");
        }
        return demandProfile.getOrDefault(goodsType, 0);
    }

    /**
     * Sets demand value for the given goods type.
     *
     * @param goodsType goods type to update
     * @param amount non-negative demand amount
     */
    public void setDemandFor(GoodsType goodsType, int amount) {
        validateSupportedDemandGoods(goodsType);
        if (amount < 0) {
            throw new IllegalArgumentException("Demand cannot be negative");
        }

        int maxDemand = maxDemandProfile.get(goodsType);
        demandProfile.put(goodsType, Math.min(amount, maxDemand));
    }

    /**
     * Delivers goods to the city and reduces outstanding demand.
     *
     * @param goodsType goods type being delivered
     * @param amount delivered units
     * @return accepted units that reduced demand
     */
    public int deliverGoods(GoodsType goodsType, int amount) {
        validateSupportedDemandGoods(goodsType);
        if (amount < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }

        int currentDemand = demandProfile.getOrDefault(goodsType, 0);
        int accepted = Math.min(currentDemand, amount);
        demandProfile.put(goodsType, currentDemand - accepted);
        return accepted;
    }

    /**
     * Regenerates city demand over time according to per-type rates.
     *
     * @param deltaSeconds elapsed simulation time in seconds
     */
    public void applyDemandTick(double deltaSeconds) {
        if (deltaSeconds <= 0.0) {
            return;
        }

        for (GoodsType goodsType : SUPPORTED_DEMAND_GOODS) {
            int currentDemand = demandProfile.getOrDefault(goodsType, 0);
            int maxDemand = maxDemandProfile.get(goodsType);
            if (currentDemand >= maxDemand) {
                continue;
            }

            double requestedIncrease = demandIncreaseRatePerSecond.get(goodsType) * deltaSeconds
                    + demandIncreaseCarry.get(goodsType);
            int wholeUnitsToAdd = (int) Math.floor(requestedIncrease);
            demandIncreaseCarry.put(goodsType, requestedIncrease - wholeUnitsToAdd);

            if (wholeUnitsToAdd <= 0) {
                continue;
            }

            demandProfile.put(goodsType, Math.min(maxDemand, currentDemand + wholeUnitsToAdd));
        }
    }

    /**
     * Returns configured demand increase rate per second for supported goods types.
     */
    public double getDemandIncreaseRatePerSecond(GoodsType goodsType) {
        validateSupportedDemandGoods(goodsType);
        return demandIncreaseRatePerSecond.get(goodsType);
    }

    /**
     * Updates demand increase rate per second for supported goods types.
     */
    public void setDemandIncreaseRatePerSecond(GoodsType goodsType, double rate) {
        validateSupportedDemandGoods(goodsType);
        if (rate < 0.0) {
            throw new IllegalArgumentException("Demand increase rate cannot be negative");
        }
        demandIncreaseRatePerSecond.put(goodsType, rate);
    }

    /**
     * Returns maximum demand cap for supported goods types.
     */
    public int getMaxDemandFor(GoodsType goodsType) {
        validateSupportedDemandGoods(goodsType);
        return maxDemandProfile.get(goodsType);
    }

    /**
     * Updates maximum demand cap for supported goods types.
     */
    public void setMaxDemandFor(GoodsType goodsType, int maxDemand) {
        validateSupportedDemandGoods(goodsType);
        if (maxDemand < 0) {
            throw new IllegalArgumentException("Max demand cannot be negative");
        }
        maxDemandProfile.put(goodsType, maxDemand);
        int currentDemand = demandProfile.getOrDefault(goodsType, 0);
        if (currentDemand > maxDemand) {
            demandProfile.put(goodsType, maxDemand);
        }
    }

    private void validateSupportedDemandGoods(GoodsType goodsType) {
        if (goodsType == null) {
            throw new IllegalArgumentException("Goods type cannot be null");
        }
        if (!SUPPORTED_DEMAND_GOODS.contains(goodsType)) {
            throw new IllegalArgumentException("City demand supports only passengers and finished goods: " + goodsType);
        }
    }

    /**
     * Checks if the given coordinates are within this city's footprint.
     *
     * @param x the x-coordinate to check
     * @param y the y-coordinate to check
     * @return true if the coordinates are within the city area, false otherwise
     */
    public boolean contains(int x, int y) {
        return x >= startX && x < getEndX() && y >= startY && y < getEndY();
    }

    /**
     * Checks if this city overlaps with another city.
     *
     * @param other the other city to check
     * @return true if this city overlaps with the other city, false otherwise
     */
    public boolean overlaps(City other) {
        return !(getEndX() <= other.startX || startX >= other.getEndX() ||
                getEndY() <= other.startY || startY >= other.getEndY());
    }

    /**
     * Checks if this city overlaps with an industrial facility.
     *
     * @param facility the facility to check
     * @return true if this city overlaps with the facility, false otherwise
     */
    public boolean overlaps(IndustrialFacility facility) {
        return !(getEndX() <= facility.getStartX() || startX >= facility.getEndX() ||
                getEndY() <= facility.getStartY() || startY >= facility.getEndY());
    }

    @Override
    public String toString() {
        return name + " (" + width + "x" + height + " at " + startX + "," + startY + ")";
    }
}
