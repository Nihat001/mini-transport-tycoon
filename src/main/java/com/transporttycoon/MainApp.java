package com.transporttycoon;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.tile.PlainTile;
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.engine.EconomyUpdater;
import com.transporttycoon.engine.SimulationEngine;
import com.transporttycoon.engine.SimulationSpeedController;
import com.transporttycoon.engine.VehicleMovementUpdater;
import com.transporttycoon.service.ConstructionCostManager;
import com.transporttycoon.ui.GaragePane;
import com.transporttycoon.ui.MapView;
import com.transporttycoon.ui.ObjectInfoPanel;
import javafx.application.Platform;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Main JavaFX application class for the Transport Tycoon project.
 * <p>
 * This application implements the main window layout required for Milestone 2 issues #16, #18, and #24.
 * It provides basic top status, left tool controls with selectable build tools, center map view, and right info pane.
 * Garage placement is connected from UI to the game map model.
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
    private boolean simulationRunning = false;
    private ObjectInfoPanel infoPanel;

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

        com.transporttycoon.model.player.Player player = new com.transporttycoon.model.player.Player(100000);
        ConstructionCostManager constructionCostManager = new ConstructionCostManager();
        Label moneyLabel = new Label("Money: $" + player.getMoney());
        Runnable refreshMoneyLabel = () -> Platform.runLater(() ->
            moneyLabel.setText("Money: $" + (long) Math.floor(player.getMoney())));

        // Create a sample game map (placeholder)
        GameMap gameMap = new GameMap(20, 15); // 20x15 tiles
        for (int y = 0; y < gameMap.getHeight(); y++) {
            for (int x = 0; x < gameMap.getWidth(); x++) {
                gameMap.setTile(x, y, new PlainTile(x, y));
            }
        }
        MapView mapView = new MapView();
        mapView.setGameMap(gameMap);

        // Collect all vehicles from all garages for the movement updater
        VehicleMovementUpdater movementUpdater = new VehicleMovementUpdater(
                () -> gameMap.getGarages().stream()
                        .flatMap(g -> g.getStoredVehicles().stream())
                        .collect(java.util.stream.Collectors.toList()),
                gameMap);
        SimulationSpeedController speedController = new SimulationSpeedController();

        Button simulationButton = new Button("Start Simulation");
        Label simulationLabel = new Label("Simulation: Paused @ 1x");
        ToggleGroup speedGroup = new ToggleGroup();
        ToggleButton speed1xButton = new ToggleButton("1x");
        ToggleButton speed2xButton = new ToggleButton("2x");
        ToggleButton speed4xButton = new ToggleButton("4x");
        speed1xButton.setToggleGroup(speedGroup);
        speed2xButton.setToggleGroup(speedGroup);
        speed4xButton.setToggleGroup(speedGroup);
        speed1xButton.setSelected(true);
        HBox speedButtons = new HBox(4, speed1xButton, speed2xButton, speed4xButton);

        Runnable refreshSimulationLabel = () -> simulationLabel.setText(
            "Simulation: " + (simulationRunning ? "Running" : "Paused")
                + " @ " + speedController.getSpeedMultiplier() + "x");

        Runnable refreshSpeedButtonStyles = () -> {
            speed1xButton.setStyle(speed1xButton.isSelected() ? "-fx-background-color: lightblue;" : "");
            speed2xButton.setStyle(speed2xButton.isSelected() ? "-fx-background-color: lightblue;" : "");
            speed4xButton.setStyle(speed4xButton.isSelected() ? "-fx-background-color: lightblue;" : "");
        };

        simulationButton.setOnAction(e -> {
            simulationRunning = !simulationRunning;
            simulationButton.setText(simulationRunning ? "Pause Simulation" : "Start Simulation");
            refreshSimulationLabel.run();
        });

        speed1xButton.setOnAction(e -> {
            int multiplier = 1;
            speedController.setSpeedMultiplier(multiplier);
            refreshSpeedButtonStyles.run();
            refreshSimulationLabel.run();
        });
        speed2xButton.setOnAction(e -> {
            int multiplier = 2;
            speedController.setSpeedMultiplier(multiplier);
            refreshSpeedButtonStyles.run();
            refreshSimulationLabel.run();
        });
        speed4xButton.setOnAction(e -> {
            int multiplier = 4;
            speedController.setSpeedMultiplier(multiplier);
            refreshSpeedButtonStyles.run();
            refreshSimulationLabel.run();
        });
        refreshSpeedButtonStyles.run();

        Label hint = new Label("Click a garage on the map (Select Tool) to open it.");
        hint.setStyle("-fx-font-style: italic; -fx-text-fill: #555;");

        HBox topBar = new HBox(20, titleLabel, moneyLabel, simulationButton, new Label("Speed:"), speedButtons, simulationLabel, hint);
        topBar.setPadding(new Insets(10));

        Button selectButton = new Button("Select Tool");
        selectButton.setOnAction(e -> selectTool(BuildTool.SELECT, selectButton));
        selectButton.setStyle("-fx-background-color: lightblue;"); // selected by default

        Button roadButton = new Button("Build Road");
        roadButton.setText("Build Road ($" + (long) constructionCostManager.getRoadConstructionCost() + ")");
        roadButton.setOnAction(e -> selectTool(BuildTool.ROAD, roadButton));

        Button garageButton = new Button("Build Garage");
        garageButton.setText("Build Garage ($" + (long) constructionCostManager.getGarageConstructionCost() + ")");
        garageButton.setOnAction(e -> selectTool(BuildTool.GARAGE, garageButton));

        VBox toolBar = new VBox(10, selectButton, roadButton, garageButton);
        toolBar.setPadding(new Insets(10));
        toolBar.setStyle("-fx-border-color: gray; -fx-background-color: #f0f0f0;");

        infoPanel = new ObjectInfoPanel();

        mapView.setOnTileClick((x, y) -> {
            if (currentTool == BuildTool.SELECT) {
                // Show information about the selected tile
                Tile selectedTile = gameMap.getTile(x, y);
                infoPanel.showTileInfo(selectedTile, gameMap);
                infoPanel.setError("");

                // Check if there's a garage at this position
                boolean garageFound = false;
                for (Garage garage : gameMap.getGarages()) {
                    if (garage.getX() == x && garage.getY() == y) {
                        infoPanel.showGarageInfo(garage);
                        garageFound = true;
                        // Open the garage window for this specific garage
                        Stage garageStage = new Stage();
                        garageStage.setTitle(garage.getName());
                        GaragePane garagePane = new GaragePane(garage, gameMap, player, () -> {
                            refreshMoneyLabel.run();
                            mapView.syncVehiclesFromGarages();
                        }, garageStage);
                        garageStage.setScene(new Scene(garagePane, 340, 420));
                        garageStage.initOwner(stage);
                        garageStage.show();
                        break;
                    }
                }

                if (!garageFound) {
                    infoPanel.setError(""); // Clear any previous error
                }
                return;
            }

            if (currentTool == BuildTool.ROAD) {
                if (!gameMap.canBuildRoad(x, y)) {
                    infoPanel.setError("Cannot build road at " + x + "," + y);
                    return;
                }

                if (!constructionCostManager.chargeRoadConstruction(player)) {
                    infoPanel.setError("Not enough money to build road. Cost: $"
                            + (long) constructionCostManager.getRoadConstructionCost());
                    return;
                }

                gameMap.buildRoad(x, y);
                mapView.refresh();
                refreshMoneyLabel.run();
                infoPanel.setError("");
                infoPanel.setStatus("Built road at " + x + "," + y
                        + " (-$" + (long) constructionCostManager.getRoadConstructionCost() + ")");
                return;
            }

            if (currentTool == BuildTool.GARAGE) {
                if (!gameMap.canPlaceGarage(x, y)) {
                    infoPanel.setError("Cannot place garage at " + x + "," + y);
                    return;
                }

                if (!constructionCostManager.chargeGarageConstruction(player)) {
                    infoPanel.setError("Not enough money to place garage. Cost: $"
                            + (long) constructionCostManager.getGarageConstructionCost());
                    return;
                }

                Garage newGarage = new Garage("Garage " + (gameMap.getGarages().size() + 1), x, y, 5);
                gameMap.placeGarage(newGarage);
                mapView.setGarages(gameMap.getGarages());
                mapView.syncVehiclesFromGarages();
                refreshMoneyLabel.run();
                infoPanel.setError("");
                infoPanel.setStatus("Placed garage at " + x + "," + y
                        + " (-$" + (long) constructionCostManager.getGarageConstructionCost() + ")");
            }
        });

        root.setTop(topBar);
        root.setLeft(toolBar);
        root.setCenter(mapView);
        root.setRight(infoPanel);

        Scene scene = new Scene(root, 1200, 700);
        stage.setTitle("Mini Transport Tycoon");
        stage.setScene(scene);
        SimulationEngine simulationEngine = new SimulationEngine();
        EconomyUpdater economyUpdater = new EconomyUpdater(gameMap::getGarages, player, refreshMoneyLabel);
        simulationEngine.addUpdateListener(deltaSeconds -> {
            if (!simulationRunning) {
                return;
            }
            double scaledDeltaSeconds = speedController.scaleDelta(deltaSeconds);
            economyUpdater.accept(scaledDeltaSeconds);
            movementUpdater.accept(scaledDeltaSeconds);
            mapView.syncVehiclesFromGarages();
        });
        simulationEngine.start();
        stage.setOnCloseRequest(event -> simulationEngine.stop());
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

        infoPanel.setStatus("Mode: " + tool.name());
        infoPanel.setError("");
        infoPanel.clearInfo();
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