package com.transporttycoon.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.save.GarageState;
import com.transporttycoon.model.save.SavedGameState;
import com.transporttycoon.model.save.VehicleState;
import com.transporttycoon.model.vehicle.VehicleStatus;
import com.transporttycoon.model.vehicle.VehicleType;
import com.transporttycoon.service.SaveGamePersistence.SaveGameException;
import com.transporttycoon.service.SaveGamePersistence.SaveStatus;

class SaveGameStateValidatorTest {

    @Test
    void validRepresentativeStatePassesValidation() {
        assertDoesNotThrow(() -> SaveGameStateValidator.validate(TestSaveGameStates.richState()));
    }

    @Test
    void missingMapStateFailsSafely() {
        SavedGameState state = TestSaveGameStates.richState();
        SavedGameState missingMap = new SavedGameState(
                state.width(),
                state.height(),
                null,
                state.roads(),
                state.stops(),
                state.garages(),
                state.cities(),
                state.facilities(),
                state.routes(),
                state.playerMoney(),
                state.simulationRunning(),
                state.simulationSpeedMultiplier());

        SaveGameException exception = assertThrows(
                SaveGameException.class,
                () -> SaveGameStateValidator.validate(missingMap));

        assertEquals(SaveStatus.INVALID, exception.status());
        assertTrue(exception.getMessage().contains("missing map terrain data"));
    }

    @Test
    void missingEconomyStateFailsSafely() {
        SavedGameState state = TestSaveGameStates.richState();
        SavedGameState missingMoney = new SavedGameState(
                state.width(),
                state.height(),
                state.tiles(),
                state.roads(),
                state.stops(),
                state.garages(),
                state.cities(),
                state.facilities(),
                state.routes(),
                Double.NaN,
                state.simulationRunning(),
                state.simulationSpeedMultiplier());

        SaveGameException exception = assertThrows(
                SaveGameException.class,
                () -> SaveGameStateValidator.validate(missingMoney));

        assertEquals(SaveStatus.INVALID, exception.status());
        assertTrue(exception.getMessage().contains("player economy state"));
    }

    @Test
    void vehicleAssignedToMissingRouteFailsSafely() {
        SavedGameState state = TestSaveGameStates.richState();
        VehicleState brokenVehicle = new VehicleState(
                "vehicle-broken",
                VehicleType.TRUCK,
                1.0,
                1.0,
                VehicleStatus.IDLE,
                10,
                GoodsType.STEEL,
                "missing-route",
                0,
                0.0,
                1,
                0.0,
                0.0,
                false,
                0);
        GarageState garage = state.garages().get(0);
        GarageState brokenGarage = new GarageState(
                garage.name(),
                garage.x(),
                garage.y(),
                garage.capacity(),
                List.of(brokenVehicle));
        SavedGameState brokenReference = new SavedGameState(
                state.width(),
                state.height(),
                state.tiles(),
                state.roads(),
                state.stops(),
                List.of(brokenGarage),
                state.cities(),
                state.facilities(),
                state.routes(),
                state.playerMoney(),
                state.simulationRunning(),
                state.simulationSpeedMultiplier());

        SaveGameException exception = assertThrows(
                SaveGameException.class,
                () -> SaveGameStateValidator.validate(brokenReference));

        assertEquals(SaveStatus.INVALID, exception.status());
        assertTrue(exception.getMessage().contains("missing route"));
    }

    @Test
    void unsupportedSimulationSpeedFailsSafely() {
        SavedGameState state = TestSaveGameStates.richState();
        SavedGameState badSpeed = new SavedGameState(
                state.width(),
                state.height(),
                state.tiles(),
                state.roads(),
                state.stops(),
                state.garages(),
                state.cities(),
                state.facilities(),
                state.routes(),
                state.playerMoney(),
                state.simulationRunning(),
                3);

        SaveGameException exception = assertThrows(
                SaveGameException.class,
                () -> SaveGameStateValidator.validate(badSpeed));

        assertEquals(SaveStatus.INVALID, exception.status());
        assertTrue(exception.getMessage().contains("invalid simulation speed"));
    }
}
