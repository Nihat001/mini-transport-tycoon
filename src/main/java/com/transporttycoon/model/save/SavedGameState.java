package com.transporttycoon.model.save;

import java.io.Serializable;
import java.util.List;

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
