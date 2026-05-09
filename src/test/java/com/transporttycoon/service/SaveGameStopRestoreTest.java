package com.transporttycoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.save.GarageState;
import com.transporttycoon.model.save.RouteState;
import com.transporttycoon.model.save.SavedGameState;
import com.transporttycoon.model.save.StopState;
import com.transporttycoon.model.save.TileState;
import com.transporttycoon.model.tile.TileType;
import com.transporttycoon.service.SaveGamePersistence.SaveGameException;
import com.transporttycoon.service.SaveGamePersistence.SaveStatus;

class SaveGameStopRestoreTest {

    @Test
    void capturePromotesStandaloneAndRouteOnlyStopsIntoSavedStopList() throws Exception {
        GameMap map = new GameMap(4, 4);
        Stop manualStop = new Stop("manual-1", "Manual Stop", 1.0, 1.0, StopType.NEUTRAL);
        Stop routeOnlyStop = new Stop("route-only-1", "Generated Route Stop", 2.0, 2.0, StopType.DEMAND);
        Route route = new Route("route-1", "Manual to Generated", false);
        route.addStop(manualStop);
        route.addStop(routeOnlyStop);
        map.addStop(manualStop);
        map.addRoute(route);

        SavedGameState state = capture(map);

        Set<String> savedStopIds = state.stops().stream()
                .map(StopState::id)
                .collect(java.util.stream.Collectors.toSet());
        assertEquals(Set.of("manual-1", "route-only-1"), savedStopIds);
        assertEquals(2, state.routes().get(0).stops().size());
    }

    @Test
    void restoredStandaloneStopsAreVisibleOnMapWithCoordinatesNameAndType() throws Exception {
        StopState manualStop = new StopState(
                "manual-1", "Manual Stop", 1.0, 2.0, StopType.NEUTRAL);
        StopState generatedStop = new StopState(
                "generated-1", "Generated City Stop", 3.0, 2.0, StopType.DEMAND);

        GameMap restored = restore(stateWithStops(
                List.of(manualStop, generatedStop),
                List.of()));

        assertEquals(2, restored.getStops().size());
        Stop restoredManual = restored.getStops().stream()
                .filter(stop -> stop.getId().equals("manual-1"))
                .findFirst()
                .orElseThrow();
        Stop restoredGenerated = restored.getStops().stream()
                .filter(stop -> stop.getId().equals("generated-1"))
                .findFirst()
                .orElseThrow();

        assertEquals("Manual Stop", restoredManual.getName());
        assertEquals(1.0, restoredManual.getPositionX());
        assertEquals(2.0, restoredManual.getPositionY());
        assertEquals(StopType.NEUTRAL, restoredManual.getType());
        assertEquals("Generated City Stop", restoredGenerated.getName());
        assertEquals(StopType.DEMAND, restoredGenerated.getType());
    }

    @Test
    void restoredRouteUsesTheSameStopObjectsRegisteredOnTheMap() throws Exception {
        StopState firstStop = new StopState("stop-a", "A", 0.0, 1.0, StopType.SUPPLY);
        StopState secondStop = new StopState("stop-b", "B", 2.0, 1.0, StopType.DEMAND);
        RouteState route = new RouteState(
                "route-1",
                "A to B",
                true,
                List.of(firstStop, secondStop));

        GameMap restored = restore(stateWithStops(
                List.of(firstStop, secondStop),
                List.of(route)));

        Route restoredRoute = restored.getRoutes().get(0);
        Stop mapStopA = restored.getStops().stream()
                .filter(stop -> stop.getId().equals("stop-a"))
                .findFirst()
                .orElseThrow();
        Stop mapStopB = restored.getStops().stream()
                .filter(stop -> stop.getId().equals("stop-b"))
                .findFirst()
                .orElseThrow();

        assertSame(mapStopA, restoredRoute.getStops().get(0));
        assertSame(mapStopB, restoredRoute.getStops().get(1));
        assertTrue(restored.getStops().containsAll(restoredRoute.getStops()));
    }

    @Test
    void routeReferencingMissingStopFailsSafely() {
        StopState savedStop = new StopState("stop-a", "A", 0.0, 1.0, StopType.SUPPLY);
        StopState missingStop = new StopState("missing", "Missing", 2.0, 1.0, StopType.DEMAND);
        RouteState brokenRoute = new RouteState(
                "route-1",
                "Broken Route",
                false,
                List.of(savedStop, missingStop));

        SaveGameException exception = assertThrows(
                SaveGameException.class,
                () -> SaveGameStateValidator.validate(stateWithStops(
                        List.of(savedStop),
                        List.of(brokenRoute))));

        assertEquals(SaveStatus.INVALID, exception.status());
        assertTrue(exception.getMessage().contains("missing stop"));
    }

    @Test
    void invalidStopCoordinateFailsSafely() {
        StopState outsideMap = new StopState(
                "outside", "Outside", 99.0, 1.0, StopType.NEUTRAL);

        SaveGameException exception = assertThrows(
                SaveGameException.class,
                () -> SaveGameStateValidator.validate(stateWithStops(
                        List.of(outsideMap),
                        List.of())));

        assertEquals(SaveStatus.INVALID, exception.status());
        assertTrue(exception.getMessage().contains("outside the map"));
    }

    @Test
    void restoredStopAtGarageCoordinateDoesNotPreventGarageRestore() throws Exception {
        StopState garageStop = new StopState(
                "garage-stop", "Garage Stop", 0.0, 0.0, StopType.NEUTRAL);
        SavedGameState base = stateWithStops(List.of(garageStop), List.of());
        SavedGameState state = new SavedGameState(
                base.width(),
                base.height(),
                base.tiles(),
                base.roads(),
                base.stops(),
                List.of(new GarageState("Main Garage", 0, 0, 5, List.of())),
                base.cities(),
                base.facilities(),
                base.routes(),
                base.playerMoney(),
                base.simulationRunning(),
                base.simulationSpeedMultiplier());

        GameMap restored = restore(state);

        assertEquals(1, restored.getStops().size());
        assertEquals(1, restored.getGarages().size());
        Garage garage = restored.getGarages().get(0);
        assertEquals("Main Garage", garage.getName());
    }

    private SavedGameState stateWithStops(
            List<StopState> stops,
            List<RouteState> routes) {
        TileState plain = new TileState(TileType.PLAIN, false, null, 1, false);
        TileState[][] tiles = new TileState[][] {
                { plain, plain, plain, plain },
                { plain, plain, plain, plain },
                { plain, plain, plain, plain }
        };
        boolean[][] roads = new boolean[][] {
                { false, false, false, false },
                { false, false, false, false },
                { false, false, false, false }
        };
        return new SavedGameState(
                4,
                3,
                tiles,
                roads,
                stops,
                List.of(),
                List.of(),
                List.of(),
                routes,
                1000.0,
                false,
                1);
    }

    private SavedGameState capture(GameMap map) {
        return new SaveGameStateCaptureService().capture(map, new Player(1000.0), false, 1);
    }

    private GameMap restore(SavedGameState state) throws Exception {
        SaveGameStateValidator.validate(state);
        return new SaveGameRestoreService().restoreGameMap(state);
    }
}
