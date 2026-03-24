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

    @Test
    void canPlaceGarageAndPlaceGarage() {
        GameMap gameMap = new GameMap(3, 3);
        // initialize with plain tiles
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                gameMap.setTile(x, y, new com.transporttycoon.model.tile.PlainTile(x, y));
            }
        }

        assertTrue(gameMap.canPlaceGarage(1, 1));

        com.transporttycoon.model.Garage garage = new com.transporttycoon.model.Garage("Garage 1", 1, 1, 5);
        gameMap.placeGarage(garage);

        assertFalse(gameMap.canPlaceGarage(1, 1));
        assertTrue(gameMap.getGarages().contains(garage));
    }

    @Test
    void cannotPlaceGarageOnInvalidTile() {
        GameMap gameMap = new GameMap(2, 2);

        assertFalse(gameMap.canPlaceGarage(0, 0));
        assertThrows(IllegalArgumentException.class, () -> gameMap.placeGarage(new com.transporttycoon.model.Garage("G",0,0,5)));
    }

    @Test
    void garageCanStoreVehiclesAndEnforcesCapacity() {
        com.transporttycoon.model.Garage garage = new com.transporttycoon.model.Garage("G1", 0, 0, 1);
        assertTrue(garage.canAcceptVehicle());

        com.transporttycoon.model.vehicle.Truck truck = new com.transporttycoon.model.vehicle.Truck("T1", 0, 0);
        garage.addVehicle(truck);

        assertFalse(garage.canAcceptVehicle());
        assertThrows(IllegalStateException.class, () -> garage.addVehicle(new com.transporttycoon.model.vehicle.Bus("B1",0,0)));
    }

    private static final class TestTile extends Tile {
        private TestTile(int x, int y) {
            super(x, y);
        }
    }
}