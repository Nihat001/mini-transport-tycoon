package com.transporttycoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.nio.file.attribute.FileTime;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.transporttycoon.model.save.SavedGameState;
import com.transporttycoon.model.tile.TileType;
import com.transporttycoon.service.SaveGamePersistence.SaveEntry;
import com.transporttycoon.service.SaveGamePersistence.SaveGameException;
import com.transporttycoon.service.SaveGamePersistence.SaveStatus;

class DiskSaveGameRepositoryTest {
    private Path saveDirectory;

    @BeforeEach
    void createSaveDirectoryPath() {
        saveDirectory = Path.of("target", "test-saves", UUID.randomUUID().toString());
        deleteRecursively(saveDirectory);
    }

    @AfterEach
    void removeSaveDirectory() {
        deleteRecursively(saveDirectory);
    }

    @Test
    void savingCreatesARealSaveFileOnDisk() throws Exception {
        SaveGamePersistence persistence = persistence();

        SaveEntry entry = persistence.save("Disk Save", TestSaveGameStates.minimalState());

        assertTrue(entry.loadable());
        assertTrue(entry.id().endsWith(DiskSaveGameRepository.SAVE_EXTENSION));
        assertTrue(Files.exists(saveDirectory.resolve(entry.id())));
        assertTrue(Files.size(saveDirectory.resolve(entry.id())) > 0);
    }

    @Test
    void loadingSavedFileRestoresExpectedState() throws Exception {
        SaveGamePersistence persistence = persistence();

        SaveEntry entry = persistence.save("Restore Me", TestSaveGameStates.richState());
        SavedGameState restored = persistence.load(entry);

        assertEquals(9876.5, restored.playerMoney());
        assertTrue(restored.simulationRunning());
        assertEquals(4, restored.simulationSpeedMultiplier());
        assertEquals(4, restored.width());
        assertEquals(3, restored.height());
        assertEquals(TileType.BRIDGE, restored.tiles()[1][1].tileType());
        assertEquals("Factory to City", restored.routes().get(0).name());
        assertEquals("vehicle-1", restored.garages().get(0).vehicles().get(0).id());
    }

    @Test
    void freshPersistenceInstanceCanLoadPreviousSave() throws Exception {
        SaveGamePersistence firstInstance = persistence();
        SaveEntry entry = firstInstance.save("Restart Proof", TestSaveGameStates.richState());

        SaveGamePersistence freshInstance = persistence();
        SavedGameState restored = freshInstance.loadById(entry.id());

        assertEquals(9876.5, restored.playerMoney());
        assertEquals("Budapest", restored.cities().get(0).name());
    }

    @Test
    void multipleNamedSavesAreListedWithMetadata() throws Exception {
        SaveGamePersistence persistence = persistence();

        SaveEntry alpha = persistence.save("Alpha", TestSaveGameStates.minimalState());
        SaveEntry bravo = persistence.save("Bravo", TestSaveGameStates.richState());

        List<SaveEntry> saves = persistence.listSaves();

        assertEquals(2, saves.size());
        assertTrue(saves.stream().allMatch(SaveEntry::loadable));
        assertTrue(saves.stream().map(SaveEntry::saveName).toList().containsAll(List.of("Alpha", "Bravo")));
        assertNotEquals(alpha.id(), bravo.id());
        assertTrue(saves.stream().allMatch(save -> save.lastModified() != null));
    }

    @Test
    void listSavesReturnsNewestFilesFirst() throws Exception {
        SaveGamePersistence persistence = persistence();
        SaveEntry older = persistence.save("Older", TestSaveGameStates.minimalState());
        SaveEntry newer = persistence.save("Newer", TestSaveGameStates.richState());
        Files.setLastModifiedTime(saveDirectory.resolve(older.id()),
                FileTime.from(Instant.parse("2024-01-01T00:00:00Z")));
        Files.setLastModifiedTime(saveDirectory.resolve(newer.id()),
                FileTime.from(Instant.parse("2024-01-02T00:00:00Z")));

        List<SaveEntry> saves = persistence.listSaves();

        assertEquals(List.of("Newer", "Older"), saves.stream().map(SaveEntry::saveName).toList());
    }

    @Test
    void savingExistingNameOverwritesSingleNamedSaveFile() throws Exception {
        SaveGamePersistence persistence = persistence();
        SaveEntry first = persistence.save("Overwrite Me", TestSaveGameStates.minimalState());
        SaveEntry second = persistence.save("Overwrite Me", TestSaveGameStates.richState());

        List<SaveEntry> saves = persistence.listSaves();
        SavedGameState restored = persistence.load(second);

        assertEquals(first.id(), second.id());
        assertEquals(1, saves.size());
        assertEquals("Overwrite Me", saves.get(0).saveName());
        assertEquals(9876.5, restored.playerMoney());
    }

