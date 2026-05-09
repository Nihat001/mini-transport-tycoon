package com.transporttycoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.transporttycoon.model.road.BridgeType;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.save.RouteState;
import com.transporttycoon.model.save.SavedGameState;
import com.transporttycoon.model.save.StopState;
import com.transporttycoon.model.save.TileState;
import com.transporttycoon.model.tile.TileType;
import com.transporttycoon.service.SaveGamePersistence.SaveEntry;
import com.transporttycoon.service.SaveGamePersistence.SaveGameException;
import com.transporttycoon.service.SaveGamePersistence.SaveStatus;

class SaveGamePersistenceTest {

    @Test
    void validSaveRoundTripsThroughRepositoryFacade() throws Exception {
        InMemorySaveGameRepository repository = new InMemorySaveGameRepository();
        SaveGamePersistence persistence = new SaveGamePersistence(repository);

        SaveEntry entry = persistence.save("Persistent Save", sampleState());
        SavedGameState loaded = persistence.load(entry);

        assertTrue(entry.loadable());
        assertEquals("Persistent Save", entry.saveName());
        assertEquals(2, loaded.width());
        assertEquals(2, loaded.height());
        assertEquals(1234.0, loaded.playerMoney());
        assertEquals(TileType.BRIDGE, loaded.tiles()[1][0].tileType());
        assertEquals(BridgeType.STEEL, loaded.tiles()[1][0].bridgeType());
        assertEquals(1, loaded.stops().size());
        assertEquals("Central Stop", loaded.stops().get(0).name());
    }

    @Test
    void invalidStateIsRejectedBeforeRepositoryWrite() {
        InMemorySaveGameRepository repository = new InMemorySaveGameRepository();
        SaveGamePersistence persistence = new SaveGamePersistence(repository);
        SavedGameState invalidState = new SavedGameState(
                0,
                2,
                new TileState[2][0],
                new boolean[2][0],
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                100.0,
                false,
                1);

        SaveGameException exception = assertThrows(
                SaveGameException.class,
                () -> persistence.save("Invalid", invalidState));

        assertEquals(SaveStatus.INVALID, exception.status());
        assertTrue(exception.getMessage().contains("invalid map dimensions"));
        assertEquals(0, repository.saveCalls);
    }

    @Test
    void invalidSaveEntryIsRejectedWithControlledFailure() {
        SaveGamePersistence persistence = new SaveGamePersistence(new InMemorySaveGameRepository());
        SaveEntry invalidEntry = new SaveEntry(
                "bad-id",
                "Broken Save",
                Instant.now(),
                SaveStatus.INVALID,
                "This save is incomplete and cannot be loaded.",
                "Missing player_state row");

        SaveGameException exception = assertThrows(SaveGameException.class, () -> persistence.load(invalidEntry));

        assertEquals(SaveStatus.INVALID, exception.status());
        assertTrue(exception.getMessage().contains("incomplete"));
    }

    @Test
    void validSaveStillLoadsWhenInvalidSaveIsListed() throws Exception {
        InMemorySaveGameRepository repository = new InMemorySaveGameRepository();
        SaveGamePersistence persistence = new SaveGamePersistence(repository);
        SaveEntry valid = persistence.save("Good Save", sampleState());
        repository.entries.add(new SaveEntry(
                "broken",
                "Broken Save",
                Instant.now(),
                SaveStatus.INVALID,
                "This save is incomplete and cannot be loaded.",
                "Missing map_tiles rows"));

        List<SaveEntry> entries = persistence.listSaves();
        SaveEntry invalid = entries.stream().filter(entry -> !entry.loadable()).findFirst().orElseThrow();

        assertEquals(2, entries.size());
        assertFalse(invalid.loadable());
        assertEquals(1234.0, persistence.load(valid).playerMoney());
    }

    private SavedGameState sampleState() {
        TileState[][] tiles = new TileState[][] {
                {
                        new TileState(TileType.PLAIN, false, null, 1, false),
                        new TileState(TileType.WATER, true, null, 1, false)
                },
                {
                        new TileState(TileType.BRIDGE, false, BridgeType.STEEL, 3, true),
                        new TileState(TileType.FOREST, false, null, 1, false)
                }
        };
        boolean[][] roads = new boolean[][] {
                { false, false },
                { true, false }
        };
        List<StopState> stops = List.of(
                new StopState("stop-1", "Central Stop", 0.0, 1.0, StopType.NEUTRAL));
        List<RouteState> routes = List.of(
                new RouteState("route-1", "Central Route", true, stops));

        return new SavedGameState(
                2,
                2,
                tiles,
                roads,
                stops,
                List.of(),
                List.of(),
                List.of(),
                routes,
                1234.0,
                true,
                4);
    }

    private static class InMemorySaveGameRepository implements SaveGameRepository {
        private final List<SaveEntry> entries = new ArrayList<>();
        private SavedGameState state;
        private int saveCalls;

        @Override
        public List<SaveEntry> listSaves() {
            return List.copyOf(entries);
        }

        @Override
        public SaveEntry save(String saveName, SavedGameState state) {
            saveCalls++;
            this.state = state;
            SaveEntry entry = new SaveEntry(
                    String.valueOf(entries.size() + 1),
                    saveName,
                    Instant.now(),
                    SaveStatus.VALID,
                    "",
                    "");
            entries.add(entry);
            return entry;
        }

        @Override
        public SavedGameState load(String saveId) {
            return state;
        }
    }
}
