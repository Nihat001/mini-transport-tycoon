package com.transporttycoon.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IsometricProjectionTest {

    @Test
    void tileToScreenShouldProjectLogicalCoordinates() {
        IsometricProjection projection = new IsometricProjection(64.0, 32.0, 12.0);

        IsometricProjection.ScreenPoint originPoint = projection.tileToScreen(0, 0, 100, 50);
        IsometricProjection.ScreenPoint point = projection.tileToScreen(3, 1, 100, 50);

        assertEquals(100.0, originPoint.x(), 1e-9);
        assertEquals(50.0, originPoint.y(), 1e-9);
        assertEquals(164.0, point.x(), 1e-9);
        assertEquals(114.0, point.y(), 1e-9);
    }

    @Test
    void screenToTileShouldInvertProjectedCoordinates() {
        IsometricProjection projection = new IsometricProjection(64.0, 32.0, 12.0);
        IsometricProjection.ScreenPoint screenPoint = projection.tileToScreen(3, 2, 100, 50);

        IsometricProjection.ScreenPoint tilePoint = projection.screenToTile(screenPoint.x(), screenPoint.y(), 100, 50);

        assertEquals(3.0, tilePoint.x(), 1e-9);
        assertEquals(2.0, tilePoint.y(), 1e-9);
    }

    @Test
    void normalizedDiamondDistanceShouldIdentifyTileInteriorAndEdges() {
        IsometricProjection projection = new IsometricProjection(64.0, 32.0, 12.0);

        assertEquals(0.0, projection.normalizedDiamondDistance(100, 50, 100, 50), 1e-9);
        assertEquals(1.0, projection.normalizedDiamondDistance(132, 50, 100, 50), 1e-9);
        assertEquals(1.5, projection.normalizedDiamondDistance(148, 50, 100, 50), 1e-9);
    }

    @Test
    void createDiamondShouldMatchConfiguredTileDimensions() {
        IsometricProjection projection = new IsometricProjection(64.0, 32.0, 12.0);

        double[] points = projection.createDiamond(200.0, 100.0);

        assertArrayEquals(new double[] {
                200.0, 84.0,
                232.0, 100.0,
                200.0, 116.0,
                168.0, 100.0
        }, points, 1e-9);
    }

    @Test
    void constructorShouldRejectInvalidDimensions() {
        assertThrows(IllegalArgumentException.class, () -> new IsometricProjection(0.0, 32.0, 12.0));
        assertThrows(IllegalArgumentException.class, () -> new IsometricProjection(64.0, 0.0, 12.0));
        assertThrows(IllegalArgumentException.class, () -> new IsometricProjection(64.0, 32.0, -1.0));
    }
}
