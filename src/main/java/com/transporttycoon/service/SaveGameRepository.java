package com.transporttycoon.service;

import java.util.List;

import com.transporttycoon.MainApp;

/**
 * Storage boundary for saved games.
 */
public interface SaveGameRepository {
    List<SaveGamePersistence.SaveEntry> listSaves() throws SaveGamePersistence.SaveGameException;

    SaveGamePersistence.SaveEntry save(String saveName, MainApp.SavedGameState state)
            throws SaveGamePersistence.SaveGameException;

    MainApp.SavedGameState load(String saveId) throws SaveGamePersistence.SaveGameException;
}
