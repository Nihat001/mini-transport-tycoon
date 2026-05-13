package com.transporttycoon.ui;

/**
 * Utility for projecting logical tile coordinates into a 2.5D isometric screen space.
 *
 * <p>This helper keeps projection formulas in one place so rendering code can stay
 * readable and detached from gameplay logic.</p>
 */
public class IsometricProjection {
    private final double tileWidth;
    private final double tileHeight;
    private final double tileElevation;
    private final double halfTileWidth;
    private final double halfTileHeight;

    /**
     * Creates a projection helper.
     *
     * @param tileWidth width of one tile top face in pixels
     * @param tileHeight height of one tile top face in pixels
     * @param tileElevation vertical side height in pixels
     */
    public IsometricProjection(double tileWidth, double tileHeight, double tileElevation) {
        if (tileWidth <= 0.0 || tileHeight <= 0.0 || tileElevation < 0.0) {
            throw new IllegalArgumentException("Projection dimensions must be positive (elevation can be zero)");
        }

        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
        this.tileElevation = tileElevation;
        this.halfTileWidth = tileWidth / 2.0;
        this.halfTileHeight = tileHeight / 2.0;
    }

    /**
     * Converts logical tile coordinates to screen-center coordinates.
     */
    public ScreenPoint tileToScreen(double tileX, double tileY, double originX, double originY) {
        double screenX = (tileX - tileY) * halfTileWidth + originX;
        double screenY = (tileX + tileY) * halfTileHeight + originY;
        return new ScreenPoint(screenX, screenY);
    }

    /**
     * Converts screen coordinates back into continuous logical tile coordinates.
     */
    public ScreenPoint screenToTile(double screenX, double screenY, double originX, double originY) {
        double a = (screenX - originX) / halfTileWidth;
        double b = (screenY - originY) / halfTileHeight;

        double tileX = (a + b) / 2.0;
        double tileY = (b - a) / 2.0;
        return new ScreenPoint(tileX, tileY);
    }

    /**
     * Returns normalized distance from a point to a tile diamond center.
     * Values {@code <= 1} are inside the top diamond.
     */
    public double normalizedDiamondDistance(double screenX, double screenY, double tileCenterX, double tileCenterY) {
        return (Math.abs(screenX - tileCenterX) / halfTileWidth)
                + (Math.abs(screenY - tileCenterY) / halfTileHeight);
    }

    /**
     * Returns top-face diamond points for a tile centered at (centerX, centerY).
     */
    public double[] createDiamond(double centerX, double centerY) {
        return new double[] {
                centerX, centerY - halfTileHeight,
                centerX + halfTileWidth, centerY,
                centerX, centerY + halfTileHeight,
                centerX - halfTileWidth, centerY
        };
    }

    /**
     * Returns inset top-face diamond points (0.0 = full tile, 0.5 = much smaller).
     */
    public double[] createInsetDiamond(double centerX, double centerY, double insetRatio) {
        double clampedInset = Math.max(0.0, Math.min(0.9, insetRatio));
        double insetHalfWidth = halfTileWidth * (1.0 - clampedInset);
        double insetHalfHeight = halfTileHeight * (1.0 - clampedInset);

        return new double[] {
                centerX, centerY - insetHalfHeight,
                centerX + insetHalfWidth, centerY,
                centerX, centerY + insetHalfHeight,
                centerX - insetHalfWidth, centerY
        };
    }

    /**
     * Returns the west-facing side polygon points of the tile block.
     */
    public double[] createWestFace(double centerX, double centerY) {
        return new double[] {
                centerX - halfTileWidth, centerY,
                centerX, centerY + halfTileHeight,
                centerX, centerY + halfTileHeight + tileElevation,
                centerX - halfTileWidth, centerY + tileElevation
        };
    }

    /**
     * Returns the east-facing side polygon points of the tile block.
     */
    public double[] createEastFace(double centerX, double centerY) {
        return new double[] {
                centerX + halfTileWidth, centerY,
                centerX, centerY + halfTileHeight,
                centerX, centerY + halfTileHeight + tileElevation,
                centerX + halfTileWidth, centerY + tileElevation
        };
    }

    public double getTileWidth() {
        return tileWidth;
    }

    public double getTileHeight() {
        return tileHeight;
    }

    public double getTileElevation() {
        return tileElevation;
    }

    public double getHalfTileWidth() {
        return halfTileWidth;
    }

    public double getHalfTileHeight() {
        return halfTileHeight;
    }

    /**
     * Immutable screen coordinate pair.
     */
    public record ScreenPoint(double x, double y) {
    }
}
