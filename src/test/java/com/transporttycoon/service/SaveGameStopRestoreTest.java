package com.transporttycoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.transporttycoon.MainApp;
import com.transporttycoon.model.Garage;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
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

        MainApp.SavedGameState state = capture(map);

        Set<String> savedStopIds = state.stops().stream()
                .map(MainApp.StopState::id)
                .collect(java.util.stream.Collectors.toSet());
        assertEquals(Set.of("manual-1", "route-only-1"), savedStopIds);
        assertEquals(2, state.routes().get(0).stops().size());
    }

    @Test
    void restoredStandaloneStopsAreVisibleOnMapWithCoordinatesNameAndType() throws Exception {
        MainApp.StopState manualStop = new MainApp.StopState(
                "manual-1", "Manual Stop", 1.0, 2.0, StopType.NEUTRAL);
        MainApp.StopState generatedStop = new MainApp.StopState(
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
        MainApp.StopState firstStop = new MainApp.StopState("stop-a", "A", 0.0, 1.0, StopType.SUPPLY);
        MainApp.StopState secondStop = new MainApp.StopState("stop-b", "B", 2.0, 1.0, StopType.DEMAND);
        MainApp.RouteState route = new MainApp.RouteState(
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
        MainApp.StopState savedStop = new MainApp.StopState("stop-a", "A", 0.0, 1.0, StopType.SUPPLY);
        MainApp.StopState missingStop = new MainApp.StopState("missing", "Missing", 2.0, 1.0, StopType.DEMAND);
        MainApp.RouteState brokenRoute = new MainApp.RouteState(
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
        MainApp.StopState outsideMap = new MainApp.StopState(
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
        MainApp.StopState garageStop = new MainApp.StopState(
                "garage-stop", "Garage Stop", 0.0, 0.0, StopType.NEUTRAL);
        MainApp.SavedGameState base = stateWithStops(List.of(garageStop), List.of());
        MainApp.SavedGameState state = new MainApp.SavedGameState(
                base.width(),
                base.height(),
                base.tiles(),
                base.roads(),
                base.stops(),
                List.of(new MainApp.GarageState("Main Garage", 0, 0, 5, List.of())),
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

    private MainApp.SavedGameState stateWithStops(
            List<MainApp.StopState> stops,
            List<MainApp.RouteState> routes) {
        MainApp.TileState plain = new MainApp.TileState(TileType.PLAIN, false, null, 1, false);
        MainApp.TileState[][] tiles = new MainApp.TileState[][] {
                { plain, plain, plain, plain },
                { plain, plain, plain, plain },
                { plain, plain, plain, plain }
        };
        boolean[][] roads = new boolean[][] {
                { false, false, false, false },
                { false, false, false, false },
                { false, false, false, false }
        };
        return new MainApp.SavedGameState(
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

    private MainApp.SavedGameState capture(GameMap map) throws Exception {
        Method capture = MainApp.class.getDeclaredMethod(
                "captureGameState",
                GameMap.class,
                Player.class,
                boolean.class,
                int.class);
        capture.setAccessible(true);
        return (MainApp.SavedGameState) capture.invoke(new MainApp(), map, new Player(1000.0), false, 1);
    }

    private GameMap restore(MainApp.SavedGameState state) throws Exception {
        SaveGameStateValidator.validate(state);
        Method restore = MainApp.class.getDeclaredMethod("restoreGameMap", MainApp.SavedGameState.class);
        restore.setAccessible(true);
        return (GameMap) restore.invoke(new MainApp(), state);
    }
}
