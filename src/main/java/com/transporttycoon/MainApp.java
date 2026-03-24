package com.transporttycoon;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.ui.GaragePane;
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
 * This application implements the main window layout required for Milestone 2 issues #16 and #18.
 * It provides basic top status, left tool controls with selectable build tools, center map view, and right info pane.
 * </p>
 */
public class MainApp extends Application {

    /**
     * Enumeration of available build tools.
     */
    private enum BuildTool {
        SELECT, ROAD, GARAGE
    }

    private BuildTool currentTool = BuildTool.SELECT;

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

        Button showGarageButton = new Button("Garage Window");
        showGarageButton.setOnAction(e -> {
            Stage garageStage = new Stage();
            garageStage.setTitle("Garage Management");
            GaragePane garagePane = new GaragePane();
            Scene garageScene = new Scene(garagePane, 320, 280);
            garageStage.setScene(garageScene);
            garageStage.initOwner(stage);
            garageStage.show();
        });

        HBox topBar = new HBox(20, titleLabel, moneyLabel, showGarageButton);
        topBar.setPadding(new Insets(10));

        Button selectButton = new Button("Select Tool");
        selectButton.setOnAction(e -> selectTool(BuildTool.SELECT, selectButton));
        selectButton.setStyle("-fx-background-color: lightblue;"); // selected by default

        Button roadButton = new Button("Build Road");
        roadButton.setOnAction(e -> selectTool(BuildTool.ROAD, roadButton));

        Button garageButton = new Button("Build Garage");
        garageButton.setOnAction(e -> selectTool(BuildTool.GARAGE, garageButton));

        VBox toolBar = new VBox(10, selectButton, roadButton, garageButton);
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
     * Selects a build tool and updates the UI to reflect the selection.
     *
     * @param tool the tool to select
     * @param selectedButton the button that was clicked
     */
    private void selectTool(BuildTool tool, Button selectedButton) {
        currentTool = tool;
        // Reset all button styles
        for (var node : ((VBox) selectedButton.getParent()).getChildren()) {
            if (node instanceof Button btn) {
                btn.setStyle("");
            }
        }
        // Highlight selected button
        selectedButton.setStyle("-fx-background-color: lightblue;");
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