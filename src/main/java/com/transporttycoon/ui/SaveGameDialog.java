package com.transporttycoon.ui;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Dialog for saving the current game state to a named save slot.
 *
 * <p>Allows the user to:
 * <ul>
 *   <li>Enter a new save name or select an existing save to overwrite</li>
 *   <li>View a list of existing saves</li>
 *   <li>Confirm or cancel the save operation</li>
 * </ul>
 *
 * This is part of Milestone 3 issue #35.
 *
 * @author Member 4
 * @since Milestone 3
 * @see com.transporttycoon.MainApp
 */
public class SaveGameDialog extends Stage {

    private final TextInputDialog nameInputDialog;
    private final ListView<String> existingSavesList;
    private final Label messageLabel;
    private String selectedSaveName;

    /**
     * Creates a save game dialog.
     *
     * @param owner              parent window owner
     * @param existingSaveNames  list of already saved game names
     * @param onSaveConfirmed    callback invoked with save name when user confirms save
     */
    public SaveGameDialog(Stage owner,
                         List<String> existingSaveNames,
                         Consumer<String> onSaveConfirmed) {
        if (owner == null || onSaveConfirmed == null) {
            throw new IllegalArgumentException("Owner and callback cannot be null");
        }

        initOwner(owner);
        initModality(Modality.APPLICATION_MODAL);
        setTitle("Save Game");
        setWidth(500);
        setHeight(400);

        // Left panel: Existing saves list
        Label existingSavesLabel = new Label("Existing Saves:");
        existingSavesLabel.setStyle("-fx-font-weight: bold;");

        existingSavesList = new ListView<>();
        existingSavesList.getItems().addAll(existingSaveNames);
        existingSavesList.setPrefHeight(250);

        // Clicking on an existing save fills in the name field
        existingSavesList.setOnMouseClicked(event -> {
            String selected = existingSavesList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                selectedSaveName = selected;
            }
        });

        VBox leftPanel = new VBox(8, existingSavesLabel, existingSavesList);
        leftPanel.setPadding(new Insets(12));
        leftPanel.setStyle("-fx-border-right: 1px solid #cccccc;");

        // Right panel: Save name input and confirmation
        Label newSaveLabel = new Label("Save Name:");
        newSaveLabel.setStyle("-fx-font-weight: bold;");

        nameInputDialog = new TextInputDialog();
        nameInputDialog.setTitle("Save Game");
        nameInputDialog.setHeaderText("Enter a name for this save:");
        nameInputDialog.setContentText("Save name:");

        Label instructionsLabel = new Label(
            "Enter a new save name or select an existing save to overwrite."
        );
        instructionsLabel.setWrapText(true);
        instructionsLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #666666;");

        Button saveButton = new Button("Save");
        saveButton.setPrefWidth(100);
        Button cancelButton = new Button("Cancel");
        cancelButton.setPrefWidth(100);

        messageLabel = new Label();
        messageLabel.setWrapText(true);
        messageLabel.setStyle("-fx-font-size: 11px;");

        saveButton.setOnAction(event -> {
            String saveName;

            if (selectedSaveName != null && !selectedSaveName.isEmpty()) {
                // User selected an existing save - confirm overwrite
                saveName = selectedSaveName;
                boolean confirmOverwrite = showConfirmationDialog(owner,
                    "Overwrite Save",
                    "A save already exists with the name: " + saveName + "\n\nOverwrite it?");
                if (!confirmOverwrite) {
                    messageLabel.setText("Save cancelled.");
                    return;
                }
            } else {
                // Prompt for new save name
                Optional<String> nameResult = promptForSaveName(owner);
                if (nameResult.isEmpty()) {
                    messageLabel.setText("Save name required.");
                    return;
                }
                saveName = nameResult.get();
            }

            // Validate save name
            if (saveName.trim().isEmpty()) {
                messageLabel.setText("Save name cannot be empty.");
                return;
            }

            // Invoke callback with confirmed save name
            onSaveConfirmed.accept(saveName);
            messageLabel.setText("Game saved: " + saveName);
            close();
        });

        cancelButton.setOnAction(event -> {
            selectedSaveName = null;
            close();
        });

        HBox buttonBox = new HBox(10, saveButton, cancelButton);
        buttonBox.setPadding(new Insets(8));

        VBox rightPanel = new VBox(12, instructionsLabel, newSaveLabel, messageLabel, buttonBox);
        rightPanel.setPadding(new Insets(12));
        VBox.setVgrow(messageLabel, Priority.ALWAYS);

        // Main layout
        HBox mainLayout = new HBox(0, leftPanel, rightPanel);
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        setScene(new Scene(mainLayout));
    }

    /**
     * Gets the save name selected or entered by the user.
     *
     * @return the save name, or null if no name was selected/entered
     */
    public String getSelectedSaveName() {
        return selectedSaveName;
    }

    /**
     * Prompts the user for a new save name via a simple dialog.
     *
     * @param owner the parent stage
     * @return Optional containing the save name, or empty if cancelled
     */
    private Optional<String> promptForSaveName(Stage owner) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.initOwner(owner);
        dialog.setTitle("Save Game");
        dialog.setHeaderText("Enter a save name:");
        dialog.setContentText("Save name:");
        return dialog.showAndWait();
    }

    /**
     * Shows a confirmation dialog to the user.
     *
     * @param owner     the parent stage
     * @param title     the dialog title
     * @param message   the confirmation message
     * @return true if user confirms, false if user cancels
     */
    private boolean showConfirmationDialog(Stage owner, String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.initOwner(owner);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        Optional<javafx.scene.control.ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == javafx.scene.control.ButtonType.OK;
    }
}
