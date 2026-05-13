package com.transporttycoon.service;

import java.time.Instant;
import java.util.List;

import com.transporttycoon.model.save.SavedGameState;

/**
 * Application-facing save/load service.
 *
 * <p>This class validates snapshots before they are written and again after
 * they are read. Storage-specific concerns such as file names and directories
 * are delegated to a {@link SaveGameRepository} implementation.</p>
 */
public class SaveGamePersistence {
    /** Current serialized save format version supported by this application. */
    public static final int FORMAT_VERSION = 1;

    private final SaveGameRepository repository;

    /**
     * Creates a persistence facade around a concrete repository.
     *
     * @param repository save repository used for listing, saving, and loading
     * @throws IllegalArgumentException if repository is {@code null}
     */
    public SaveGamePersistence(SaveGameRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("Repository cannot be null");
        }
        this.repository = repository;
    }

    /**
     * Creates a disk-backed persistence service using the default save directory.
     *
     * @return persistence service configured for the user's save directory
     */
    public static SaveGamePersistence defaultLocation() {
        return new SaveGamePersistence(DiskSaveGameRepository.defaultLocation());
    }

    /**
     * Alias for {@link #defaultLocation()} kept for call sites that describe the backing store.
     *
     * @return disk-backed persistence service configured for the default location
     */
    public static SaveGamePersistence defaultDisk() {
        return defaultLocation();
    }

    /**
     * Validates and saves a game snapshot.
     *
     * @param saveName player-facing save name
     * @param state snapshot of the current game state
     * @return metadata for the written save
     * @throws SaveGameException if validation fails or the repository cannot write the save
     */
    public SaveEntry save(String saveName, SavedGameState state) throws SaveGameException {
        SaveGameStateValidator.validate(state);
        return repository.save(saveName, state);
    }

    /**
     * Loads the selected save entry after checking that the repository marked it loadable.
     *
     * @param saveEntry selected save entry from {@link #listSaves()}
     * @return validated saved game state
     * @throws SaveGameException if no entry is selected or the entry is not loadable
     */
    public SavedGameState load(SaveEntry saveEntry) throws SaveGameException {
        if (saveEntry == null) {
            throw new SaveGameException(SaveStatus.INVALID, "No save was selected.");
        }
        if (!saveEntry.loadable()) {
            throw new SaveGameException(saveEntry.status(), saveEntry.problem(), saveEntry.technicalDetails());
        }
        return loadById(saveEntry.id());
    }

    /**
     * Loads a save by repository identifier and validates the resulting snapshot.
     *
     * @param saveId repository-specific save identifier
     * @return validated saved game state
     * @throws SaveGameException if the save cannot be loaded or fails validation
     */
    public SavedGameState loadById(String saveId) throws SaveGameException {
        SavedGameState state = repository.load(saveId);
        SaveGameStateValidator.validate(state);
        return state;
    }

    /**
     * Lists saves available through the configured repository.
     *
     * @return save entries, including invalid entries with status information when available
     * @throws SaveGameException if the repository cannot inspect the save location
     */
    public List<SaveEntry> listSaves() throws SaveGameException {
        return repository.listSaves();
    }

    /**
     * Returns whether at least one listed save is valid and loadable.
     *
     * @return {@code true} when a loadable save exists
     * @throws SaveGameException if saves cannot be listed
     */
    public boolean hasSaves() throws SaveGameException {
        return listSaves().stream().anyMatch(SaveEntry::loadable);
    }

    /**
     * Metadata and validation status for one saved game.
     *
     * @param id repository-specific identifier used for loading
     * @param saveName player-facing save name
     * @param lastModified last modification time, or {@code null} if unavailable
     * @param status high-level loadability status
     * @param problem user-facing problem text for invalid entries
     * @param technicalDetails optional diagnostic details for logs or advanced UI
     */
    public record SaveEntry(
            String id,
            String saveName,
            Instant lastModified,
            SaveStatus status,
            String problem,
            String technicalDetails
    ) {
        /**
         * Returns whether this save can be loaded without an expected validation error.
         *
         * @return {@code true} if {@link #status()} is {@link SaveStatus#VALID}
         */
        public boolean loadable() {
            return status == SaveStatus.VALID;
        }
    }

    /**
     * Coarse status used to explain why a save can or cannot be loaded.
     */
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

        /**
         * Returns a short label suitable for save/load UI.
         *
         * @return display label for this status
         */
        public String getDisplayName() {
            return displayName;
        }
    }

    /**
     * Checked exception used for controlled save/load failures.
     *
     * <p>The status and technical details let the UI show an actionable message
     * while preserving more specific diagnostic information for troubleshooting.</p>
     */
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

        /**
         * Returns the high-level save/load failure category.
         *
         * @return failure status
         */
        public SaveStatus status() {
            return status;
        }

        /**
         * Returns optional implementation-level details about the failure.
         *
         * @return technical details, or an empty string when none are available
         */
        public String getTechnicalDetails() {
            return technicalDetails;
        }
    }
}