    @Test
    void missingSaveDirectoryIsCreatedAndListsEmptySafely() throws Exception {
        SaveGamePersistence persistence = persistence();

        assertFalse(Files.exists(saveDirectory));
        assertTrue(persistence.listSaves().isEmpty());
        assertTrue(Files.exists(saveDirectory));
    }

    @Test
    void emptySaveDirectoryReturnsEmptyListSafely() throws Exception {
        Files.createDirectories(saveDirectory);

        assertTrue(persistence().listSaves().isEmpty());
    }

    @Test
    void corruptedSaveFileIsListedAsInvalidButDoesNotHideValidSaves() throws Exception {
        Files.createDirectories(saveDirectory);
        Files.writeString(saveDirectory.resolve("broken.ttsave"), "not a serialized save");
        SaveGamePersistence persistence = persistence();
        SaveEntry valid = persistence.save("Good Save", TestSaveGameStates.richState());

        List<SaveEntry> saves = persistence.listSaves();
        SaveEntry corrupted = saves.stream()
                .filter(save -> "broken.ttsave".equals(save.id()))
                .findFirst()
                .orElseThrow();

        assertEquals(2, saves.size());
        assertFalse(corrupted.loadable());
        assertEquals(SaveStatus.CORRUPTED, corrupted.status());
        assertEquals(9876.5, persistence.load(valid).playerMoney());
    }

    @Test
    void loadingCorruptedSaveReturnsControlledFailure() throws Exception {
        Files.createDirectories(saveDirectory);
        Files.writeString(saveDirectory.resolve("broken.ttsave"), "not a serialized save");

        SaveGameException exception = assertThrows(
                SaveGameException.class,
                () -> persistence().loadById("broken.ttsave"));

        assertEquals(SaveStatus.CORRUPTED, exception.status());
        assertTrue(exception.getMessage().contains("corrupted"));
    }

    @Test
    void blankSaveNameIsRejectedSafely() {
        SaveGameException exception = assertThrows(
                SaveGameException.class,
                () -> persistence().save("   ", TestSaveGameStates.minimalState()));

        assertEquals(SaveStatus.INVALID, exception.status());
        assertTrue(exception.getMessage().contains("blank"));
    }

    @Test
    void saveNameWithFileSeparatorsIsSanitizedInsideSaveDirectory() throws Exception {
        SaveEntry entry = persistence().save("A/B:C", TestSaveGameStates.minimalState());

        assertEquals("A_B_C.ttsave", entry.id());
        assertEquals("A/B:C", entry.saveName());
        assertTrue(Files.exists(saveDirectory.resolve(entry.id())));
        assertFalse(Files.exists(saveDirectory.resolve("A")));
    }

    @Test
    void loadingNonExistingSaveReturnsControlledFailure() {
        SaveGameException exception = assertThrows(
                SaveGameException.class,
                () -> persistence().loadById("missing.ttsave"));

        assertEquals(SaveStatus.MISSING, exception.status());
        assertTrue(exception.getMessage().contains("does not exist"));
    }

    @Test
    void unsupportedFormatVersionIsRejectedSafely() throws Exception {
        Files.createDirectories(saveDirectory);
        Path futureSave = saveDirectory.resolve("future.ttsave");
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(futureSave))) {
            output.writeObject(new DiskSaveGameRepository.SaveFile(
                    SaveGamePersistence.FORMAT_VERSION + 1,
                    "Future Save",
                    Instant.now().toEpochMilli(),
                    TestSaveGameStates.minimalState()));
        }

        SaveEntry listed = persistence().listSaves().stream()
                .filter(save -> "future.ttsave".equals(save.id()))
                .findFirst()
                .orElseThrow();
        SaveGameException exception = assertThrows(
                SaveGameException.class,
                () -> persistence().loadById("future.ttsave"));

        assertFalse(listed.loadable());
        assertEquals(SaveStatus.INCOMPATIBLE, listed.status());
        assertEquals(SaveStatus.INCOMPATIBLE, exception.status());
        assertTrue(exception.getMessage().contains("Unsupported save format version"));
    }

    private SaveGamePersistence persistence() {
        return new SaveGamePersistence(new DiskSaveGameRepository(saveDirectory));
    }

    private void deleteRecursively(Path path) {
        if (path == null || !Files.exists(path)) {
            return;
        }
        try (var walk = Files.walk(path)) {
            for (Path item : walk.sorted(Comparator.reverseOrder()).toList()) {
                try {
                    Files.deleteIfExists(item);
                } catch (IOException ignored) {
                    // Windows can briefly hold files after serialization tests under Surefire/Jacoco.
                }
            }
        } catch (IOException ignored) {
            // Best-effort cleanup; test directories live under target/.
        }
    }
}
