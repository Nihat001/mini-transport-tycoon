package com.transporttycoon.ui;

import java.util.List;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Dialog for loading a previously saved game state.
 *
 * <p>Allows the user to:
 * <ul>
 *   <li>View a list of all available saved games</li>
 *   <li>Select a save to load</li>
 *   <li>Confirm or cancel the load operation</li>
 * </ul>
 *
 * This is part of Milestone 3 issue #36.
 *
 * @author Member 4
 * @since Milestone 3
 * @see com.transporttycoon.MainApp
 */
public class LoadGameDialog extends Stage {

    private final ListView<String> savesList;
    private final Label messageLabel;
    private String selectedSaveName;

    /**
     * Creates a load game dialog.
     *
     * @param owner              parent window owner
     * @param availableSaveNames list of available saved game names
     * @param onLoadConfirmed    callback invoked with save name when user confirms load
     */
    public LoadGameDialog(Stage owner,
                         List<String> availableSaveNames,
                         Consumer<String> onLoadConfirmed) {
        if (owner == null || onLoadConfirmed == null) {
            throw new IllegalArgumentException("Owner and callback cannot be null");
        }

        initOwner(owner);
        initModality(Modality.APPLICATION_MODAL);
        setTitle("Load Game");
        setWidth(450);
        setHeight(400);

        // Title and instructions
        Label titleLabel = new Label("Select a game to load:");
        titleLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        Label instructionsLabel = new Label(
            "Select a saved game from the list below and click Load to continue playing."
        );
        instructionsLabel.setWrapText(true);
        instructionsLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #666666;");

        // Status/message label (initialize early so it can be used in event handlers)
        messageLabel = new Label();
        messageLabel.setWrapText(true);
        messageLabel.setStyle("-fx-font-size: 11px;");

        // Available saves list
        savesList = new ListView<>();
        savesList.getItems().addAll(availableSaveNames);
        savesList.setPrefHeight(250);

        // Cache the selected save when user clicks
        savesList.setOnMouseClicked(event -> {
            String selected = savesList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                selectedSaveName = selected;
                messageLabel.setText("Selected: " + selected);
            }
        });

        // Action buttons
        Button loadButton = new Button("Load");
        loadButton.setPrefWidth(100);
        Button cancelButton = new Button("Cancel");
        cancelButton.setPrefWidth(100);

        loadButton.setOnAction(event -> {
            if (selectedSaveName == null || selectedSaveName.isEmpty()) {
                messageLabel.setText("Please select a save to load.");
                return;
            }

            // Invoke callback with confirmed save name
            onLoadConfirmed.accept(selectedSaveName);
            close();
        });

        cancelButton.setOnAction(event -> {
            selectedSaveName = null;
            close();
        });

        HBox buttonBox = new HBox(10, loadButton, cancelButton);
        buttonBox.setPadding(new Insets(12, 0, 0, 0));

        // Main layout
        VBox mainLayout = new VBox(12,
            titleLabel,
            instructionsLabel,
            savesList,
            messageLabel,
            buttonBox
        );
        mainLayout.setPadding(new Insets(16));
        VBox.setVgrow(savesList, Priority.ALWAYS);
        VBox.setVgrow(messageLabel, Priority.ALWAYS);

        setScene(new Scene(mainLayout));
    }

    /**
     * Gets the save name selected by the user.
     *
     * @return the save name, or null if no save was selected
     */
    public String getSelectedSaveName() {
        return selectedSaveName;
    }
}
