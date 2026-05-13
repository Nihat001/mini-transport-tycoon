package com.transporttycoon.ui;

import com.transporttycoon.engine.PathFinder;
import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.engine.SimulationClock;
import com.transporttycoon.model.vehicle.Bus;
import com.transporttycoon.model.vehicle.Truck;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleType;
import com.transporttycoon.model.vehicle.VehicleVariant;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * UI panel for a specific garage showing its vehicles and allowing vehicle purchase
 * and route assignment.
 *
 * <p>Open this panel by clicking a garage tile on the map while the Select Tool is active.</p>
 */
public class GaragePane extends VBox {

    private final Garage garage;
    private final GameMap gameMap;
    private final Player player;
    private final Runnable onChanged;
    private final Stage ownerStage;
    private final SimulationClock simulationClock;

    private final ListView<String> vehicleListView;
    private final Label messageLabel;
    private final Label capacityLabel;
    private VBox purchaseBox;
    private Vehicle selectedVehicle;  // Track the vehicle selected in the list
    private Button sellVehicleBtn;     // Make sell button a class field for access in listeners

    /**
     * Creates a garage panel scoped to a single garage.
     *
     * @param garage     the garage this panel manages
     * @param gameMap    the game map (used to look up other garages for route creation)
     * @param player     the current player (for money checks)
     * @param onChanged  callback invoked after any change (vehicle bought, route assigned)
     * @param ownerStage the parent window used to anchor dialogs
     */
    public GaragePane(Garage garage, GameMap gameMap, Player player,
                      Runnable onChanged, SimulationClock simulationClock, Stage ownerStage) {
        this.garage = garage;
        this.gameMap = gameMap;
        this.player = player;
        this.onChanged = onChanged;
        this.ownerStage = ownerStage;
        this.simulationClock = simulationClock;

        setPadding(new Insets(12));
        setSpacing(10);

        Label title = new Label(garage.getName());
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        capacityLabel = new Label();
        updateCapacityLabel();

        Label vehiclesTitle = new Label("Vehicles:");
        vehiclesTitle.setStyle("-fx-font-weight: bold;");

        vehicleListView = new ListView<>();
        vehicleListView.setPrefHeight(280);
        vehicleListView.setStyle("-fx-font-family: monospace; -fx-font-size: 11px;");
        refreshVehicleList();

        Button newVehicleBtn = new Button("New Vehicle");
        newVehicleBtn.setOnAction(e -> togglePurchaseBox());

        purchaseBox = buildPurchaseBox();
        purchaseBox.setVisible(false);
        purchaseBox.setManaged(false);

        Button assignRouteBtn = new Button("Assign Route to Vehicle");
        assignRouteBtn.setOnAction(e -> openImprovedRouteAssignDialog());

        Button editRouteBtn = new Button("Edit Vehicle Route");
        editRouteBtn.setOnAction(e -> openEditRouteDialog());

        Button smokeRouteBtn = new Button("Smoke Route: Mine -> Factory -> City");
        smokeRouteBtn.setOnAction(e -> assignSmokeLogisticsRoute());

        sellVehicleBtn = new Button("Sell Selected Vehicle");
        sellVehicleBtn.setDisable(true);  // Disabled until a vehicle is selected
        sellVehicleBtn.setOnAction(e -> sellSelectedVehicle());

        messageLabel = new Label();
        messageLabel.setWrapText(true);

        // Track selection in the vehicle list - AFTER button is created so we can update it
        vehicleListView.getSelectionModel().selectedIndexProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && newVal.intValue() >= 0) {
                List<Vehicle> vehicles = garage.getStoredVehicles();
                int index = newVal.intValue();
                if (index < vehicles.size()) {
                    selectedVehicle = vehicles.get(index);
                    if (sellVehicleBtn != null) {
                        sellVehicleBtn.setDisable(false);
                    }
                } else {
                    selectedVehicle = null;
                    if (sellVehicleBtn != null) {
                        sellVehicleBtn.setDisable(true);
                    }
                }
            } else {
                selectedVehicle = null;
                if (sellVehicleBtn != null) {
                    sellVehicleBtn.setDisable(true);
                }
            }
        });

        getChildren().addAll(title, capacityLabel, vehiclesTitle, vehicleListView,
                newVehicleBtn, purchaseBox, assignRouteBtn, editRouteBtn, smokeRouteBtn, sellVehicleBtn, messageLabel);

        // Refresh vehicle status every 500 ms so status reflects live simulation
        Timeline liveRefresh = new Timeline(new KeyFrame(Duration.millis(500), e -> {
            refreshVehicleList();
            updateCapacityLabel();
            // Update sell button state based on selection
            sellVehicleBtn.setDisable(selectedVehicle == null);
        }));
        liveRefresh.setCycleCount(Timeline.INDEFINITE);
        liveRefresh.play();
        // Stop the timer when the window is closed
        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) liveRefresh.stop();
        });
    }

    // -------------------------------------------------------------------------
    // Vehicle list
    // -------------------------------------------------------------------------

    private void refreshVehicleList() {
        // Save current selection
        int selectedIndex = vehicleListView.getSelectionModel().getSelectedIndex();
        
        List<String> items = garage.getStoredVehicles().stream()
                .map(this::formatVehicleDisplay)
                .collect(Collectors.toList());
        vehicleListView.getItems().setAll(items);
        
        // Restore selection if it was valid
        if (selectedIndex >= 0 && selectedIndex < vehicleListView.getItems().size()) {
            vehicleListView.getSelectionModel().select(selectedIndex);
        }
    }

    private String formatVehicleDisplay(Vehicle v) {
        StringBuilder sb = new StringBuilder();

        // Header: ID and Type
        sb.append(v.getId()).append(" (").append(v.getType()).append(")\n");

        // Status and Load
        sb.append("  Status: ").append(v.getStatus());
        sb.append("  |  Load: ").append(v.getCurrentLoad()).append("/").append(v.getCapacity());
        sb.append("  |  Cargo: ").append(formatCargo(v));
        if (v.isFull()) {
            sb.append(" [FULL]");
        } else if (v.isEmpty()) {
            sb.append(" [empty]");
        } else {
            int pct = (int) (100.0 * v.getCurrentLoad() / v.getCapacity());
            sb.append(" (").append(pct).append("%)");
        }

        // Position and age
        sb.append("\n  Pos: (").append(String.format("%.1f", v.getPositionX()))
          .append(", ").append(String.format("%.1f", v.getPositionY())).append(")");
        if (v.getPurchaseYear() > 0) {
            int age = Math.max(0, simulationClock.getCurrentDate().getYear() - v.getPurchaseYear());
            sb.append("  |  Age: ").append(age).append(age == 1 ? " year" : " years")
              .append(" (purchased ").append(v.getPurchaseYear()).append(")");
            if (v.isOverAged(simulationClock.getCurrentDate().getYear())) {
                sb.append(" [OVER-AGED - consider selling]");
            }
        }

        // Route info
        if (v.getAssignedRoute() != null) {
            sb.append("  |  Route: ").append(v.getAssignedRoute().getName());
            sb.append("\n  Next: Stop #").append(v.getVehicleStopIndex() + 1)
              .append("/").append(v.getAssignedRoute().getStopCount());

            if (v.getDwellTimeRemaining() > 0) {
                sb.append("  [Waiting: ").append(String.format("%.1f", v.getDwellTimeRemaining())).append("s]");
            } else if (v.hasActivePath()) {
                sb.append("  [Moving]");
            }
        } else {
            sb.append("\n  Route: Not assigned");
        }

        if (v.hasRouteError()) {
            sb.append("\n  Route problem: ").append(v.getRouteErrorMessage());
        }

        // Maintenance cost
        sb.append("\n  Maint: $").append(String.format("%.1f", v.getMaintenanceCost())).append("/unit");

        return sb.toString();
    }

    private String formatCargo(Vehicle vehicle) {
        if (vehicle == null || vehicle.getCargoType() == null || vehicle.isEmpty()) {
            return "-";
        }
        return vehicle.getCargoType().getDisplayName();
    }

    private void updateCapacityLabel() {
        capacityLabel.setText("Capacity: " + garage.getStoredVehicles().size()
                + " / " + garage.getCapacity() + " vehicles");
    }

    // -------------------------------------------------------------------------
    // New vehicle purchase
    // -------------------------------------------------------------------------

    private VBox buildPurchaseBox() {
        // Create separate sections for trucks and buses
        VBox trucksSection = buildVehicleVariantSection("Truck Variants", VehicleVariant.getTruckVariants());
        VBox busesSection = buildVehicleVariantSection("Bus Variants", VehicleVariant.getBusVariants());

        VBox box = new VBox(8, trucksSection, busesSection);
        box.setStyle("-fx-background-color: #f0f0f0; -fx-border-color: #aaa; -fx-padding: 8;");
        return box;
    }

    private VBox buildVehicleVariantSection(String title, VehicleVariant[] variants) {
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-weight: bold;");

        VBox variantsBox = new VBox(4);
        for (VehicleVariant variant : variants) {
            HBox variantRow = new HBox(6);
            Label variantLabel = new Label(variant.getDisplayName() + 
                    " - Speed: " + variant.getSpeed() + 
                    ", Capacity: " + variant.getCapacity() +
                    " ($" + (int) variant.getPurchaseCost() + ")");
            variantLabel.setStyle("-fx-font-size: 11px;");
            
            Button buyBtn = new Button("Buy");
            buyBtn.setPrefWidth(60);
            buyBtn.setOnAction(e -> buyVehicle(variant));
            
            variantRow.getChildren().addAll(variantLabel, buyBtn);
            variantsBox.getChildren().add(variantRow);
        }

        return new VBox(4, titleLabel, variantsBox);
    }

    private void togglePurchaseBox() {
        boolean show = !purchaseBox.isVisible();
        purchaseBox.setVisible(show);
        purchaseBox.setManaged(show);
    }

    private void buyVehicle(VehicleVariant variant) {
        if (!garage.canAcceptVehicle()) {
            messageLabel.setText("Garage is full!");
            return;
        }
        double cost = variant.getPurchaseCost();
        if (player.getMoney() < cost) {
            messageLabel.setText("Not enough money. Need $" + (int) cost
                    + ", have $" + (int) player.getMoney() + ".");
            return;
        }
        String id = variant.getCategory().name() + "-" + (System.currentTimeMillis() % 100000);
        // Place vehicle at tile centre (+0.5) so movement starts correctly
        Vehicle vehicle = variant.getCategory() == VehicleType.TRUCK
                ? new Truck(id, variant, garage.getX() + 0.5, garage.getY() + 0.5)
                : new Bus(id, variant, garage.getX() + 0.5, garage.getY() + 0.5);
        vehicle.setPurchaseYear(simulationClock.getCurrentDate().getYear());
        garage.addVehicle(vehicle);
        player.spendMoney(cost);
        messageLabel.setText(variant.getDisplayName() + " purchased for $" + (int) cost + ".");
        refreshVehicleList();
        updateCapacityLabel();
        if (onChanged != null) onChanged.run();
    }

    // -------------------------------------------------------------------------
    // Route assignment dialog (improved for stop-based routes)
    // -------------------------------------------------------------------------

    private void openImprovedRouteAssignDialog() {
        List<Vehicle> vehicles = garage.getStoredVehicles();
        if (vehicles.isEmpty()) {
            messageLabel.setText("No vehicles in this garage.");
            return;
        }

        List<StopCandidate> stopCandidates = collectStopCandidates();

        if (stopCandidates.size() < 2) {
            messageLabel.setText("Need at least 2 locations (garage, city, facility, or stop) to create a route.");
            return;
        }

        Stage dialog = new Stage();
        dialog.initOwner(ownerStage);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Build Route — " + garage.getName());

        // Vehicle selection
        ComboBox<Vehicle> vehicleCombo = new ComboBox<>(FXCollections.observableArrayList(vehicles));
        vehicleCombo.setPromptText("Select vehicle");
        vehicleCombo.setPrefWidth(280);

        // Route name input
        TextField routeNameField = new TextField();
        routeNameField.setPromptText("Enter route name (optional)");
        routeNameField.setPrefWidth(280);

        // Stop selection
        ComboBox<StopCandidate> stopCombo = new ComboBox<>(FXCollections.observableArrayList(stopCandidates));
        stopCombo.setPromptText("Select stop to add");
        stopCombo.setPrefWidth(220);

        // List of selected stops
        ListView<String> stopListView = new ListView<>();
        stopListView.setPrefHeight(150);
        List<Stop> selectedStops = new ArrayList<>();

        Label stopCountLabel = new Label("Stops: 0");

        // Add stop button
        Button addStopBtn = new Button("Add");
        addStopBtn.setOnAction(e -> {
            StopCandidate candidate = stopCombo.getValue();
            if (candidate == null) return;

            Stop stop = candidate.toRouteStop(selectedStops.size());
            selectedStops.add(stop);

            String typeLabel = candidate.locationType;
            if (candidate.type == StopType.SUPPLY) typeLabel += " (Supply)";
            else if (candidate.type == StopType.DEMAND) typeLabel += " (Demand)";

            stopListView.getItems().add((selectedStops.size()) + ". " + candidate.name + " [" + typeLabel + "]");
            stopCountLabel.setText("Stops: " + selectedStops.size());
            stopCombo.setValue(null);
        });

        // Remove selected stop button
        Button removeStopBtn = new Button("Remove Selected");
        removeStopBtn.setOnAction(e -> {
            int selectedIndex = stopListView.getSelectionModel().getSelectedIndex();
            if (selectedIndex >= 0 && selectedIndex < selectedStops.size()) {
                selectedStops.remove(selectedIndex);
                refreshStopListView(stopListView, selectedStops);
                stopCountLabel.setText("Stops: " + selectedStops.size());
            }
        });

        // Clear all stops button
        Button clearStopsBtn = new Button("Clear All");
        clearStopsBtn.setOnAction(e -> {
            selectedStops.clear();
            stopListView.getItems().clear();
            stopCountLabel.setText("Stops: 0");
        });

        // Circular route checkbox
        CheckBox circularCheck = new CheckBox("Circular route (returns to start)");

        // Message label
        Label dialogMsg = new Label();
        dialogMsg.setWrapText(true);

        // Assign button
        Button assignBtn = new Button("Assign Route");
        assignBtn.setOnAction(e -> {
            Vehicle v = vehicleCombo.getValue();
            if (v == null) { dialogMsg.setText("Please select a vehicle."); return; }
            if (selectedStops.size() < 2) { dialogMsg.setText("Add at least 2 stops to create a route."); return; }

            String reachError = validateRouteReachability(
                    selectedStops, garage.getX(), garage.getY());
            if (reachError != null) {
                dialogMsg.setStyle("-fx-text-fill: red;");
                dialogMsg.setText(reachError);
                return;
            }

            String routeId = "R-" + System.currentTimeMillis();
            String routeName = routeNameField.getText().trim();
            if (routeName.isEmpty()) {
                routeName = generateRouteName(selectedStops);
            }

            Route route = new Route(routeId, routeName, circularCheck.isSelected());
            for (Stop stop : selectedStops) {
                route.addStop(stop);
            }

            v.setAssignedRoute(route);
            gameMap.addRoute(route);

            refreshVehicleList();
            if (onChanged != null) onChanged.run();
            dialog.close();
        });

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setOnAction(e -> dialog.close());

        // Build layout
        VBox layout = new VBox(10);
        layout.setPadding(new Insets(14));

        layout.getChildren().addAll(
            new Label("Vehicle:"), vehicleCombo,
            new Label("Route Name:"), routeNameField,
            new Label("Add Stops (in order):"),
            new HBox(8, stopCombo, addStopBtn),
            new Label("Route Stops:"),
            stopListView,
            stopCountLabel,
            new HBox(8, removeStopBtn, clearStopsBtn),
            circularCheck,
            new HBox(10, assignBtn, cancelBtn),
            dialogMsg
        );

        dialog.setScene(new Scene(layout, 340, 520));
        dialog.show();
    }

    private void assignSmokeLogisticsRoute() {
        Vehicle truck = garage.getStoredVehicles().stream()
                .filter(vehicle -> vehicle.getType() == VehicleType.TRUCK)
                .filter(vehicle -> vehicle.getAssignedRoute() == null)
                .findFirst()
                .orElseGet(() -> garage.getStoredVehicles().stream()
                        .filter(vehicle -> vehicle.getType() == VehicleType.TRUCK)
                        .findFirst()
                        .orElse(null));

        if (truck == null) {
            messageLabel.setText("Buy a truck in this garage before assigning the smoke route.");
            return;
        }

        IndustrialFacility mine = gameMap.getFacilities().stream()
                .filter(facility -> facility.getProducedGoods().contains(GoodsType.COAL))
                .findFirst()
                .orElse(null);
        IndustrialFacility factory = gameMap.getFacilities().stream()
                .filter(facility -> facility.getConsumedGoods().contains(GoodsType.COAL)
                        && facility.getProducedGoods().contains(GoodsType.CONSUMER_GOODS))
                .findFirst()
                .orElse(null);
        City city = gameMap.getCities().stream()
                .filter(candidate -> candidate.supportsDemandFor(GoodsType.CONSUMER_GOODS))
                .findFirst()
                .orElse(null);

        if (mine == null || factory == null || city == null) {
            messageLabel.setText("Smoke route needs a coal mine, coal-consuming factory, and city.");
            return;
        }

        Route route = new Route("SMOKE-" + System.currentTimeMillis(), "Smoke: Coal -> Factory -> City", false);
        route.addStop(stopForFacility(mine, StopType.SUPPLY));
        route.addStop(stopForFacility(factory, StopType.SUPPLY));
        route.addStop(stopForCity(city));

        List<Stop> smokeStops = route.getStops();
        String smokeReachError = validateRouteReachability(
                smokeStops, garage.getX(), garage.getY());
        if (smokeReachError != null) {
            messageLabel.setStyle("-fx-text-fill: red;");
            messageLabel.setText(smokeReachError);
            return;
        }

        truck.setAssignedRoute(route);
        gameMap.addRoute(route);
        refreshVehicleList();
        if (onChanged != null) {
            onChanged.run();
        }
        messageLabel.setStyle("");
        messageLabel.setText("Assigned smoke route to " + truck.getId() + ".");
    }

    private Stop stopForFacility(IndustrialFacility facility, StopType fallbackType) {
        Stop existing = findStopNear(
                facility.getStartX(), facility.getStartY(), facility.getWidth(), facility.getHeight());
        if (existing != null) {
            return existing;
        }

        double x = facility.getStartX() + ((facility.getWidth() - 1) / 2.0);
        double y = facility.getStartY() + ((facility.getHeight() - 1) / 2.0);
        return new Stop("SMOKE-F-" + facility.getName() + "-" + System.currentTimeMillis(),
                facility.getName() + " Smoke Stop", x, y, fallbackType);
    }

    private Stop stopForCity(City city) {
        Stop existing = findStopNear(city.getStartX(), city.getStartY(), city.getWidth(), city.getHeight());
        if (existing != null) {
            return existing;
        }

        double x = city.getStartX() + ((city.getWidth() - 1) / 2.0);
        double y = city.getStartY() + ((city.getHeight() - 1) / 2.0);
        return new Stop("SMOKE-C-" + city.getName() + "-" + System.currentTimeMillis(),
                city.getName() + " Smoke Stop", x, y, StopType.DEMAND);
    }

    private Stop findStopNear(int startX, int startY, int width, int height) {
        return gameMap.getStops().stream()
                .filter(stop -> isAtOrAdjacentTo(
                        (int) Math.floor(stop.getPositionX()),
                        (int) Math.floor(stop.getPositionY()),
                        startX,
                        startY,
                        width,
                        height))
                .findFirst()
                .orElse(null);
    }

    private boolean isAtOrAdjacentTo(int x, int y, int startX, int startY, int width, int height) {
        return x >= startX - 1
                && x <= startX + width
                && y >= startY - 1
                && y <= startY + height;
    }

    // -------------------------------------------------------------------------
    // Sell vehicle
    // -------------------------------------------------------------------------

    private void sellSelectedVehicle() {
        if (selectedVehicle == null) {
            messageLabel.setText("No vehicle selected. Click on a vehicle in the list to select it.");
            return;
        }

        // Show confirmation dialog
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(ownerStage);
        dialog.setTitle("Confirm Sell Vehicle");

        // Display sell details
        double sellPrice = 0.0;
        if (selectedVehicle.getVariant() != null) {
            sellPrice = selectedVehicle.getVariant().getPurchaseCost() * 0.5;
        }

        boolean isOverAged = selectedVehicle.isOverAged(simulationClock.getCurrentDate().getYear());
        String confirmText;
        if (isOverAged) {
            int age = simulationClock.getCurrentDate().getYear() - selectedVehicle.getPurchaseYear();
            confirmText = "This vehicle is over-aged (" + age + " years old) and requires frequent maintenance.\n" +
                          "Selling now is recommended.\n\n" +
                          "Sell Price: $" + String.format("%.0f", sellPrice);
        } else {
            confirmText = "Are you sure you want to sell " + selectedVehicle.getId() + "?\n\n" +
                          "Sell Price: $" + String.format("%.0f", sellPrice);
        }
        Label confirmLabel = new Label(confirmText);
        dialog.setTitle(isOverAged ? "Sell Over-Aged Vehicle" : "Confirm Sell Vehicle");
        confirmLabel.setWrapText(true);

        Button confirmBtn = new Button("Confirm Sell");
        confirmBtn.setOnAction(e -> {
            double refund = garage.sellVehicle(selectedVehicle);
            player.addMoney(refund);
            messageLabel.setText("Sold " + selectedVehicle.getId() + " for $" + String.format("%.0f", refund));
            selectedVehicle = null;
            refreshVehicleList();
            updateCapacityLabel();
            if (onChanged != null) {
                onChanged.run();
            }
            dialog.close();
        });

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setOnAction(e -> dialog.close());

        VBox layout = new VBox(10);
        layout.setPadding(new Insets(14));
        layout.getChildren().addAll(
            confirmLabel,
            new HBox(10, confirmBtn, cancelBtn)
        );

        dialog.setScene(new Scene(layout, 300, 150));
        dialog.show();
    }

    // -------------------------------------------------------------------------
    // Edit route dialog
    // -------------------------------------------------------------------------

    private void openEditRouteDialog() {
        // Only show vehicles that already have a route assigned
        List<Vehicle> vehiclesWithRoutes = garage.getStoredVehicles().stream()
                .filter(v -> v.getAssignedRoute() != null)
                .collect(Collectors.toList());

        if (vehiclesWithRoutes.isEmpty()) {
            messageLabel.setText("No vehicles with assigned routes to edit.");
            return;
        }

        // Collect stop candidates (same as assign dialog)
        List<StopCandidate> stopCandidates = collectStopCandidates();

        if (stopCandidates.size() < 2) {
            messageLabel.setText("Need at least 2 locations to edit a route.");
            return;
        }

        Stage dialog = new Stage();
        dialog.initOwner(ownerStage);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Edit Route — " + garage.getName());

        // Vehicle selection (only those with routes)
        ComboBox<Vehicle> vehicleCombo = new ComboBox<>(FXCollections.observableArrayList(vehiclesWithRoutes));
        vehicleCombo.setPromptText("Select vehicle to edit");
        vehicleCombo.setPrefWidth(280);

        // Route name
        TextField routeNameField = new TextField();
        routeNameField.setPromptText("Route name");
        routeNameField.setPrefWidth(280);

        // Current route info
        Label currentRouteLabel = new Label("Current route: (select a vehicle)");
        currentRouteLabel.setWrapText(true);

        // Stop list for the edited route
        List<Stop> selectedStops = new ArrayList<>();
        ListView<String> stopListView = new ListView<>();
        stopListView.setPrefHeight(120);
        Label stopCountLabel = new Label("Stops: 0");

        // Circular checkbox
        CheckBox circularCheck = new CheckBox("Circular route (returns to start)");

        // Stop selection combo
        ComboBox<StopCandidate> stopCombo = new ComboBox<>(FXCollections.observableArrayList(stopCandidates));
        stopCombo.setPromptText("Add stop");
        stopCombo.setPrefWidth(200);

        Button addStopBtn = new Button("+");
        addStopBtn.setOnAction(e -> {
            StopCandidate sc = stopCombo.getValue();
            if (sc == null) return;
            Stop stop = sc.toRouteStop(selectedStops.size());
            selectedStops.add(stop);
            refreshStopListView(stopListView, selectedStops);
            stopCountLabel.setText("Stops: " + selectedStops.size());
        });

        Button removeStopBtn = new Button("Remove Last");
        removeStopBtn.setOnAction(e -> {
            if (!selectedStops.isEmpty()) {
                selectedStops.remove(selectedStops.size() - 1);
                refreshStopListView(stopListView, selectedStops);
                stopCountLabel.setText("Stops: " + selectedStops.size());
            }
        });

        Button clearStopsBtn = new Button("Clear All");
        clearStopsBtn.setOnAction(e -> {
            selectedStops.clear();
            stopListView.getItems().clear();
            stopCountLabel.setText("Stops: 0");
        });

        // When a vehicle is selected, populate with its current route
        vehicleCombo.setOnAction(e -> {
            Vehicle v = vehicleCombo.getValue();
            if (v == null || v.getAssignedRoute() == null) return;
            Route current = v.getAssignedRoute();
            currentRouteLabel.setText("Current route: " + current.getName()
                    + " (" + current.getStopCount() + " stops, "
                    + (current.isCircular() ? "circular" : "linear") + ")");
            routeNameField.setText(current.getName());
            circularCheck.setSelected(current.isCircular());

            // Pre-fill stops from current route
            selectedStops.clear();
            selectedStops.addAll(current.getStops());
            refreshStopListView(stopListView, selectedStops);
            stopCountLabel.setText("Stops: " + selectedStops.size());
        });

        Label dialogMsg = new Label();
        dialogMsg.setWrapText(true);

        // Save button
        Button saveBtn = new Button("Save Route");
        saveBtn.setOnAction(e -> {
            Vehicle v = vehicleCombo.getValue();
            if (v == null) { dialogMsg.setText("Please select a vehicle."); return; }
            if (selectedStops.size() < 2) { dialogMsg.setText("Add at least 2 stops."); return; }

            String reachError = validateRouteReachability(
                    selectedStops, garage.getX(), garage.getY());
            if (reachError != null) {
                dialogMsg.setStyle("-fx-text-fill: red;");
                dialogMsg.setText(reachError);
                return;
            }

            String routeId = "R-" + System.currentTimeMillis();
            String routeName = routeNameField.getText().trim();
            if (routeName.isEmpty()) {
                routeName = generateRouteName(selectedStops);
            }

            Route newRoute = new Route(routeId, routeName, circularCheck.isSelected());
            for (Stop stop : selectedStops) {
                newRoute.addStop(stop);
            }

            v.setAssignedRoute(newRoute);
            gameMap.addRoute(newRoute);

            refreshVehicleList();
            if (onChanged != null) onChanged.run();
            dialog.close();
        });

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setOnAction(e -> dialog.close());

        VBox layout = new VBox(10);
        layout.setPadding(new Insets(14));
        layout.getChildren().addAll(
            new Label("Vehicle:"), vehicleCombo,
            currentRouteLabel,
            new Label("Route Name:"), routeNameField,
            new Label("Edit Stops:"),
            new HBox(8, stopCombo, addStopBtn),
            new Label("Route Stops:"),
            stopListView,
            stopCountLabel,
            new HBox(8, removeStopBtn, clearStopsBtn),
            circularCheck,
            new HBox(10, saveBtn, cancelBtn),
            dialogMsg
        );

        dialog.setScene(new Scene(layout, 340, 560));
        dialog.show();
    }

    private List<StopCandidate> collectStopCandidates() {
        List<StopCandidate> stopCandidates = new ArrayList<>();

        stopCandidates.add(new StopCandidate(
            "Start: " + garage.getName(),
            garage.getX() + 0.5, garage.getY() + 0.5,
            StopType.NEUTRAL, "Garage"
        ));

        for (Garage otherGarage : gameMap.getGarages()) {
            if (otherGarage != garage) {
                stopCandidates.add(new StopCandidate(
                    otherGarage.getName(),
                    otherGarage.getX() + 0.5, otherGarage.getY() + 0.5,
                    StopType.NEUTRAL, "Garage"
                ));
            }
        }

        for (Stop stop : gameMap.getStops()) {
            stopCandidates.add(new StopCandidate(
                stop.getName(),
                stop.getPositionX(),
                stop.getPositionY(),
                stop.getType(), "Stop", stop
            ));
        }

        return stopCandidates;
    }

    private void refreshStopListView(ListView<String> listView, List<Stop> stops) {
        listView.getItems().clear();
        for (int i = 0; i < stops.size(); i++) {
            Stop stop = stops.get(i);
            String typeLabel = stop.getType().toString();
            listView.getItems().add((i + 1) + ". " + stop.getName() + " [" + typeLabel + "]");
        }
    }

    private String generateRouteName(List<Stop> stops) {
        if (stops.isEmpty()) return "Empty Route";
        if (stops.size() == 1) return stops.get(0).getName();
        return stops.get(0).getName() + " -> " + stops.get(stops.size() - 1).getName();
    }

    /**
     * Checks that every consecutive stop pair (and the garage→first-stop segment)
     * is connected by a road path.  Returns {@code null} when all segments are
     * reachable, or an error message describing the first unreachable segment.
     *
     * @param stops      ordered list of route stops
     * @param startX     tile X of the vehicle's current position (garage)
     * @param startY     tile Y of the vehicle's current position (garage)
     */
    private String validateRouteReachability(List<Stop> stops, int startX, int startY) {
        if (stops.isEmpty()) return null;

        // Check garage → first stop
        int toX = (int) stops.get(0).getPositionX();
        int toY = (int) stops.get(0).getPositionY();
        if ((startX != toX || startY != toY)
                && PathFinder.findPath(startX, startY, toX, toY, gameMap).isEmpty()) {
            return "No road path from garage to stop \"" + stops.get(0).getName() + "\". "
                    + "Connect them with roads before assigning.";
        }

        // Check each consecutive stop pair
        for (int i = 0; i + 1 < stops.size(); i++) {
            int fromX = (int) stops.get(i).getPositionX();
            int fromY = (int) stops.get(i).getPositionY();
            int nextX  = (int) stops.get(i + 1).getPositionX();
            int nextY  = (int) stops.get(i + 1).getPositionY();
            if ((fromX != nextX || fromY != nextY)
                    && PathFinder.findPath(fromX, fromY, nextX, nextY, gameMap).isEmpty()) {
                return "No road path from stop \"" + stops.get(i).getName()
                        + "\" to stop \"" + stops.get(i + 1).getName() + "\". "
                        + "Connect them with roads before assigning.";
            }
        }
        return null;
    }

    /**
     * Helper class to represent a potential stop location.
     */
    private static class StopCandidate {
        final String name;
        final double x;
        final double y;
        final StopType type;
        final String locationType;
        final Stop existingStop;

        StopCandidate(String name, double x, double y, StopType type, String locationType) {
            this(name, x, y, type, locationType, null);
        }

        StopCandidate(String name, double x, double y, StopType type, String locationType, Stop existingStop) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.type = type;
            this.locationType = locationType;
            this.existingStop = existingStop;
        }

        Stop toRouteStop(int routePosition) {
            if (existingStop != null) {
                return existingStop;
            }

            String stopId = "S-" + System.currentTimeMillis() + "-" + routePosition;
            return new Stop(stopId, name, x, y, type);
        }

        @Override
        public String toString() {
            String badge = locationType;
            if (type == StopType.SUPPLY) badge += " [S]";
            else if (type == StopType.DEMAND) badge += " [D]";
            return name + " [" + badge + "]";
        }
    }
}
