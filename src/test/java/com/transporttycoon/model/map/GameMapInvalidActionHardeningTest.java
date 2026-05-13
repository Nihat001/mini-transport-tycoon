package com.transporttycoon.model.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.tile.PlainTile;
import com.transporttycoon.model.tile.WaterTile;
import com.transporttycoon.service.ConstructionCostManager;

import org.junit.jupiter.api.Test;

class GameMapInvalidActionHardeningTest {
    @Test
    void failedRoadBuildOnOccupiedTileDoesNotMutateMap() {
        GameMap map = plainMap(6, 6);
        map.addCity(new City(1, 1, 3, 3, "Central"));

        assertFalse(map.canBuildRoad(2, 2));
        assertThrows(IllegalArgumentException.class, () -> map.buildRoad(2, 2));
        assertFalse(map.hasRoad(2, 2));
    }

    @Test
    void failedRoadBuildOnWaterDoesNotMutateMap() {
        GameMap map = plainMap(3, 3);
        map.setTile(1, 1, new WaterTile(1, 1));

        assertFalse(map.canBuildRoad(1, 1));
        assertThrows(IllegalArgumentException.class, () -> map.buildRoad(1, 1));
        assertFalse(map.hasRoad(1, 1));
    }

    @Test
    void garageAndStopCannotBePlacedOnOccupiedOrRoadTiles() {
        GameMap map = plainMap(4, 4);
        map.placeGarage(new Garage("Depot", 1, 1, 2));
        map.addStop(new Stop("s1", "Station", 2, 1, StopType.NEUTRAL));
        map.buildRoad(1, 2);

        assertFalse(map.canPlaceStop(1, 1));
        assertFalse(map.canPlaceGarage(2, 1));
        assertFalse(map.canPlaceStop(1, 2));
        assertFalse(map.canPlaceGarage(1, 2));
    }

    @Test
    void insufficientMoneyDoesNotDeductFundsForBuildActions() {
        ConstructionCostManager costs = new ConstructionCostManager();
        Player player = new Player(50.0);

        assertFalse(costs.chargeRoadConstruction(player));
        assertFalse(costs.chargeGarageConstruction(player));
        assertFalse(costs.chargeStopConstruction(player));
        assertEquals(50.0, player.getMoney(), 0.001);
    }

    private GameMap plainMap(int width, int height) {
        GameMap map = new GameMap(width, height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                map.setTile(x, y, new PlainTile(x, y));
            }
        }
        return map;
    }
}
