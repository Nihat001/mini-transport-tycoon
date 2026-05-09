package com.transporttycoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.transporttycoon.MainApp;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.road.BridgeType;
import com.transporttycoon.model.tile.TileType;
import com.transporttycoon.service.SaveGamePersistence.SaveEntry;
import com.transporttycoon.service.SaveGamePersistence.SaveGameException;
import com.transporttycoon.service.SaveGamePersistence.SaveStatus;

class SaveGamePersistenceRestoreTest {

    @Test
    void saveAndRestoreRepresentativeStatePreservesImportantData() throws Exception {
        RelationalInMemoryRepository repository = new RelationalInMemoryRepository();
        SaveGamePersistence persistence = new SaveGamePersistence(repository);
        MainApp.SavedGameState original = TestSaveGameStates.richState();

        SaveEntry entry = persistence.save("Full Coverage Save", original);
        MainApp.SavedGameState restored = persistence.load(entry);

        assertNotSame(original, restored);
        assertEquals(9876.5, restored.playerMoney());
        assertTrue(restored.simulationRunning());
        assertEquals(4, restored.simulationSpeedMultiplier());
        assertEquals(4, restored.width());
        assertEquals(3, restored.height());

        assertEquals(TileType.WATER, restored.tiles()[0][1].tileType());
        assertTrue(restored.tiles()[0][1].waterRiver());
        assertEquals(TileType.FOREST, restored.tiles()[0][2].tileType());
        assertEquals(TileType.BRIDGE, restored.tiles()[1][1].tileType());
        assertEquals(BridgeType.STEEL, restored.tiles()[1][1].bridgeType());
        assertEquals(3, restored.tiles()[1][1].bridgeSpanLength());
        assertTrue(restored.tiles()[1][1].bridgeOriginalWaterRiver());
        assertTrue(restored.roads()[1][1]);
        assertTrue(restored.roads()[2][3]);

        assertEquals(1, restored.cities().size());
        MainApp.CityState city = restored.cities().get(0);
        assertEquals("Budapest", city.name());
        assertEquals(2, city.startX());
        assertEquals(2, city.width());
        assertEquals(80, city.demandProfile().get(GoodsType.PASSENGERS));
        assertEquals(200, city.maxDemandProfile().get(GoodsType.PASSENGERS));

        assertEquals(1, restored.facilities().size());
        MainApp.FacilityState facility = restored.facilities().get(0);
        assertEquals("Steel Mill", facility.name());
        assertTrue(facility.producedGoods().contains(GoodsType.STEEL));
        assertTrue(facility.consumedGoods().contains(GoodsType.COAL));
        assertEquals(70, facility.storedGoods().get(GoodsType.STEEL));
        assertEquals(25, facility.totalConsumedGoods().get(GoodsType.COAL));

        assertEquals(2, restored.stops().size());
        assertEquals("stop-factory", restored.stops().get(0).id());
        assertEquals("stop-city", restored.stops().get(1).id());

        assertEquals(1, restored.garages().size());
        MainApp.GarageState garage = restored.garages().get(0);
        assertEquals("Main Garage", garage.name());
        assertEquals(5, garage.capacity());
        assertEquals(1, garage.vehicles().size());
        MainApp.VehicleState vehicle = garage.vehicles().get(0);
        assertEquals("vehicle-1", vehicle.id());
        assertEquals(GoodsType.STEEL, vehicle.cargoType());
        assertEquals(42, vehicle.currentLoad());
        assertEquals("route-1", vehicle.assignedRouteId());

        assertEquals(1, restored.routes().size());
        MainApp.RouteState route = restored.routes().get(0);
        assertTrue(route.isCircular());
        assertEquals("stop-factory", route.stops().get(0).id());
        assertEquals("stop-city", route.stops().get(1).id());
    }

    @Test
    void emptyRepositoryListsNoSavesSafely() throws Exception {
        SaveGamePersistence persistence = new SaveGamePersistence(new RelationalInMemoryRepository());

        assertTrue(persistence.listSaves().isEmpty());
        assertFalse(persistence.hasSaves());
    }

    @Test
    void validSavesAreListedWithNameAndMetadata() throws Exception {
        SaveGamePersistence persistence = new SaveGamePersistence(new RelationalInMemoryRepository());

        SaveEntry entry = persistence.save("Listed Save", TestSaveGameStates.minimalState());

        List<SaveEntry> saves = persistence.listSaves();
        assertEquals(1, saves.size());
        assertEquals(entry.id(), saves.get(0).id());
        assertEquals("Listed Save", saves.get(0).saveName());
        assertTrue(saves.get(0).loadable());
        assertEquals(SaveStatus.VALID, saves.get(0).status());
        assertTrue(persistence.hasSaves());
    }

    @Test
    void loadingNonExistingSaveReturnsControlledFailure() {
        SaveGamePersistence persistence = new SaveGamePersistence(new RelationalInMemoryRepository());

        SaveGameException exception = assertThrows(SaveGameException.class, () -> persistence.loadById("404"));

        assertEquals(SaveStatus.MISSING, exception.status());
        assertTrue(exception.getMessage().contains("does not exist"));
    }

