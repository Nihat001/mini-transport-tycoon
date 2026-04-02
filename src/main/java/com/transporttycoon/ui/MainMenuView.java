package com.transporttycoon.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Main menu screen for launching core game actions.
 */
public class MainMenuView extends VBox {

    /**
     * Creates the main menu view.
     *
     * @param onNewGame callback for starting a new game
     * @param onLoadGame callback for loading a saved game
     * @param onExit callback for exiting the application
     */
    public MainMenuView(Runnable onNewGame, Runnable onLoadGame, Runnable onExit) {
        if (onNewGame == null || onLoadGame == null || onExit == null) {
            throw new IllegalArgumentException("Main menu callbacks cannot be null");
        }

        setAlignment(Pos.CENTER);
        setSpacing(14);
        setPadding(new Insets(30));
        setStyle("-fx-background-color: linear-gradient(to bottom, #f6f8fb, #e7edf5);");

        Label title = new Label("Mini Transport Tycoon");
        title.setStyle("-fx-font-size: 36px; -fx-font-weight: bold;");

        Button newGameButton = new Button("New Game");
        Button loadGameButton = new Button("Load Game");
        Button exitButton = new Button("Exit");

        newGameButton.setPrefWidth(240);
        loadGameButton.setPrefWidth(240);
        exitButton.setPrefWidth(240);

        newGameButton.setOnAction(event -> onNewGame.run());
        loadGameButton.setOnAction(event -> onLoadGame.run());
        exitButton.setOnAction(event -> onExit.run());

        getChildren().addAll(title, newGameButton, loadGameButton, exitButton);
    }
}
