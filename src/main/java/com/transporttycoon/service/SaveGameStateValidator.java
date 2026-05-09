package com.transporttycoon.service;

import java.util.Set;

import com.transporttycoon.MainApp;
import com.transporttycoon.service.SaveGamePersistence.SaveGameException;
import com.transporttycoon.service.SaveGamePersistence.SaveStatus;

/**
 * Validates saved game data before it is written to or restored from persistence.
 */
public final class SaveGameStateValidator {
    private static final Set<Integer> SUPPORTED_SPEEDS = Set.of(1, 2, 4);

    private SaveGameStateValidator() {
    }

    public static void validate(MainApp.SavedGameState state) throws SaveGameException {
        if (state == null) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save does not contain game state.",
                    "SavedGameState is null");
        }
        if (state.width() <= 0 || state.height() <= 0) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save has invalid map dimensions.",
                    "width=" + state.width() + ", height=" + state.height());
        }
        if (state.tiles() == null || state.tiles().length != state.height()) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save is missing map terrain data.",
                    "Tile row count does not match map height");
        }
        if (state.roads() == null || state.roads().length != state.height()) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save is missing road data.",
                    "Road row count does not match map height");
        }
        for (int y = 0; y < state.height(); y++) {
            if (state.tiles()[y] == null || state.tiles()[y].length != state.width()) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has incomplete map terrain data.",
                        "Tile row " + y + " width does not match map width");
            }
            if (state.roads()[y] == null || state.roads()[y].length != state.width()) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has incomplete road data.",
                        "Road row " + y + " width does not match map width");
            }
            for (int x = 0; x < state.width(); x++) {
                if (state.tiles()[y][x] == null || state.tiles()[y][x].tileType() == null) {
                    throw new SaveGameException(
                            SaveStatus.INVALID,
                            "This save has incomplete map terrain data.",
                            "Tile at " + x + "," + y + " is missing");
                }
            }
        }
        if (state.stops() == null
                || state.garages() == null
                || state.cities() == null
                || state.facilities() == null
                || state.routes() == null) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save is missing required world objects.",
                    "One or more world object lists are null");
        }
        if (!SUPPORTED_SPEEDS.contains(state.simulationSpeedMultiplier())) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save has an invalid simulation speed.",
                    "speedMultiplier=" + state.simulationSpeedMultiplier());
        }
    }
}