    @Test
    void loadingIncompleteSaveDataFailsWithControlledException() throws Exception {
        RelationalInMemoryRepository repository = new RelationalInMemoryRepository();
        SaveEntry entry = repository.insertRaw("Incomplete Save", incompleteState());
        SaveGamePersistence persistence = new SaveGamePersistence(repository);

        SaveGameException exception = assertThrows(SaveGameException.class, () -> persistence.load(entry));

        assertEquals(SaveStatus.INVALID, exception.status());
        assertTrue(exception.getMessage().contains("missing map terrain data"));
    }

    @Test
    void validSaveStillRestoresWhenUnrelatedInvalidMetadataExists() throws Exception {
        RelationalInMemoryRepository repository = new RelationalInMemoryRepository();
        SaveGamePersistence persistence = new SaveGamePersistence(repository);
        SaveEntry valid = persistence.save("Good Save", TestSaveGameStates.richState());
        repository.entries.add(new SaveEntry(
                "invalid",
                "Invalid Metadata Save",
                Instant.now(),
                SaveStatus.INVALID,
                "This save is incomplete and cannot be loaded.",
                "Missing map_tiles rows"));

        SaveEntry invalid = persistence.listSaves().stream()
                .filter(entry -> !entry.loadable())
                .findFirst()
                .orElseThrow();

        assertFalse(invalid.loadable());
        assertEquals(9876.5, persistence.load(valid).playerMoney());
    }

    @Test
    void saveFailureDoesNotExposePartialState() throws Exception {
        RelationalInMemoryRepository repository = new RelationalInMemoryRepository();
        repository.failNextSave = true;
        SaveGamePersistence persistence = new SaveGamePersistence(repository);

        SaveGameException exception = assertThrows(
                SaveGameException.class,
                () -> persistence.save("Half Save", TestSaveGameStates.richState()));

        assertEquals(SaveStatus.UNREADABLE, exception.status());
        assertTrue(persistence.listSaves().isEmpty());
    }

    @Test
    void unsupportedFormatMetadataIsRejectedSafely() {
        SaveGamePersistence persistence = new SaveGamePersistence(new RelationalInMemoryRepository());
        SaveEntry incompatible = new SaveEntry(
                "future",
                "Future Save",
                Instant.now(),
                SaveStatus.INCOMPATIBLE,
                "Unsupported save format version: 999.",
                "Supported format version is " + SaveGamePersistence.FORMAT_VERSION);

        SaveGameException exception = assertThrows(SaveGameException.class, () -> persistence.load(incompatible));

        assertEquals(SaveStatus.INCOMPATIBLE, exception.status());
        assertTrue(exception.getMessage().contains("Unsupported save format version"));
    }

