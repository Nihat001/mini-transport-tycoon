package com.transporttycoon;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.ui.MapView;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Main JavaFX application class for the Transport Tycoon project.
 * <p>
 * This application implements the main window layout required for Milestone 2 issue #16.
 * It provides basic top status, left tool controls, center map placeholder, and right info pane.
 * </p>
 */
public class MainApp extends Application {

    /**
     * JavaFX application entry point.
     *
     * @param stage the primary stage for this application
     */
    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();

        Label titleLabel = new Label("Mini Transport Tycoon");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        Label moneyLabel = new Label("Money: $100000");

        HBox topBar = new HBox(20, titleLabel, moneyLabel);
        topBar.setPadding(new Insets(10));

        VBox toolBar = new VBox(10,
                new Button("Build Road"),
                new Button("Build Bridge"),
                new Button("Place Stop"),
                new Button("Place Garage"),
                new Button("Select Tool")
        );
        toolBar.setPadding(new Insets(10));
        toolBar.setStyle("-fx-border-color: gray; -fx-background-color: #f0f0f0;");

        // Create a sample game map (placeholder)
        GameMap gameMap = new GameMap(20, 15); // 20x15 tiles
        MapView mapView = new MapView();
        mapView.setGameMap(gameMap);

        VBox infoPanel = new VBox(10,
                new Label("Object Info"),
                new Label("Select a tile or object...")
        );
        infoPanel.setPadding(new Insets(10));
        infoPanel.setStyle("-fx-border-color: gray; -fx-background-color: #ffffff;");

        root.setTop(topBar);
        root.setLeft(toolBar);
        root.setCenter(mapView);
        root.setRight(infoPanel);

        Scene scene = new Scene(root, 1200, 700);
        stage.setTitle("Mini Transport Tycoon");
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Standard Java main method to launch the JavaFX application.
     *
     * @param args command-line arguments (not used)
     */
    public static void main(String[] args) {
        launch();
    }
}