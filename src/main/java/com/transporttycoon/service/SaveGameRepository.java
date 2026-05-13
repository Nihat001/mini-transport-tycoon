package com.transporttycoon.service;

import java.util.List;

import com.transporttycoon.model.save.SavedGameState;

/**
 * Storage boundary for saved games.
 *
 * <p>Implementations may store saves on disk, in memory, or in another backing
 * store. The rest of the application uses this interface so save/load UI and
 * state conversion code do not depend on a concrete storage mechanism.</p>
 */
public interface SaveGameRepository {
    /**
     * Lists all saves known to this repository.
     *
     * <p>Entries may include corrupted or otherwise unloadable saves so the UI
     * can show a clear status instead of hiding the file or crashing.</p>
     *
     * @return save entries with repository-specific identifiers and metadata
     * @throws SaveGamePersistence.SaveGameException if the save location cannot be inspected
     */
    List<SaveGamePersistence.SaveEntry> listSaves() throws SaveGamePersistence.SaveGameException;

    /**
     * Stores a validated game snapshot under a player-facing save name.
     *
     * @param saveName player-facing save name; implementations may sanitize it for storage
     * @param state serializable game state to persist
     * @return metadata for the written save
     * @throws SaveGamePersistence.SaveGameException if the name is invalid or storage fails
     */
    SaveGamePersistence.SaveEntry save(String saveName, SavedGameState state)
            throws SaveGamePersistence.SaveGameException;

    /**
     * Loads a previously saved game by repository-specific identifier.
     *
     * @param saveId identifier returned by {@link #listSaves()} or {@link #save(String, SavedGameState)}
     * @return restored serialized game state
     * @throws SaveGamePersistence.SaveGameException if the save is missing, invalid, incompatible, or unreadable
     */
    SavedGameState load(String saveId) throws SaveGamePersistence.SaveGameException;
}
