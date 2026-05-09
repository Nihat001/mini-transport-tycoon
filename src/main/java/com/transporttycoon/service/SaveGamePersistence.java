package com.transporttycoon.service;

import java.time.Instant;
import java.util.List;

import com.transporttycoon.MainApp;

/**
 * Application-facing save/load service.
 */
public class SaveGamePersistence {
    public static final int FORMAT_VERSION = 1;

    private final SaveGameRepository repository;

    public SaveGamePersistence(SaveGameRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("Repository cannot be null");
        }
        this.repository = repository;
    }

    public static SaveGamePersistence defaultLocation() {
        return new SaveGamePersistence(MySqlSaveGameRepository.fromEnvironment());
    }

    public static SaveGamePersistence defaultDatabase() {
        return defaultLocation();
    }

    public SaveEntry save(String saveName, MainApp.SavedGameState state) throws SaveGameException {
        SaveGameStateValidator.validate(state);
        return repository.save(saveName, state);
    }

    public MainApp.SavedGameState load(SaveEntry saveEntry) throws SaveGameException {
        if (saveEntry == null) {
            throw new SaveGameException(SaveStatus.INVALID, "No save was selected.");
        }
        if (!saveEntry.loadable()) {
            throw new SaveGameException(saveEntry.status(), saveEntry.problem(), saveEntry.technicalDetails());
        }
        return loadById(saveEntry.id());
    }

    public MainApp.SavedGameState loadById(String saveId) throws SaveGameException {
        MainApp.SavedGameState state = repository.load(saveId);
        SaveGameStateValidator.validate(state);
        return state;
    }

    public List<SaveEntry> listSaves() throws SaveGameException {
        return repository.listSaves();
    }

    public boolean hasSaves() throws SaveGameException {
        return listSaves().stream().anyMatch(SaveEntry::loadable);
    }

    public record SaveEntry(
            String id,
            String saveName,
            Instant lastModified,
            SaveStatus status,
            String problem,
            String technicalDetails
    ) {
        public boolean loadable() {
            return status == SaveStatus.VALID;
        }
    }

    public enum SaveStatus {
        VALID("Ready"),
        CORRUPTED("Corrupted"),
        INVALID("Invalid"),
        INCOMPATIBLE("Incompatible"),
        UNREADABLE("Unreadable"),
        MISSING("Missing");

        private final String displayName;

        SaveStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public static class SaveGameException extends Exception {
        private final SaveStatus status;
        private final String technicalDetails;

        public SaveGameException(String message) {
            this(SaveStatus.INVALID, message, "");
        }

        public SaveGameException(String message, Throwable cause) {
            this(SaveStatus.UNREADABLE, message, cause != null ? cause.getMessage() : "", cause);
        }

        public SaveGameException(SaveStatus status, String message) {
            this(status, message, "");
        }

        public SaveGameException(SaveStatus status, String message, String technicalDetails) {
            super(message);
            this.status = status != null ? status : SaveStatus.INVALID;
            this.technicalDetails = technicalDetails != null ? technicalDetails : "";
        }

        public SaveGameException(SaveStatus status, String message, String technicalDetails, Throwable cause) {
            super(message, cause);
            this.status = status != null ? status : SaveStatus.INVALID;
            this.technicalDetails = technicalDetails != null ? technicalDetails : "";
        }

        public SaveStatus status() {
            return status;
        }

        public String getTechnicalDetails() {
            return technicalDetails;
        }
    }
}
