package com.transporttycoon.model.facility;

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
