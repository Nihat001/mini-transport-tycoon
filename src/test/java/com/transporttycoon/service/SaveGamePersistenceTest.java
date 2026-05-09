package com.transporttycoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.transporttycoon.MainApp;
import com.transporttycoon.model.road.BridgeType;
import com.transporttycoon.model.route.StopType;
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
        MainApp.SavedGameState loaded = persistence.load(entry);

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
        MainApp.SavedGameState invalidState = new MainApp.SavedGameState(
                0,
                2,
                new MainApp.TileState[2][0],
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
                "Broken DB Save",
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
                "Broken DB Save",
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

    @Test
    void databaseConnectionFailureIsUserFriendly() {
        MySqlSaveGameRepository repository = new MySqlSaveGameRepository(() -> {
            throw new SQLException("Connection refused");
        });

        SaveGameException exception = assertThrows(SaveGameException.class, repository::listSaves);

        assertEquals(SaveStatus.UNREADABLE, exception.status());
        assertEquals(
                "Database connection failed. Please check MySQL is running and database settings are correct.",
                exception.getMessage());
        assertTrue(exception.getTechnicalDetails().contains("Connection refused"));
    }

    @Test
    void databaseConfigUsesEnvironmentAndSafeDefaults() {
        DatabaseConfig configured = DatabaseConfig.from(Map.of(
                "MTT_DB_URL", "jdbc:mysql://example:3306/transport_tycoon",
                "MTT_DB_USER", "demo",
                "MTT_DB_PASSWORD", "secret"));
        DatabaseConfig defaults = DatabaseConfig.from(Map.of());

        assertEquals("jdbc:mysql://example:3306/transport_tycoon", configured.url());
        assertEquals("demo", configured.user());
        assertEquals("secret", configured.password());
        assertEquals(DatabaseConfig.DEFAULT_URL, defaults.url());
        assertEquals(DatabaseConfig.DEFAULT_USER, defaults.user());
        assertEquals("", defaults.password());
    }

    private MainApp.SavedGameState sampleState() {
        MainApp.TileState[][] tiles = new MainApp.TileState[][] {
                {
                        new MainApp.TileState(TileType.PLAIN, false, null, 1, false),
                        new MainApp.TileState(TileType.WATER, true, null, 1, false)
                },
                {
                        new MainApp.TileState(TileType.BRIDGE, false, BridgeType.STEEL, 3, true),
                        new MainApp.TileState(TileType.FOREST, false, null, 1, false)
                }
        };
        boolean[][] roads = new boolean[][] {
                { false, false },
                { true, false }
        };
        List<MainApp.StopState> stops = List.of(
                new MainApp.StopState("stop-1", "Central Stop", 0.0, 1.0, StopType.NEUTRAL));
        List<MainApp.RouteState> routes = List.of(
                new MainApp.RouteState("route-1", "Central Route", true, stops));

        return new MainApp.SavedGameState(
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
        private MainApp.SavedGameState state;
        private int saveCalls;

        @Override
        public List<SaveEntry> listSaves() {
            return List.copyOf(entries);
        }

        @Override
        public SaveEntry save(String saveName, MainApp.SavedGameState state) {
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
        public MainApp.SavedGameState load(String saveId) {
            return state;
        }
    }
}