    private MainApp.SavedGameState incompleteState() {
        MainApp.SavedGameState state = TestSaveGameStates.minimalState();
        return new MainApp.SavedGameState(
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
    }

    private static class RelationalInMemoryRepository implements SaveGameRepository {
        private final List<SaveEntry> entries = new ArrayList<>();
        private final Map<String, MainApp.SavedGameState> states = new HashMap<>();
        private int nextId = 1;
        private boolean failNextSave;

        @Override
        public List<SaveEntry> listSaves() {
            return List.copyOf(entries);
        }

        @Override
        public SaveEntry save(String saveName, MainApp.SavedGameState state) throws SaveGameException {
            if (failNextSave) {
                failNextSave = false;
                throw new SaveGameException(
                        SaveStatus.UNREADABLE,
                        "Database connection failed. Please check MySQL is running and database settings are correct.",
                        "Simulated transactional failure");
            }
            return insertRaw(saveName, cloneState(state));
        }

        SaveEntry insertRaw(String saveName, MainApp.SavedGameState state) {
            String id = String.valueOf(nextId++);
            SaveEntry entry = new SaveEntry(id, saveName, Instant.now(), SaveStatus.VALID, "", "");
            entries.add(entry);
            states.put(id, state);
            return entry;
        }

        @Override
        public MainApp.SavedGameState load(String saveId) throws SaveGameException {
            MainApp.SavedGameState state = states.get(saveId);
            if (state == null) {
                throw new SaveGameException(SaveStatus.MISSING, "Save does not exist: " + saveId);
            }
            return cloneState(state);
        }

        private MainApp.SavedGameState cloneState(MainApp.SavedGameState state) {
            return new MainApp.SavedGameState(
                    state.width(),
                    state.height(),
                    cloneTiles(state.tiles()),
                    cloneRoads(state.roads()),
                    cloneStops(state.stops()),
                    cloneGarages(state.garages()),
                    cloneCities(state.cities()),
                    cloneFacilities(state.facilities()),
                    cloneRoutes(state.routes()),
                    state.playerMoney(),
                    state.simulationRunning(),
                    state.simulationSpeedMultiplier());
        }

        private MainApp.TileState[][] cloneTiles(MainApp.TileState[][] tiles) {
            if (tiles == null) {
                return null;
            }
            MainApp.TileState[][] copy = new MainApp.TileState[tiles.length][];
            for (int y = 0; y < tiles.length; y++) {
                if (tiles[y] == null) {
                    continue;
                }
                copy[y] = new MainApp.TileState[tiles[y].length];
                for (int x = 0; x < tiles[y].length; x++) {
                    MainApp.TileState tile = tiles[y][x];
                    copy[y][x] = tile == null
                            ? null
                            : new MainApp.TileState(
                                    tile.tileType(),
                                    tile.waterRiver(),
                                    tile.bridgeType(),
                                    tile.bridgeSpanLength(),
                                    tile.bridgeOriginalWaterRiver());
                }
            }
            return copy;
        }

        private boolean[][] cloneRoads(boolean[][] roads) {
            if (roads == null) {
                return null;
            }
            boolean[][] copy = new boolean[roads.length][];
            for (int y = 0; y < roads.length; y++) {
                copy[y] = roads[y] == null ? null : roads[y].clone();
            }
            return copy;
        }

        private List<MainApp.StopState> cloneStops(List<MainApp.StopState> stops) {
            if (stops == null) {
                return null;
            }
            return stops.stream()
                    .map(stop -> new MainApp.StopState(stop.id(), stop.name(), stop.positionX(), stop.positionY(), stop.type()))
                    .toList();
        }

        private List<MainApp.GarageState> cloneGarages(List<MainApp.GarageState> garages) {
            if (garages == null) {
                return null;
            }
            return garages.stream()
                    .map(garage -> new MainApp.GarageState(
                            garage.name(),
                            garage.x(),
                            garage.y(),
                            garage.capacity(),
                            cloneVehicles(garage.vehicles())))
                    .toList();
        }

        private List<MainApp.VehicleState> cloneVehicles(List<MainApp.VehicleState> vehicles) {
            if (vehicles == null) {
                return null;
            }
            return vehicles.stream()
                    .map(vehicle -> new MainApp.VehicleState(
                            vehicle.id(),
                            vehicle.type(),
                            vehicle.positionX(),
                            vehicle.positionY(),
                            vehicle.status(),
                            vehicle.currentLoad(),
                            vehicle.cargoType(),
                            vehicle.assignedRouteId(),
                            vehicle.vehicleStopIndex(),
                            vehicle.dwellTimeRemaining(),
                            vehicle.routeDirection(),
                            vehicle.homeGarageX(),
                            vehicle.homeGarageY(),
                            vehicle.returningToGarage()))
                    .toList();
        }

        private List<MainApp.CityState> cloneCities(List<MainApp.CityState> cities) {
            if (cities == null) {
                return null;
            }
            return cities.stream()
                    .map(city -> new MainApp.CityState(
                            city.startX(),
                            city.startY(),
                            city.width(),
                            city.height(),
                            city.name(),
                            copyIntMap(city.demandProfile()),
                            copyIntMap(city.maxDemandProfile()),
                            copyDoubleMap(city.demandIncreaseRatePerSecond())))
                    .toList();
        }

        private List<MainApp.FacilityState> cloneFacilities(List<MainApp.FacilityState> facilities) {
            if (facilities == null) {
                return null;
            }
            return facilities.stream()
                    .map(facility -> new MainApp.FacilityState(
                            facility.startX(),
                            facility.startY(),
                            facility.width(),
                            facility.height(),
                            facility.name(),
                            Set.copyOf(facility.producedGoods()),
                            Set.copyOf(facility.consumedGoods()),
                            copyIntMap(facility.storedGoods()),
                            copyIntMap(facility.consumedGoodsInventory()),
                            copyDoubleMap(facility.productionRatePerSecond()),
                            copyDoubleMap(facility.consumptionRatePerSecond()),
                            copyIntMap(facility.totalConsumedGoods())))
                    .toList();
        }

        private List<MainApp.RouteState> cloneRoutes(List<MainApp.RouteState> routes) {
            if (routes == null) {
                return null;
            }
            return routes.stream()
                    .map(route -> new MainApp.RouteState(
                            route.id(),
                            route.name(),
                            route.isCircular(),
                            cloneStops(route.stops())))
                    .toList();
        }

        private Map<GoodsType, Integer> copyIntMap(Map<GoodsType, Integer> map) {
            if (map == null) {
                return null;
            }
            Map<GoodsType, Integer> copy = new EnumMap<>(GoodsType.class);
            copy.putAll(map);
            return Map.copyOf(copy);
        }

        private Map<GoodsType, Double> copyDoubleMap(Map<GoodsType, Double> map) {
            if (map == null) {
                return null;
            }
            Map<GoodsType, Double> copy = new EnumMap<>(GoodsType.class);
            copy.putAll(map);
            return Map.copyOf(copy);
        }
    }
}
