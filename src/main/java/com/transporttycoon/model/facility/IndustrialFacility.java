package com.transporttycoon.model.facility;

import com.transporttycoon.model.goods.GoodsType;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Represents a multi-tile industrial facility that produces and/or consumes goods.
 */
public class IndustrialFacility {
    private final int startX;
    private final int startY;
    private final int width;
    private final int height;
    private final String name;
    private final EnumSet<GoodsType> producedGoods;
    private final EnumSet<GoodsType> consumedGoods;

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

    public boolean contains(int x, int y) {
        return x >= startX && x < getEndX() && y >= startY && y < getEndY();
    }

    public boolean overlaps(IndustrialFacility other) {
        return !(getEndX() <= other.startX || startX >= other.getEndX()
                || getEndY() <= other.startY || startY >= other.getEndY());
    }
}
