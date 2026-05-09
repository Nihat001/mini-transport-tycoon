package com.transporttycoon.service;

import java.util.List;

import com.transporttycoon.model.save.SavedGameState;

/**
 * Storage boundary for saved games.
 */
public interface SaveGameRepository {
    List<SaveGamePersistence.SaveEntry> listSaves() throws SaveGamePersistence.SaveGameException;

    SaveGamePersistence.SaveEntry save(String saveName, SavedGameState state)
            throws SaveGamePersistence.SaveGameException;

    SavedGameState load(String saveId) throws SaveGamePersistence.SaveGameException;
}
