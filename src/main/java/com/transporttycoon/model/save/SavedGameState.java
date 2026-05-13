package com.transporttycoon.model.save;

import java.io.Serializable;
import java.util.List;

/**
 * Serializable snapshot of the game state persisted by save/load.
 *
 * <p>This record is a data transfer object and should not contain gameplay
 * behavior. The capture and restore services translate between this structure
 * and the live domain model.</p>
 *
 * @param width map width in tiles
 * @param height map height in tiles
 * @param tiles terrain state indexed by {@code [y][x]}
 * @param roads road occupancy indexed by {@code [y][x]}
 * @param stops saved stops available on the map
 * @param garages saved garages and their stored vehicles
 * @param cities saved city state
 * @param facilities saved industrial facility state
 * @param routes saved route definitions
 * @param playerMoney player balance at save time
 * @param simulationRunning whether the simulation was running when saved
 * @param simulationSpeedMultiplier saved simulation speed multiplier
 */
public record SavedGameState(
        int width,
        int height,
        TileState[][] tiles,
        boolean[][] roads,
        List<StopState> stops,
        List<GarageState> garages,
        List<CityState> cities,
        List<FacilityState> facilities,
        List<RouteState> routes,
        double playerMoney,
        boolean simulationRunning,
        int simulationSpeedMultiplier
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
