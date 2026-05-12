package com.transporttycoon;

import java.util.ArrayList;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import com.transporttycoon.engine.BankruptcyUpdater;
import com.transporttycoon.engine.DeliveryRewardConnector;
import com.transporttycoon.engine.DemandUpdater;
import com.transporttycoon.engine.EconomyUpdater;
import com.transporttycoon.engine.RouteEconomyTracker;
import com.transporttycoon.engine.SimulationEngine;
import com.transporttycoon.engine.SimulationSpeedController;
import com.transporttycoon.engine.VehicleMovementUpdater;
import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.road.BridgeManager;
import com.transporttycoon.model.road.BridgeType;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.save.SavedGameState;
import com.transporttycoon.model.tile.BridgeTile;
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.model.tile.WaterTile;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.service.ConstructionCostManager;
import com.transporttycoon.service.DeliveryIncomeCalculator;
import com.transporttycoon.service.MapGenerationService;
import com.transporttycoon.service.SaveGamePersistence;
import com.transporttycoon.service.SaveGamePersistence.SaveEntry;
import com.transporttycoon.service.SaveGamePersistence.SaveGameException;
import com.transporttycoon.service.SaveGameRestoreService;
import com.transporttycoon.service.SaveGameStateCaptureService;
import com.transporttycoon.ui.GaragePane;
import com.transporttycoon.ui.LoadGameDialog;
import com.transporttycoon.ui.LoadGameDialog.SaveListItem;
import com.transporttycoon.ui.MainMenuView;
import com.transporttycoon.ui.MapView;
import com.transporttycoon.ui.Minimap;
import com.transporttycoon.ui.ObjectInfoPanel;
import com.transporttycoon.ui.RouteEconomyDialog;
import com.transporttycoon.ui.SaveGameDialog;
import com.transporttycoon.ui.UIStyles;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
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
        SELECT, ROAD, GARAGE, STOP, DEMOLISH, UPGRADE
    }

    /**
     * Preset grid sizes for starting a new game.
     */
    private enum MapSizePreset {
        SMALL("Small (64 x 64)", 64, 64),
        MEDIUM("Medium (128 x 128)", 128, 128),
        BIG("Big (256 x 256)", 256, 256),
        LARGE("Large (512 x 512)", 512, 512);

        private final String label;
        private final int width;
        private final int height;

        MapSizePreset(String label, int width, int height) {
            this.label = label;
            this.width = width;
            this.height = height;
        }

        public int getWidth() {
            return width;
        }

        public int getHeight() {
            return height;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private BuildTool currentTool = BuildTool.SELECT;
    private static final long SIMULATION_UI_REFRESH_INTERVAL_NANOS = 66_000_000L;
    private static final DateTimeFormatter SAVE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private boolean simulationRunning = false;
    private ObjectInfoPanel infoPanel;
    private SimulationEngine activeSimulationEngine;
    private final MapGenerationService mapGenerationService = new MapGenerationService();
    private final SaveGamePersistence saveGamePersistence = SaveGamePersistence.defaultDisk();
    private final SaveGameStateCaptureService saveGameStateCaptureService = new SaveGameStateCaptureService();
    private final SaveGameRestoreService saveGameRestoreService = new SaveGameRestoreService();

    /**
     * JavaFX application entry point.
     *
     * @param stage the primary stage for this application
     */
    @Override
    public void start(Stage stage) {
        stage.setTitle("Mini Transport Tycoon");
        stage.setOnCloseRequest(event -> stopActiveSimulationEngine());

        showMainMenu(stage);
        stage.show();
    }

    private void showMainMenu(Stage stage) {
        MainMenuView mainMenuView = new MainMenuView(
                () -> {
                    Optional<MapSizePreset> sizePreset = promptMapSize(stage);
                    if (sizePreset.isEmpty()) {
                        return;
                    }

                    Scene gameScene = createGameScene(
                            stage,
                            null,
                            sizePreset.get().getWidth(),
                            sizePreset.get().getHeight());
                    stage.setScene(gameScene);
                    stage.setTitle("Mini Transport Tycoon - Game");
                },
                () -> showLoadGameDialog(stage),
                stage::close
        );

        stage.setScene(new Scene(mainMenuView, 1000, 700));
    }

    private Scene createGameScene(Stage stage, SavedGameState initialState, int mapWidth, int mapHeight) {
        stopActiveSimulationEngine();
        currentTool = BuildTool.SELECT;
        simulationRunning = false;
        AtomicBoolean gameOver = new AtomicBoolean(false);

        BorderPane root = new BorderPane();

        Label titleLabel = new Label("Mini Transport Tycoon");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        Player player = new Player(initialState != null ? initialState.playerMoney() : 10000);
        ConstructionCostManager constructionCostManager = new ConstructionCostManager();
        Label moneyLabel = new Label("Money: $" + player.getMoney());
        Runnable refreshMoneyLabel = () -> {
            Runnable updateMoneyLabel = () ->
                    moneyLabel.setText("Money: $" + (long) Math.floor(player.getMoney()));
            if (Platform.isFxApplicationThread()) {
                updateMoneyLabel.run();
            } else {
                Platform.runLater(updateMoneyLabel);
            }
        };

        GameMap gameMap = initialState != null
                ? saveGameRestoreService.restoreGameMap(initialState)
            : mapGenerationService.generateMap(mapWidth, mapHeight);

        BridgeManager bridgeManager = new BridgeManager(gameMap);

        MapView mapView = new MapView();
        mapView.setGameMap(gameMap);
        mapView.setGarages(gameMap.getGarages());
        mapView.syncVehiclesFromGarages();

        Minimap minimap = new Minimap();
        minimap.setGameMap(gameMap);
        minimap.setVehicles(gameMap.getGarages().stream()
                .flatMap(g -> g.getStoredVehicles().stream())
                .collect(Collectors.toList()));

        Runnable refreshMinimapViewport = () -> {
            MapView.ViewportTileBounds viewport = mapView.getViewportTileBounds();
            minimap.setViewPort(viewport.x(), viewport.y(), viewport.width(), viewport.height());
        };

        minimap.setOnMinimapClick((x, y) -> {
            mapView.centerOnTile(x + 0.5, y + 0.5);
            mapView.setSelectedTile(x, y);
            refreshMinimapViewport.run();
            if (infoPanel != null) {
                infoPanel.setStatus("Navigated to (" + x + ", " + y + ") via minimap");
            }
        });

        final double[] lastPanDragX = new double[] {Double.NaN};
        final double[] lastPanDragY = new double[] {Double.NaN};
        mapView.setOnMousePressed(e -> {
            if (e.isSecondaryButtonDown() || e.isMiddleButtonDown()) {
                lastPanDragX[0] = e.getSceneX();
                lastPanDragY[0] = e.getSceneY();
                mapView.requestFocus();
                e.consume();
            }
        });
        mapView.setOnMouseDragged(e -> {
            if (Double.isNaN(lastPanDragX[0]) || !(e.isSecondaryButtonDown() || e.isMiddleButtonDown())) {
                return;
            }

            double deltaX = e.getSceneX() - lastPanDragX[0];
            double deltaY = e.getSceneY() - lastPanDragY[0];
            lastPanDragX[0] = e.getSceneX();
            lastPanDragY[0] = e.getSceneY();

            mapView.panBy(deltaX, deltaY);
            refreshMinimapViewport.run();
            e.consume();
        });
        mapView.setOnMouseReleased(e -> {
            lastPanDragX[0] = Double.NaN;
            lastPanDragY[0] = Double.NaN;
        });

        mapView.setOnVehicleClick(vehicle -> {
            if (gameOver.get()) {
                return;
            }
            infoPanel.showVehicleInfo(vehicle);
            infoPanel.setError("");
        });

        RouteEconomyTracker routeEconomyTracker = new RouteEconomyTracker();
        DeliveryRewardConnector deliveryRewardConnector = new DeliveryRewardConnector(
            player,
            new DeliveryIncomeCalculator(),
            refreshMoneyLabel,
            gameMap,
            routeEconomyTracker);

        // Collect all vehicles from all garages for the movement updater
        VehicleMovementUpdater movementUpdater = new VehicleMovementUpdater(
                () -> gameMap.getGarages().stream()
                        .flatMap(g -> g.getStoredVehicles().stream())
                        .collect(Collectors.toList()),
            gameMap,
            VehicleMovementUpdater.DEFAULT_DWELL_SECONDS,
            (vehicle, stop, travelledDistanceTiles) ->
                    deliveryRewardConnector.onStopArrival(vehicle, stop, travelledDistanceTiles));
        movementUpdater.setOnNoPathFound(msg ->
                Platform.runLater(() -> showAlert(
                        stage,
                        Alert.AlertType.WARNING,
                        "No Path Found",
                        "Vehicle cannot reach its destination",
                        msg)));
        SimulationSpeedController speedController = new SimulationSpeedController();
        if (initialState != null) {
            speedController.setSpeedMultiplier(normalizeSimulationSpeed(initialState.simulationSpeedMultiplier()));
            simulationRunning = initialState.simulationRunning();
        }
        EconomyUpdater economyUpdater = new EconomyUpdater(gameMap::getGarages, player, () -> {});
        DemandUpdater demandUpdater = new DemandUpdater(gameMap::getCities);

        // Create menu bar
        MenuBar menuBar = new MenuBar();
        Menu fileMenu = new Menu("File");
        MenuItem saveMenuItem = new MenuItem("Save Game");
        MenuItem loadMenuItem = new MenuItem("Load Game");
        MenuItem exitMenuItem = new MenuItem("Exit to Main Menu");
        fileMenu.getItems().addAll(saveMenuItem, loadMenuItem, new javafx.scene.control.SeparatorMenuItem(), exitMenuItem);
        menuBar.getMenus().add(fileMenu);

        // Simulation controls with consistent styling (M3-34)
        Button simulationButton = new Button("▶ Start Simulation");
        simulationButton.setStyle(UIStyles.STYLE_BUTTON_PRIMARY);

        Label simulationStatusIcon = new Label("⏸");
        simulationStatusIcon.setStyle(UIStyles.STYLE_LABEL_MUTED);

        Label simulationLabel = new Label("Paused @ 1x");
        simulationLabel.setStyle(UIStyles.STYLE_LABEL_MUTED);
        ToggleGroup speedGroup = new ToggleGroup();
        ToggleButton speed1xButton = new ToggleButton("1x");
        ToggleButton speed2xButton = new ToggleButton("2x");
        ToggleButton speed4xButton = new ToggleButton("4x");
        speed1xButton.setToggleGroup(speedGroup);
        speed2xButton.setToggleGroup(speedGroup);
        speed4xButton.setToggleGroup(speedGroup);
        switch (speedController.getSpeedMultiplier()) {
            case 2 -> speed2xButton.setSelected(true);
            case 4 -> speed4xButton.setSelected(true);
            default -> speed1xButton.setSelected(true);
        }
        HBox speedButtons = new HBox(UIStyles.SPACING_SMALL, speed1xButton, speed2xButton, speed4xButton);
        Button[] buildButtons = new Button[6];

        // Enhanced simulation status refresh (M3-33)
        Runnable refreshSimulationDisplay = () -> {
            boolean running = simulationRunning;
            int speed = speedController.getSpeedMultiplier();

            if (running) {
                simulationButton.setText("⏸ Pause Simulation");
                simulationButton.setStyle(UIStyles.STYLE_BUTTON_WARNING);
                simulationStatusIcon.setText("▶");
                simulationStatusIcon.setStyle(UIStyles.getSimulationStatusStyle(true));
                simulationLabel.setText("Running @ " + speed + "x");
                simulationLabel.setStyle(UIStyles.getSimulationStatusStyle(true));
            } else {
                simulationButton.setText("▶ Start Simulation");
                simulationButton.setStyle(UIStyles.STYLE_BUTTON_PRIMARY);
                simulationStatusIcon.setText("⏸");
                simulationStatusIcon.setStyle(UIStyles.getSimulationStatusStyle(false));
                simulationLabel.setText("Paused @ " + speed + "x");
                simulationLabel.setStyle(UIStyles.getSimulationStatusStyle(false));
            }
        };

        Runnable refreshEconomyPanel = () -> {
            if (infoPanel == null) {
                return;
            }
            Runnable updateEconomyPanel = () -> {
                double routeRevenue = 0.0;
                double routeRunningCost = 0.0;
                int routeDeliveries = 0;
                for (RouteEconomyTracker.RouteEconomySnapshot snapshot : routeEconomyTracker.getSnapshots()) {
                    routeRevenue += snapshot.revenue();
                    routeRunningCost += snapshot.runningCost();
                    routeDeliveries += snapshot.deliveries();
                }
                infoPanel.setRouteEconomyValues(
                        player.getMoney(),
                        routeRevenue,
                        routeRunningCost,
                        routeRevenue - routeRunningCost,
                        routeDeliveries,
                        player.isBankrupt());
            };
            if (Platform.isFxApplicationThread()) {
                updateEconomyPanel.run();
            } else {
                Platform.runLater(updateEconomyPanel);
            }
        };

        Runnable triggerGameOver = () -> {
            if (!gameOver.compareAndSet(false, true)) {
                return;
            }

            Platform.runLater(() -> {
                simulationRunning = false;
                refreshSimulationDisplay.run();

                simulationButton.setDisable(true);
                speed1xButton.setDisable(true);
                speed2xButton.setDisable(true);
                speed4xButton.setDisable(true);

                for (Button buildButton : buildButtons) {
                    if (buildButton != null) {
                        buildButton.setDisable(true);
                    }
                }

                infoPanel.setError("Game Over: You are bankrupt.");
                infoPanel.setStatus("Load a save or return to main menu.");
                refreshEconomyPanel.run();

                showAlert(
                        stage,
                        Alert.AlertType.WARNING,
                        "Game Over",
                        "Bankruptcy",
                        "Your company has gone bankrupt.\nLoad a save or return to the main menu.");
            });
        };

        Runnable checkBankruptcy = () -> {
            if (player.isBankrupt()) {
                triggerGameOver.run();
            }
        };

        Runnable refreshSpeedButtonStyles = () -> {
            speed1xButton.setStyle(speed1xButton.isSelected() ? UIStyles.STYLE_BUTTON_SELECTED : UIStyles.STYLE_BUTTON_DEFAULT);
            speed2xButton.setStyle(speed2xButton.isSelected() ? UIStyles.STYLE_BUTTON_SELECTED : UIStyles.STYLE_BUTTON_DEFAULT);
            speed4xButton.setStyle(speed4xButton.isSelected() ? UIStyles.STYLE_BUTTON_SELECTED : UIStyles.STYLE_BUTTON_DEFAULT);
        };

        saveMenuItem.setOnAction(e -> {
            SaveGameDialog saveDialog = new SaveGameDialog(stage, loadExistingSaveNames(stage), saveName -> {
                try {
                    if (saveName == null || saveName.trim().isEmpty()) {
                        infoPanel.setError("Save name cannot be empty");
                        return;
                    }
                    if (saveName.trim().length() > 50) {
                        infoPanel.setError("Save name too long (max 50 characters)");
                        return;
                    }
                    saveGamePersistence.save(
                            saveName.trim(),
                            saveGameStateCaptureService.capture(
                                    gameMap,
                                    player,
                                    simulationRunning,
                                    speedController.getSpeedMultiplier()));
                    infoPanel.setError("");
                    infoPanel.setStatus("Saved game: " + saveName.trim());
                } catch (SaveGameException ex) {
                    infoPanel.setError("Could not save game: " + ex.getMessage());
                    showAlert(stage, Alert.AlertType.ERROR, "Save Game", "Save failed", ex.getMessage());
                } catch (Exception ex) {
                    infoPanel.setError("Unexpected error saving game: " + ex.getMessage());
                    showAlert(stage, Alert.AlertType.ERROR, "Save Game", "Unexpected Error", "Failed to save: " + ex.getMessage());
                }
            });
            saveDialog.showAndWait();
        });

        loadMenuItem.setOnAction(e -> showLoadGameDialog(stage));

        exitMenuItem.setOnAction(e -> {
            stopActiveSimulationEngine();
            showMainMenu(stage);
            stage.setTitle("Mini Transport Tycoon");
        });

        // Simulation button with status feedback (M3-33)
        simulationButton.setOnAction(e -> {
            if (gameOver.get()) {
                infoPanel.setError("Game Over: You are bankrupt.");
                return;
            }

            checkBankruptcy.run();
            if (gameOver.get()) {
                return;
            }

            simulationRunning = !simulationRunning;
            refreshSimulationDisplay.run();
            refreshSpeedButtonStyles.run();
            refreshSimulationDisplay.run();
            if (simulationRunning) {
                infoPanel.setStatus("Simulation speed: 1x (Normal)");
            }
        });
        speed2xButton.setOnAction(e -> {
            if (gameOver.get()) {
                return;
            }
            speedController.setSpeedMultiplier(2);
            refreshSpeedButtonStyles.run();
            refreshSimulationDisplay.run();
            if (simulationRunning) {
                infoPanel.setStatus("Simulation speed: 2x (Fast)");
            }
        });
        speed4xButton.setOnAction(e -> {
            if (gameOver.get()) {
                return;
            }
            speedController.setSpeedMultiplier(4);
            refreshSpeedButtonStyles.run();
            refreshSimulationDisplay.run();
            if (simulationRunning) {
                infoPanel.setStatus("Simulation speed: 4x (Very Fast)");
            }
        });
        refreshSpeedButtonStyles.run();
        refreshSimulationDisplay.run();

        Label hint = new Label("Click a garage on the map (Select Tool) to open it.");
        hint.setStyle("-fx-font-style: italic; -fx-text-fill: #555;");

        // Status bar with improved simulation controls (M3-33)
        HBox simulationControlBox = new HBox(8, simulationStatusIcon, simulationButton, new Label("Speed:"), speedButtons, simulationLabel);
        simulationControlBox.setStyle("-fx-alignment: center-left;");
        HBox statusBar = new HBox(14, titleLabel, moneyLabel, simulationControlBox, hint);
        statusBar.setPadding(new Insets(10));

        VBox topLayout = new VBox(menuBar, statusBar);

        Button selectButton = new Button("Select Tool");
        selectButton.setOnAction(e -> selectTool(BuildTool.SELECT, selectButton));
        selectButton.setStyle("-fx-background-color: lightblue;"); // selected by default

        Button roadButton = new Button("Build Road");
        roadButton.setText("Build Road ($" + (long) constructionCostManager.getRoadConstructionCost() + ")");
        roadButton.setOnAction(e -> selectTool(BuildTool.ROAD, roadButton));

        Button garageButton = new Button("Build Garage");
        garageButton.setText("Build Garage ($" + (long) constructionCostManager.getGarageConstructionCost() + ")");
        garageButton.setOnAction(e -> selectTool(BuildTool.GARAGE, garageButton));

        Button stopButton = new Button("Build Stop");
        stopButton.setText("Build Stop ($" + (long) constructionCostManager.getStopConstructionCost() + ")");
        stopButton.setOnAction(e -> selectTool(BuildTool.STOP, stopButton));

        Button demolishButton = new Button("Demolish");
        demolishButton.setOnAction(e -> selectTool(BuildTool.DEMOLISH, demolishButton));

        Button upgradeButton = new Button("Upgrade Bridge");
        upgradeButton.setOnAction(e -> selectTool(BuildTool.UPGRADE, upgradeButton));

        buildButtons[0] = selectButton;
        buildButtons[1] = roadButton;
        buildButtons[2] = garageButton;
        buildButtons[3] = stopButton;
        buildButtons[4] = demolishButton;
        buildButtons[5] = upgradeButton;

        VBox toolBar = new VBox(10, selectButton, roadButton, garageButton, stopButton, demolishButton, upgradeButton);
        toolBar.setPadding(new Insets(10));
        toolBar.setStyle("-fx-border-color: gray; -fx-background-color: #f0f0f0;");

        infoPanel = new ObjectInfoPanel();
        infoPanel.setOnRouteEconomyDetailsRequested(() ->
                new RouteEconomyDialog(stage, routeEconomyTracker.getSnapshots()).show());
        refreshEconomyPanel.run();

        java.util.function.BiFunction<Integer, Integer, Boolean> attemptBuildRoadAtTile = (x, y) -> {
            Tile clickedTile = gameMap.getTile(x, y);
            if (clickedTile instanceof WaterTile waterTile) {
                if (waterTile.isRiver() && bridgeManager.canBuildBridge(x, y)) {
                    double bridgeCost = BridgeManager.BRIDGE_COST;
                    if (player.getMoney() < bridgeCost) {
                        infoPanel.setError("Not enough money for bridge. Cost: $" + (long) bridgeCost);
                        return false;
                    }
                    bridgeManager.buildBridge(x, y, player);
                    mapView.refresh();
                    refreshMoneyLabel.run();
                    refreshEconomyPanel.run();
                    checkBankruptcy.run();
                    if (gameOver.get()) {
                        return true;
                    }
                    infoPanel.setSuccess("Built bridge at " + x + "," + y
                            + " (-$" + (long) bridgeCost + ")");
                    return true;
                }
                infoPanel.setError("Cannot build on " + (waterTile.isRiver() ? "river" : "lake") + " at " + x + "," + y);
                return false;
            }

            if (!gameMap.canBuildRoad(x, y)) {
                infoPanel.setError("Cannot build road at " + x + "," + y);
                return false;
            }

            double terrainCostModifier = gameMap.getTile(x, y).getConstructionCostModifier();
            double actualRoadCost = constructionCostManager.calculateRoadConstructionCost(terrainCostModifier);

            if (!constructionCostManager.chargeRoadConstruction(player, terrainCostModifier)) {
                infoPanel.setError("Not enough money to build road. Cost: $"
                        + (long) Math.ceil(actualRoadCost));
                return false;
            }

            gameMap.buildRoad(x, y);
            mapView.refresh();
            refreshMoneyLabel.run();
            refreshEconomyPanel.run();
            checkBankruptcy.run();
            if (gameOver.get()) {
                return true;
            }
            infoPanel.setSuccess("Built road at " + x + "," + y
                    + " (-$" + (long) Math.ceil(actualRoadCost) + ")");
        Set<String> roadDragVisitedTiles = new HashSet<>();
        java.util.function.BiFunction<Integer, Integer, Boolean> handleRoadDragTile = (x, y) -> {
            // Validate coordinates to prevent crashes
            if (!gameMap.isInsideBounds(x, y)) {
                return false;
            }
            if (currentTool != BuildTool.ROAD || gameOver.get()) {
                return false;
            }

            String tileKey = x + ":" + y;
            if (!roadDragVisitedTiles.add(tileKey)) {
                return true;
            }
            attemptBuildRoadAtTile.apply(x, y);
            return true;
        };

        mapView.setOnTileDragStart((x, y) -> {
            roadDragVisitedTiles.clear();
            return handleRoadDragTile.apply(x, y);
        });
        mapView.setOnTileDrag(handleRoadDragTile::apply);
        mapView.setOnTileDragEnd(roadDragVisitedTiles::clear);

        mapView.setOnTileClick((x, y) -> {
            if (gameOver.get()) {
                infoPanel.setError("Game Over: You are bankrupt.");
                return;
            }

            // Validate coordinates to prevent crashes
            if (!gameMap.isInsideBounds(x, y)) {
                infoPanel.setError("Invalid coordinates: " + x + "," + y + " (outside map bounds)");
                return;
            }

            if (currentTool == BuildTool.SELECT) {
                // Highlight the selected tile
                mapView.setSelectedTile(x, y);

                // Show information about the selected tile
                Tile selectedTile = gameMap.getTile(x, y);
                infoPanel.showTileInfo(selectedTile, gameMap);
                infoPanel.setError("");

                // Check if there's a city at this position.
                boolean cityFound = false;
                for (City city : gameMap.getCities()) {
                    if (city.contains(x, y)) {
                        infoPanel.showCityInfo(city);
                        cityFound = true;
                        break;
                    }
                }
                if (cityFound) {
                    return;
                }

                // Check if there's an industrial facility at this position.
                boolean facilityFound = false;
                for (IndustrialFacility facility : gameMap.getFacilities()) {
                    if (facility.contains(x, y)) {
                        infoPanel.showFacilityInfo(facility);
                        facilityFound = true;
                        break;
                    }
                }
                if (facilityFound) {
                    return;
                }

                // Check if there's a garage at this position
                boolean garageFound = false;
                for (Garage garage : gameMap.getGarages()) {
                    if (garage.getX() == x && garage.getY() == y) {
                        infoPanel.showGarageInfo(garage);
                        garageFound = true;
                        // Open the garage window for this specific garage
                        try {
                            Stage garageStage = new Stage();
                            if (garage.getName() != null) {
                                garageStage.setTitle(garage.getName());
                            } else {
                                garageStage.setTitle("Garage");
                            }
                            GaragePane garagePane = new GaragePane(garage, gameMap, player, () -> {
                                refreshMoneyLabel.run();
                                mapView.syncVehiclesFromGarages();
                                refreshEconomyPanel.run();
                                checkBankruptcy.run();
                            }, garageStage);
                            garageStage.setScene(new Scene(garagePane, 340, 420));
                            garageStage.initOwner(stage);
                            garageStage.show();
                        } catch (Exception e) {
                            infoPanel.setError("Failed to open garage: " + e.getMessage());
                        }
                        break;
                    }
                }

                if (!garageFound) {
                    infoPanel.setError(""); // Clear any previous error
                }
                return;
            }

            if (currentTool == BuildTool.DEMOLISH) {
                mapView.setSelectedTile(x, y);

                if (gameMap.canRemoveStopAt(x, y)) {
                    gameMap.removeStopAt(x, y);
                    mapView.refresh();
                    infoPanel.setSuccess("Removed stop at " + x + "," + y);
                    return;
                }
                if (gameMap.hasStopAt(x, y)) {
                    infoPanel.setError("Cannot demolish stop at " + x + "," + y + " because it is used by a route.");
                    return;
                }

                if (gameMap.canRemoveGarageAt(x, y)) {
                    gameMap.removeGarageAt(x, y);
                    mapView.setGarages(gameMap.getGarages());
                    mapView.syncVehiclesFromGarages();
                    refreshEconomyPanel.run();
                    infoPanel.setSuccess("Removed garage at " + x + "," + y);
                    return;
                }
                if (gameMap.hasGarageAt(x, y)) {
                    infoPanel.setError("Cannot demolish garage at " + x + "," + y + " while it stores vehicles.");
                    return;
                }

                // Try to demolish bridge
                if (bridgeManager.demolishBridge(x, y)) {
                    mapView.refresh();
                    infoPanel.setSuccess("Demolished bridge at " + x + "," + y);
                    return;
                }

                if (gameMap.removeRoad(x, y)) {
                    mapView.refresh();
                    infoPanel.setSuccess("Removed road at " + x + "," + y);
                    return;
                }

                infoPanel.setError("Nothing removable at " + x + "," + y);
                return;
            }

            if (currentTool == BuildTool.ROAD) {
                attemptBuildRoadAtTile.apply(x, y);
                return;
            }

            if (currentTool == BuildTool.GARAGE) {
                if (!gameMap.canPlaceGarage(x, y)) {
                    infoPanel.setError("Cannot place garage at " + x + "," + y);
                    return;
                }

                double terrainCostModifier = gameMap.getTile(x, y).getConstructionCostModifier();
                double actualGarageCost = constructionCostManager.calculateGarageConstructionCost(terrainCostModifier);

                if (!constructionCostManager.chargeGarageConstruction(player, terrainCostModifier)) {
                    infoPanel.setError("Not enough money to place garage. Cost: $"
                            + (long) Math.ceil(actualGarageCost));
                    return;
                }

                Garage newGarage = new Garage("Garage " + (gameMap.getGarages().size() + 1), x, y, 5);
                gameMap.placeGarage(newGarage);
                mapView.setGarages(gameMap.getGarages());
                mapView.syncVehiclesFromGarages();
                refreshMoneyLabel.run();
                refreshEconomyPanel.run();
                checkBankruptcy.run();
                if (gameOver.get()) {
                    return;
                }
                infoPanel.setSuccess("Placed garage at " + x + "," + y
                    + " (-$" + (long) Math.ceil(actualGarageCost) + ")");
            }

            if (currentTool == BuildTool.STOP) {
                if (!gameMap.canPlaceStop(x, y)) {
                    infoPanel.setError("Cannot place stop at " + x + "," + y);
                    return;
                }

                double terrainCostModifier = gameMap.getTile(x, y).getConstructionCostModifier();
                double actualStopCost = constructionCostManager.calculateStopConstructionCost(terrainCostModifier);

                if (!constructionCostManager.chargeStopConstruction(player, terrainCostModifier)) {
                    infoPanel.setError("Not enough money to place stop. Cost: $"
                            + (long) Math.ceil(actualStopCost));
                    return;
                }

                // Generate meaningful stop name based on adjacent city/facility
                Object[] nameAndType = generateStopNameAndType(x, y, gameMap);
                if (nameAndType == null || nameAndType.length < 2) {
                    infoPanel.setError("Failed to generate stop name at " + x + "," + y);
                    return;
                }
                String stopName = (String) nameAndType[0];
                StopType stopType = (StopType) nameAndType[1];
                
                if (stopName == null || stopType == null) {
                    infoPanel.setError("Invalid stop data at " + x + "," + y);
                    return;
                }

                Stop newStop = new Stop("Stop_" + x + "_" + y, stopName, (double)x, (double)y, stopType);
                gameMap.addStop(newStop);
                mapView.refresh();
                refreshMoneyLabel.run();
                refreshEconomyPanel.run();
                checkBankruptcy.run();
                if (gameOver.get()) {
                    return;
                }
                infoPanel.setSuccess("Placed stop at " + x + "," + y
                    + " (-$" + (long) Math.ceil(actualStopCost) + ")");
            }

            if (currentTool == BuildTool.UPGRADE) {
                mapView.setSelectedTile(x, y);

                if (!bridgeManager.hasBridge(x, y)) {
                    infoPanel.setError("No bridge at " + x + "," + y + " to upgrade");
                    return;
                }

                BridgeTile bridge = (BridgeTile) gameMap.getTile(x, y);
                if (bridge == null) {
                    infoPanel.setError("Bridge data missing at " + x + "," + y);
                    return;
                }
                BridgeType currentType = bridge.getBridgeType();
                if (currentType == null) {
                    infoPanel.setError("Bridge type missing at " + x + "," + y);
                    return;
                }
                int spanLength = bridge.getSpanLength();
                
                if (!bridgeManager.canUpgradeBridge(x, y)) {
                    infoPanel.setSuccess("Bridge at " + x + "," + y + " is fully upgraded to STEEL");
                    return;
                }

                // Show upgrade dialog with span-aware cost
                BridgeType nextType = bridgeManager.getNextBridgeType(currentType);
                if (nextType == null) {
                    infoPanel.setError("Cannot determine next upgrade level at " + x + "," + y);
                    return;
                }
                double upgradeCost = bridgeManager.calculateUpgradeCost(currentType, nextType, spanLength);

                Alert upgradeDialog = new Alert(Alert.AlertType.CONFIRMATION);
                upgradeDialog.setTitle("Upgrade Bridge");
                upgradeDialog.setHeaderText("Upgrade Bridge at " + x + "," + y);
                upgradeDialog.setContentText(
                    "Current Level: " + currentType.getDisplayName() + "\n" +
                    "Upgrade to: " + nextType.getDisplayName() + "\n" +
                    "Bridge Span: " + spanLength + " tiles\n" +
                    "Cost: $" + (long) upgradeCost + "\n\n" +
                    "Your Balance: $" + (long) player.getMoney()
                );

                Optional<ButtonType> result = upgradeDialog.showAndWait();
                if (result.isPresent() && result.get() == ButtonType.OK) {
                    if (player.getMoney() < upgradeCost) {
                        infoPanel.setError("Not enough money to upgrade. Cost: $" + (long) upgradeCost);
                        return;
                    }

                    try {
                        bridgeManager.upgradeBridge(x, y, player);
                        mapView.refresh();
                        refreshMoneyLabel.run();
                        refreshEconomyPanel.run();
                        checkBankruptcy.run();
                        if (gameOver.get()) {
                            return;
                        }
                        infoPanel.setSuccess("Upgraded bridge to " + nextType.getDisplayName() 
                            + " (-$" + (long) upgradeCost + ")");
        rightPanel.setPrefWidth(300);
        rightPanel.setMinWidth(280);
        rightPanel.getChildren().addAll(infoPanel, minimap);

        root.setTop(topLayout);
        root.setLeft(toolBar);
        root.setCenter(mapView);
        root.setRight(rightPanel);

        mapView.widthProperty().addListener((obs, oldVal, newVal) -> refreshMinimapViewport.run());
        mapView.heightProperty().addListener((obs, oldVal, newVal) -> refreshMinimapViewport.run());

        AtomicBoolean simulationUiRefreshQueued = new AtomicBoolean(false);
        AtomicLong lastSimulationUiRefreshNanos = new AtomicLong(0L);
        Runnable requestSimulationUiRefresh = () -> {
            long now = System.nanoTime();
            long lastRefresh = lastSimulationUiRefreshNanos.get();
            if (now - lastRefresh < SIMULATION_UI_REFRESH_INTERVAL_NANOS) {
                return;
            }
            if (!lastSimulationUiRefreshNanos.compareAndSet(lastRefresh, now)) {
                return;
            }
            if (!simulationUiRefreshQueued.compareAndSet(false, true)) {
                return;
            }

            Platform.runLater(() -> {
                try {
                    mapView.syncVehicleOverlaysFromGarages();
                    refreshMoneyLabel.run();
                    refreshEconomyPanel.run();
                    MapView.ViewportTileBounds viewport = mapView.getViewportTileBounds();
                    minimap.setVehiclesAndViewPort(gameMap.getGarages().stream()
                            .flatMap(g -> g.getStoredVehicles().stream())
                            .collect(Collectors.toList()),
                            viewport.x(), viewport.y(), viewport.width(), viewport.height());
                } finally {
                    simulationUiRefreshQueued.set(false);
                }
            });
        };

        SimulationEngine simulationEngine = new SimulationEngine();
        BankruptcyUpdater bankruptcyUpdater = new BankruptcyUpdater(player, triggerGameOver);
        simulationEngine.addUpdateListener(deltaSeconds -> {
            if (!simulationRunning || gameOver.get()) {
                return;
            }
            double scaledDeltaSeconds = speedController.scaleDelta(deltaSeconds);
            economyUpdater.accept(scaledDeltaSeconds);
            bankruptcyUpdater.accept(scaledDeltaSeconds);
            if (gameOver.get()) {
                return;
            }
            for (IndustrialFacility facility : gameMap.getFacilities()) {
                facility.applyFacilityTick(scaledDeltaSeconds);
            }
            movementUpdater.accept(scaledDeltaSeconds);
            bankruptcyUpdater.accept(scaledDeltaSeconds);
            demandUpdater.accept(scaledDeltaSeconds);
            requestSimulationUiRefresh.run();
        });
        activeSimulationEngine = simulationEngine;
        simulationEngine.start();

        refreshEconomyPanel.run();
        refreshMinimapViewport.run();
        checkBankruptcy.run();

        Scene scene = new Scene(root, 1200, 700);
        scene.setOnKeyPressed(e -> {
            if (gameOver.get()) {
                return;
            }

            final double keyPanStep = 48.0;
            boolean handled = true;
            switch (e.getCode()) {
                case W, UP -> mapView.panBy(0.0, keyPanStep);
                case S, DOWN -> mapView.panBy(0.0, -keyPanStep);
                case A, LEFT -> mapView.panBy(keyPanStep, 0.0);
                case D, RIGHT -> mapView.panBy(-keyPanStep, 0.0);
                default -> handled = false;
            }

            if (handled) {
                refreshMinimapViewport.run();
                e.consume();
            }
        });

        Platform.runLater(() -> {
            mapView.requestFocus();
            refreshMinimapViewport.run();
        });

        return scene;
    }

    private void showLoadGameDialog(Stage stage) {
        List<SaveEntry> saves;
        try {
            saves = saveGamePersistence.listSaves();
        } catch (SaveGameException e) {
            showAlert(stage, Alert.AlertType.ERROR, "Load Game", "Could not read saved games", e.getMessage());
            return;
        }

        LoadGameDialog loadDialog = new LoadGameDialog(stage, createLoadDialogItems(saves), selectedSave -> {
            try {
                if (selectedSave == null) {
                    showAlert(stage, Alert.AlertType.ERROR, "Load Game", "Invalid Selection", "No save file selected");
                    return;
                }
                SavedGameState state = saveGamePersistence.loadById(selectedSave.id());
                if (state == null) {
                    showAlert(stage, Alert.AlertType.ERROR, "Load Game", "Corrupted Save", "Save file contains no data");
                    return;
                }
                Scene loadedScene = createGameScene(stage, state, state.width(), state.height());
                stage.setScene(loadedScene);
                stage.setTitle("Mini Transport Tycoon - Game");
            } catch (SaveGameException e) {
                showAlert(stage, Alert.AlertType.ERROR, "Load Game", "Could not load save", e.getMessage());
            } catch (Exception e) {
                showAlert(stage, Alert.AlertType.ERROR, "Load Game", "Unexpected Error", "Failed to load save: " + e.getMessage());
            }
        }, true);
        loadDialog.showAndWait();
    }

    private List<String> loadExistingSaveNames(Stage stage) {
        try {
            return saveGamePersistence.listSaves().stream()
                    .map(SaveEntry::saveName)
                    .toList();
        } catch (SaveGameException e) {
            showAlert(stage, Alert.AlertType.ERROR, "Save Game", "Could not read existing saves", e.getMessage());
            return List.of();
        }
    }

    private List<SaveListItem> createLoadDialogItems(List<SaveEntry> saves) {
        return saves.stream()
                .map(save -> new SaveListItem(
                        save.id(),
                        save.saveName(),
                        save.loadable(),
                        save.problem(),
                        save.status().getDisplayName(),
                        formatSaveDisplayText(save)))
                .toList();
    }

    private String formatSaveDisplayText(SaveEntry save) {
        String timestamp = save.lastModified() != null
                ? SAVE_TIME_FORMATTER.format(save.lastModified())
                : "Unknown time";
        if (save.loadable()) {
            return save.saveName() + "\nUpdated: " + timestamp;
        }
        return save.saveName() + "\nStatus: " + save.status().getDisplayName()
                + "    Updated: " + timestamp;
    }

    private int normalizeSimulationSpeed(int speedMultiplier) {
        return switch (speedMultiplier) {
            case 2 -> 2;
            case 4 -> 4;
            default -> 1;
        };
    }

    private Optional<MapSizePreset> promptMapSize(Stage stage) {
        ChoiceDialog<MapSizePreset> dialog = new ChoiceDialog<>(MapSizePreset.MEDIUM, MapSizePreset.values());
        dialog.initOwner(stage);
        dialog.setTitle("New Game");
        dialog.setHeaderText("Select map size");
        dialog.setContentText("Map size:");
        return dialog.showAndWait();
    }

    private void showAlert(Stage stage, Alert.AlertType alertType, String title, String header, String content) {
        Alert alert = new Alert(alertType);
        alert.initOwner(stage);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        // Position the dialog near the top of the owner window
        alert.setOnShown(e -> {
            if (stage != null) {
                alert.setX(stage.getX() + (stage.getWidth()  - alert.getWidth())  / 2);
                alert.setY(stage.getY() + 40);
            }
        });
        alert.showAndWait();
    }

    /**
     * Generates a meaningful stop name based on adjacent cities/facilities and determines its type.
     * Returns an array: [stopName (String), stopType (StopType)]
     */
    private Object[] generateStopNameAndType(int x, int y, GameMap map) {
        if (map == null) {
            return new Object[]{"Stop at (" + x + ", " + y + ")", StopType.NEUTRAL};
        }
        
        String stopName = "Stop at (" + x + ", " + y + ")";
        StopType stopType = StopType.NEUTRAL;
        
        // Check if adjacent to any city
        if (map.getCities() != null) {
            for (City city : map.getCities()) {
                if (city != null && isAdjacentTo(x, y, city.getStartX(), city.getStartY(), city.getWidth(), city.getHeight())) {
                    String cityName = city.getName();
                    if (cityName != null && !cityName.trim().isEmpty()) {
                        stopName = cityName + "'s Stop";
                        stopType = StopType.DEMAND;
                        break;
                    }
                }
            }
        }
        
        // Check if adjacent to any facility (takes priority over city)
        if (map.getFacilities() != null) {
            for (IndustrialFacility facility : map.getFacilities()) {
                if (facility != null && isAdjacentTo(x, y, facility.getStartX(), facility.getStartY(), facility.getWidth(), facility.getHeight())) {
                    String facilityName = facility.getName();
                    if (facilityName != null && !facilityName.trim().isEmpty()) {
                        stopName = facilityName + "'s Stop";
                        stopType = (facility.getProducedGoods() != null && !facility.getProducedGoods().isEmpty()) ? StopType.SUPPLY : StopType.DEMAND;
                        break;
                    }
                }
            }
        }
        
        return new Object[]{stopName, stopType};
    }
    
    /**
     * Check if a point (x, y) is adjacent to a rectangular area.
     */
    private boolean isAdjacentTo(int x, int y, int startX, int startY, int width, int height) {
        // Validate dimensions to prevent crashes
        if (width <= 0 || height <= 0) {
            return false;
        }
        
        // Check all 8 adjacent tiles
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                int checkX = x + dx;
                int checkY = y + dy;
                
                if (checkX >= startX && checkX < startX + width &&
                    checkY >= startY && checkY < startY + height) {
                    return true;
                }
            }
        }
        return false;
    }

    private void stopActiveSimulationEngine() {
        if (activeSimulationEngine != null) {
            activeSimulationEngine.stop();
            activeSimulationEngine = null;
        }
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
