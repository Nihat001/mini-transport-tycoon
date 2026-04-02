package com.transporttycoon.model.facility;

import com.transporttycoon.model.goods.GoodsType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Represents a city on the game map with a multi-tile footprint.
 * 
 * <p>Cities occupy a rectangular area on the map and cannot overlap with other cities
 * or water tiles. Each city has specific placement rules enforced during generation.</p>
 * 
 * @author Kanan
 */
public class City {
    private final int startX;
    private final int startY;
    private final int width;
    private final int height;
    private final String name;
    private final EnumMap<GoodsType, Integer> demandProfile;

    /**
     * Creates a city at the given coordinates with specified dimensions.
     *
     * @param startX the leftmost x-coordinate of the city footprint
     * @param startY the topmost y-coordinate of the city footprint
     * @param width the width of the city in tiles
     * @param height the height of the city in tiles
     * @param name the name of the city
     * @throws IllegalArgumentException if dimensions are not positive or name is empty
     */
    public City(int startX, int startY, int width, int height, String name) {
        if (width <= 0) {
            throw new IllegalArgumentException("Width must be positive");
        }
        if (height <= 0) {
            throw new IllegalArgumentException("Height must be positive");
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
    }

    private EnumMap<GoodsType, Integer> createDefaultDemandProfile() {
        EnumMap<GoodsType, Integer> profile = new EnumMap<>(GoodsType.class);
        profile.put(GoodsType.PASSENGERS, 120);
        profile.put(GoodsType.FOOD, 60);
        profile.put(GoodsType.STEEL, 25);
        return profile;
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
        if (goodsType == null) {
            throw new IllegalArgumentException("Goods type cannot be null");
        }
        if (amount < 0) {
            throw new IllegalArgumentException("Demand cannot be negative");
        }
        demandProfile.put(goodsType, amount);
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

    @Override
    public String toString() {
        return name + " (" + width + "x" + height + " at " + startX + "," + startY + ")";
    }
}
