package com.transporttycoon.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.transporttycoon.MainApp;
import com.transporttycoon.model.goods.GoodsType;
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
        MainApp.SavedGameState state = TestSaveGameStates.richState();
        MainApp.SavedGameState missingMap = new MainApp.SavedGameState(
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
        MainApp.SavedGameState state = TestSaveGameStates.richState();
        MainApp.SavedGameState missingMoney = new MainApp.SavedGameState(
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
        MainApp.SavedGameState state = TestSaveGameStates.richState();
        MainApp.VehicleState brokenVehicle = new MainApp.VehicleState(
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
                false);
        MainApp.GarageState garage = state.garages().get(0);
        MainApp.GarageState brokenGarage = new MainApp.GarageState(
                garage.name(),
                garage.x(),
                garage.y(),
                garage.capacity(),
                List.of(brokenVehicle));
        MainApp.SavedGameState brokenReference = new MainApp.SavedGameState(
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
        MainApp.SavedGameState state = TestSaveGameStates.richState();
        MainApp.SavedGameState badSpeed = new MainApp.SavedGameState(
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
