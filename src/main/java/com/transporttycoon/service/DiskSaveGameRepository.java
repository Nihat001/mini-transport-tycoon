package com.transporttycoon.service;

import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.transporttycoon.model.save.SavedGameState;
import com.transporttycoon.model.save.CityState;
import com.transporttycoon.model.save.FacilityState;
import com.transporttycoon.model.save.GarageState;
import com.transporttycoon.model.save.RouteState;
import com.transporttycoon.model.save.StopState;
import com.transporttycoon.model.save.TileState;
import com.transporttycoon.model.save.VehicleState;
import com.transporttycoon.service.SaveGamePersistence.SaveEntry;
import com.transporttycoon.service.SaveGamePersistence.SaveGameException;
import com.transporttycoon.service.SaveGamePersistence.SaveStatus;

/**
 * Disk-backed save-game repository using one {@value #SAVE_EXTENSION} file per named save.
 *
 * <p>The repository owns save-name sanitization, save-directory creation, and
 * compatibility checks for serialized save files. It reports controlled
 * failures through {@link SaveGameException} so callers can show user-facing
 * warnings instead of exposing low-level I/O errors.</p>
 */
public class DiskSaveGameRepository implements SaveGameRepository {
    /** File extension used for Mini Transport Tycoon save files. */
    public static final String SAVE_EXTENSION = ".ttsave";

    private static final String APP_DIRECTORY = ".mini-transport-tycoon";
    private static final int MAX_SAFE_FILE_NAME_LENGTH = 80;

    private final Path saveDirectory;

    /**
     * Creates a repository rooted at the supplied directory.
     *
     * @param saveDirectory directory where save files are listed, written, and read
     * @throws IllegalArgumentException if saveDirectory is {@code null}
     */
    public DiskSaveGameRepository(Path saveDirectory) {
        if (saveDirectory == null) {
            throw new IllegalArgumentException("Save directory cannot be null");
        }
        this.saveDirectory = saveDirectory;
    }

    /**
     * Creates a repository using the default user-home save directory.
     *
     * @return disk repository rooted at {@code ~/.mini-transport-tycoon/saves}
     */
    public static DiskSaveGameRepository defaultLocation() {
        String userHome = System.getProperty("user.home", ".");
        return new DiskSaveGameRepository(Path.of(userHome, APP_DIRECTORY, "saves"));
    }

    /**
     * Returns the directory used by this repository.
     *
     * @return configured save directory
     */
    public Path saveDirectory() {
        return saveDirectory;
    }

