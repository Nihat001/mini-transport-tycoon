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
import javafx.scene.control.TextField;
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

    private ListView<String> existingSavesList;
    private TextField saveNameField;
    private Label messageLabel;
    private List<String> existingSaveNames;
    private String selectedSaveName;

    @FunctionalInterface
    public interface SaveHandler {
        boolean save(String saveName);
    }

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
        initialize(owner, existingSaveNames, saveName -> {
            onSaveConfirmed.accept(saveName);
            return true;
        });
    }

    public SaveGameDialog(Stage owner,
                         List<String> existingSaveNames,
                         SaveHandler onSaveConfirmed,
                         boolean keepOpenOnFailure) {
        if (owner == null || onSaveConfirmed == null) {
            throw new IllegalArgumentException("Owner and callback cannot be null");
        }
        initialize(owner, existingSaveNames, onSaveConfirmed);
    }

    private void initialize(
            Stage owner,
            List<String> existingSaveNames,
            SaveHandler onSaveConfirmed
    ) {
        this.existingSaveNames = existingSaveNames != null ? List.copyOf(existingSaveNames) : List.of();
        initOwner(owner);
        initModality(Modality.APPLICATION_MODAL);
        setTitle("Save Game");
        setWidth(500);
        setHeight(400);

        // Left panel: Existing saves list
        Label existingSavesLabel = new Label("Existing Saves:");
        existingSavesLabel.setStyle("-fx-font-weight: bold;");

        existingSavesList = new ListView<>();
        existingSavesList.getItems().addAll(this.existingSaveNames);
        existingSavesList.setPrefHeight(250);
        existingSavesList.setPlaceholder(new Label("No saved games found."));

        existingSavesList.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, selected) -> {
            String selectedSave = existingSavesList.getSelectionModel().getSelectedItem();
            if (selectedSave != null) {
                selectedSaveName = selectedSave;
                saveNameField.setText(selectedSave);
                messageLabel.setText("Selected existing save. Saving will overwrite it after confirmation.");
            }
        });

        VBox leftPanel = new VBox(8, existingSavesLabel, existingSavesList);
        leftPanel.setPadding(new Insets(12));
        leftPanel.setStyle("-fx-border-right: 1px solid #cccccc;");

        // Right panel: Save name input and confirmation
        Label newSaveLabel = new Label("Save Name:");
        newSaveLabel.setStyle("-fx-font-weight: bold;");

        saveNameField = new TextField();
        saveNameField.setPromptText("Enter save name");
        saveNameField.setPrefWidth(220);
        saveNameField.textProperty().addListener((obs, oldValue, newValue) -> {
            selectedSaveName = null;
            if (newValue != null && !newValue.equals(existingSavesList.getSelectionModel().getSelectedItem())) {
                existingSavesList.getSelectionModel().clearSelection();
            }
        });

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
        if (this.existingSaveNames.isEmpty()) {
            messageLabel.setText("No existing saves yet. Enter a new save name.");
        }

        saveButton.setOnAction(event -> {
            String saveName = saveNameField.getText() != null ? saveNameField.getText().trim() : "";
            String validationError = validateSaveName(saveName);
            if (validationError != null) {
                messageLabel.setText(validationError);
                return;
            }

            if (existingSaveNameMatches(saveName)) {
                boolean confirmOverwrite = showConfirmationDialog(owner,
                    "Overwrite Save",
                    "A save already exists with the name: " + saveName + "\n\nOverwrite it?");
                if (!confirmOverwrite) {
                    messageLabel.setText("Save cancelled.");
                    return;
                }
            }

            boolean saved = onSaveConfirmed.save(saveName);
            if (saved) {
                selectedSaveName = saveName;
                messageLabel.setText("Game saved: " + saveName);
                close();
            } else {
                messageLabel.setText("Save failed. Check the warning and try again.");
            }
        });

        cancelButton.setOnAction(event -> {
            selectedSaveName = null;
            close();
        });

        HBox buttonBox = new HBox(10, saveButton, cancelButton);
        buttonBox.setPadding(new Insets(8));

        VBox rightPanel = new VBox(12, instructionsLabel, newSaveLabel, saveNameField, messageLabel, buttonBox);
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

    private String validateSaveName(String saveName) {
        if (saveName == null || saveName.isBlank()) {
            return "Please enter a save name.";
        }
        if (saveName.contains("/") || saveName.contains("\\") || saveName.contains("..")) {
            return "Save name cannot contain folder paths.";
        }
        return null;
    }

    private boolean existingSaveNameMatches(String saveName) {
        return existingSaveNames.stream().anyMatch(existing -> existing.equalsIgnoreCase(saveName));
    }
}
