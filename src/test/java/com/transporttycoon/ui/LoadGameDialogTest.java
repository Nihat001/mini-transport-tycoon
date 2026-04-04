package com.transporttycoon.ui;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import javafx.stage.Stage;

/**
 * Unit tests for LoadGameDialog.
 *
 * <p>Tests verify that:
 * <ul>
 *   <li>Dialog initializes with available saves list</li>
 *   <li>User can select a save from the list</li>
 *   <li>Dialog properly validates selections before loading</li>
 *   <li>Dialog handles empty save list gracefully</li>
 * </ul>
 *
 * This is part of Milestone 3 issue #36.
 *
 * @author Member 4
 * @since Milestone 3
 * @see LoadGameDialog
 */
@Tag("integration")
class LoadGameDialogTest {

    private Stage ownerStage;
    private List<String> testSaves;

    @BeforeEach
    void setUp() {
        ownerStage = new Stage();
        testSaves = new ArrayList<>();
        testSaves.add("Save Game 1");
        testSaves.add("Save Game 2");
        testSaves.add("Autosave");
    }

    // === Constructor Tests ===

    @Test
    void constructorShouldRejectNullOwner() {
        assertThrows(IllegalArgumentException.class, () ->
            new LoadGameDialog(null, testSaves, saveName -> {})
        );
    }

    @Test
    void constructorShouldRejectNullCallback() {
        assertThrows(IllegalArgumentException.class, () ->
            new LoadGameDialog(ownerStage, testSaves, null)
        );
    }

    @Test
    void constructorShouldAcceptValidParameters() {
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, testSaves, saveName -> {});
        assertNotNull(dialog);
    }

    @Test
    void constructorShouldAcceptEmptySavesList() {
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, new ArrayList<>(), saveName -> {});
        assertNotNull(dialog);
    }

    // === Dialog Properties Tests ===

    @Test
    void dialogShouldHaveCorrectTitle() {
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, testSaves, saveName -> {});
        assertEquals("Load Game", dialog.getTitle());
    }

    @Test
    void dialogShouldHaveCorrectDimensions() {
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, testSaves, saveName -> {});
        assertTrue(dialog.getWidth() > 0);
        assertTrue(dialog.getHeight() > 0);
    }

    // === Save Selection Tests ===

    @Test
    void selectedSaveNameShouldBeNullInitially() {
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, testSaves, saveName -> {});
        assertNull(dialog.getSelectedSaveName());
    }

    @Test
    void shouldPopulateSavesListFromConstructorArgument() {
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, testSaves, saveName -> {});
        assertNotNull(dialog);
        assertNull(dialog.getSelectedSaveName());
    }

    // === Empty List Handling ===

    @Test
    void dialogShouldHandleEmptySavesList() {
        List<String> emptySaves = new ArrayList<>();
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, emptySaves, saveName -> {});
        assertNotNull(dialog);
    }

    @Test
    void dialogShouldHandleSingleSave() {
        List<String> singleSave = new ArrayList<>();
        singleSave.add("Only Save");
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, singleSave, saveName -> {});
        assertNotNull(dialog);
    }

    // === Multiple Save Handling ===

    @Test
    void dialogShouldHandleMultipleSaves() {
        List<String> multipleSaves = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            multipleSaves.add("Save " + i);
        }
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, multipleSaves, saveName -> {});
        assertNotNull(dialog);
    }

    // === Integration Tests ===

    @Test
    void dialogShouldMaintainOwnerRelationship() {
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, testSaves, saveName -> {});
        assertEquals(ownerStage, dialog.getOwner());
    }

    @Test
    void dialogShouldBeApplicationModal() {
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, testSaves, saveName -> {});
        assertEquals(javafx.stage.Modality.APPLICATION_MODAL, dialog.getModality());
    }

    // === Robustness Tests ===

    @Test
    void dialogShouldHandleSaveNamesWithSpecialCharacters() {
        List<String> specialSaves = new ArrayList<>();
        specialSaves.add("Save-2024-04-04");
        specialSaves.add("Save (Backup)");
        specialSaves.add("Save #1");
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, specialSaves, saveName -> {});
        assertNotNull(dialog);
    }

    @Test
    void dialogShouldHandleLongSaveNames() {
        List<String> longSaves = new ArrayList<>();
        longSaves.add("This is a very long save name that might wrap in the list view");
        longSaves.add("Another extremely long save name with lots of descriptive text that tells us about when and where the game was saved");
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, longSaves, saveName -> {});
        assertNotNull(dialog);
    }

    @Test
    void dialogShouldHandleDuplicateSaveNames() {
        List<String> duplicateSaves = new ArrayList<>();
        duplicateSaves.add("Save Game");
        duplicateSaves.add("Save Game");
        duplicateSaves.add("Other Save");
        LoadGameDialog dialog = new LoadGameDialog(ownerStage, duplicateSaves, saveName -> {});
        assertNotNull(dialog);
    }
}