    /**
     * Lists save files with loadability status.
     *
     * <p>Only regular files ending with {@link #SAVE_EXTENSION} are considered.
     * Invalid files are returned with a non-valid status so the load dialog can
     * explain the problem.</p>
     *
     * @return save entries sorted by newest modification time first
     * @throws SaveGameException if the save directory cannot be created or listed
     */
    @Override
    public List<SaveEntry> listSaves() throws SaveGameException {
        ensureSaveDirectoryExists();
        try (var stream = Files.list(saveDirectory)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(SAVE_EXTENSION))
                    .map(this::inspectSaveFile)
                    .sorted(Comparator
                            .comparing(SaveEntry::lastModified, Comparator.nullsLast(Comparator.reverseOrder()))
                            .thenComparing(SaveEntry::saveName, String.CASE_INSENSITIVE_ORDER))
                    .toList();
        } catch (IOException e) {
            throw new SaveGameException(
                    SaveStatus.UNREADABLE,
                    "Could not read saved games from disk.",
                    e.getMessage(),
                    e);
        }
    }

    /**
     * Writes a validated game snapshot to disk.
     *
     * <p>The player-facing name is trimmed and sanitized before it becomes a
     * file name. Existing saves with the same sanitized name are overwritten.</p>
     *
     * @param saveName player-facing save name
     * @param state game state to serialize
     * @return metadata for the saved file after writing
     * @throws SaveGameException if the name is invalid or the file cannot be written
     */
    @Override
    public SaveEntry save(String saveName, SavedGameState state) throws SaveGameException {
        String cleanSaveName = validateSaveName(saveName);
        SaveGameStateValidator.validate(state);
        ensureSaveDirectoryExists();

        Path target = resolveSaveFile(cleanSaveName);
        SaveFile saveFile = new SaveFile(
                SaveGamePersistence.FORMAT_VERSION,
                cleanSaveName,
                Instant.now().toEpochMilli(),
                state);

        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(target))) {
            output.writeObject(saveFile);
        } catch (IOException e) {
            throw new SaveGameException(
                    SaveStatus.UNREADABLE,
                    "Could not write save game to disk.",
                    e.getMessage(),
                    e);
        }

        return inspectSaveFile(target);
    }

    /**
     * Loads and validates a serialized save file by repository id.
     *
     * @param saveId file name identifier returned by this repository
     * @return saved game state contained in the file
     * @throws SaveGameException if the id is unsafe, missing, corrupted, incompatible, or unreadable
     */
    @Override
    public SavedGameState load(String saveId) throws SaveGameException {
        ensureSaveDirectoryExists();
        Path saveFile = resolveExistingSaveId(saveId);
        SaveFile file = readSaveFile(saveFile);
        validateFormatVersion(file.formatVersion());
        SaveGameStateValidator.validate(file.state());
        return file.state();
    }

    private SaveEntry inspectSaveFile(Path file) {
        String id = file.getFileName().toString();
        Instant lastModified = readLastModified(file);
        try {
            SaveFile saveFile = readSaveFile(file);
            validateFormatVersion(saveFile.formatVersion());
            SaveGameStateValidator.validate(saveFile.state());
            return new SaveEntry(id, saveFile.saveName(), lastModified, SaveStatus.VALID, "", "");
        } catch (SaveGameException e) {
            return new SaveEntry(id, displayNameFromFile(file), lastModified, e.status(), e.getMessage(), e.getTechnicalDetails());
        }
    }

    private SaveFile readSaveFile(Path file) throws SaveGameException {
        if (!Files.exists(file)) {
            throw new SaveGameException(SaveStatus.MISSING, "Save file does not exist: " + file.getFileName());
        }
        if (!Files.isReadable(file)) {
            throw new SaveGameException(SaveStatus.UNREADABLE, "Save file cannot be read: " + file.getFileName());
        }

        try (ObjectInputStream input = new SaveGameObjectInputStream(file)) {
            Object object = input.readObject();
            if (object instanceof SaveFile saveFile) {
                return saveFile;
            }
            throw new SaveGameException(
                    SaveStatus.CORRUPTED,
                    "This save file has invalid content.",
                    "Unexpected serialized type: " + object.getClass().getName());
        } catch (InvalidClassException e) {
            throw new SaveGameException(
                    SaveStatus.INCOMPATIBLE,
                    "This save file was created by an incompatible version.",
                    e.getMessage(),
                    e);
        } catch (ClassNotFoundException e) {
            throw new SaveGameException(
                    SaveStatus.INCOMPATIBLE,
                    "This save file contains unknown data.",
                    e.getMessage(),
                    e);
        } catch (IOException | RuntimeException e) {
            throw new SaveGameException(
                    SaveStatus.CORRUPTED,
                    "This save file is corrupted or unreadable.",
                    e.getMessage(),
                    e);
        }
    }

    private void validateFormatVersion(int formatVersion) throws SaveGameException {
        if (formatVersion != SaveGamePersistence.FORMAT_VERSION) {
            throw new SaveGameException(
                    SaveStatus.INCOMPATIBLE,
                    "Unsupported save format version: " + formatVersion + ".",
                    "Supported format version is " + SaveGamePersistence.FORMAT_VERSION);
        }
    }

    private void ensureSaveDirectoryExists() throws SaveGameException {
        try {
            Files.createDirectories(saveDirectory);
        } catch (IOException e) {
            throw new SaveGameException(
                    SaveStatus.UNREADABLE,
                    "Could not create save directory.",
                    e.getMessage(),
                    e);
        }
    }

    private Path resolveSaveFile(String saveName) throws SaveGameException {
        String safeBaseName = safeFileBaseName(saveName);
        Path target = saveDirectory.resolve(safeBaseName + SAVE_EXTENSION).normalize();
        if (!target.startsWith(saveDirectory.normalize())) {
            throw new SaveGameException(SaveStatus.INVALID, "Save name resolves outside the save directory.");
        }
        return target;
    }

    private Path resolveExistingSaveId(String saveId) throws SaveGameException {
        if (saveId == null || saveId.isBlank()) {
            throw new SaveGameException(SaveStatus.INVALID, "No save was selected.");
        }
        if (saveId.contains("/") || saveId.contains("\\") || !saveId.toLowerCase(Locale.ROOT).endsWith(SAVE_EXTENSION)) {
            throw new SaveGameException(SaveStatus.INVALID, "Invalid save file id.");
        }
        try {
            Path resolved = saveDirectory.resolve(saveId).normalize();
            if (!resolved.startsWith(saveDirectory.normalize())) {
                throw new SaveGameException(SaveStatus.INVALID, "Invalid save file id.");
            }
            if (!Files.exists(resolved)) {
                throw new SaveGameException(SaveStatus.MISSING, "Save file does not exist: " + saveId);
            }
            return resolved;
        } catch (InvalidPathException e) {
            throw new SaveGameException(SaveStatus.INVALID, "Invalid save file id.", e.getMessage(), e);
        }
    }

    private String validateSaveName(String saveName) throws SaveGameException {
        if (saveName == null || saveName.isBlank()) {
            throw new SaveGameException(SaveStatus.INVALID, "Save name cannot be blank.");
        }
        return saveName.trim();
    }

    private String safeFileBaseName(String saveName) throws SaveGameException {
        String safeName = validateSaveName(saveName)
                .replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_")
                .replaceAll("\\s+", " ")
                .replaceAll("^\\.+", "")
                .trim();
        if (safeName.isBlank()) {
            throw new SaveGameException(SaveStatus.INVALID, "Save name must contain at least one usable character.");
        }
        if (safeName.length() > MAX_SAFE_FILE_NAME_LENGTH) {
            safeName = safeName.substring(0, MAX_SAFE_FILE_NAME_LENGTH).trim();
        }
        return safeName;
    }

    private Instant readLastModified(Path file) {
        try {
            return Files.getLastModifiedTime(file).toInstant();
        } catch (IOException e) {
            return null;
        }
    }

    private String displayNameFromFile(Path file) {
        String fileName = file.getFileName().toString();
        if (fileName.toLowerCase(Locale.ROOT).endsWith(SAVE_EXTENSION)) {
            return fileName.substring(0, fileName.length() - SAVE_EXTENSION.length());
        }
        return fileName;
    }

    record SaveFile(
            int formatVersion,
            String saveName,
            long savedAtEpochMillis,
            SavedGameState state
    ) implements Serializable {
        private static final long serialVersionUID = 1L;
    }

    private static class SaveGameObjectInputStream extends ObjectInputStream {
        SaveGameObjectInputStream(Path file) throws IOException {
            super(Files.newInputStream(file));
        }

        @Override
        protected Class<?> resolveClass(ObjectStreamClass descriptor) throws IOException, ClassNotFoundException {
            return switch (descriptor.getName()) {
                case "com.transporttycoon.MainApp$SavedGameState" -> SavedGameState.class;
                case "com.transporttycoon.MainApp$TileState" -> TileState.class;
                case "com.transporttycoon.MainApp$CityState" -> CityState.class;
                case "com.transporttycoon.MainApp$FacilityState" -> FacilityState.class;
                case "com.transporttycoon.MainApp$RouteState" -> RouteState.class;
                case "com.transporttycoon.MainApp$StopState" -> StopState.class;
                case "com.transporttycoon.MainApp$GarageState" -> GarageState.class;
                case "com.transporttycoon.MainApp$VehicleState" -> VehicleState.class;
                default -> super.resolveClass(descriptor);
            };
        }
    }
}
