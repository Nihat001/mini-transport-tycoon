package com.transporttycoon.model.map;

import com.transporttycoon.model.tile.Tile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameMapTest {

    @Test
    void constructorShouldStoreDimensions() {
        GameMap gameMap = new GameMap(8, 5);

        assertTrue(gameMap.isInsideBounds(0, 0));
        assertFalse(gameMap.isInsideBounds(8, 0));
        assertFalse(gameMap.isInsideBounds(0, 5));
    }

    @Test
    void emptyMapShouldReturnNullForUnsetTiles() {
        GameMap gameMap = new GameMap(4, 4);

        assertNull(gameMap.getTile(1, 2));
    }

    @Test
    void setTileShouldRejectMismatchedCoordinates() {
        GameMap gameMap = new GameMap(3, 3);
        Tile tile = new TestTile(1, 1);

        assertThrows(IllegalArgumentException.class, () -> gameMap.setTile(0, 0, tile));
    }

    private static final class TestTile extends Tile {
        private TestTile(int x, int y) {
            super(x, y);
        }
    }
}