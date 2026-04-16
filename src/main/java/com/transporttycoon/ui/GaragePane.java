package com.transporttycoon.ui;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.vehicle.Bus;
import com.transporttycoon.model.vehicle.Truck;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleType;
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

    private final ListView<String> vehicleListView;
    private final Label messageLabel;
    private final Label capacityLabel;
    private VBox purchaseBox;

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
                      Runnable onChanged, Stage ownerStage) {
        this.garage = garage;
        this.gameMap = gameMap;
        this.player = player;
        this.onChanged = onChanged;
        this.ownerStage = ownerStage;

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

        messageLabel = new Label();
        messageLabel.setWrapText(true);

        getChildren().addAll(title, capacityLabel, vehiclesTitle, vehicleListView,
                newVehicleBtn, purchaseBox, assignRouteBtn, messageLabel);

        // Refresh vehicle status every 500 ms so status reflects live simulation
        Timeline liveRefresh = new Timeline(new KeyFrame(Duration.millis(500), e -> {
            refreshVehicleList();
            updateCapacityLabel();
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
        List<String> items = garage.getStoredVehicles().stream()
                .map(this::formatVehicleDisplay)
                .collect(Collectors.toList());
        vehicleListView.getItems().setAll(items);
    }

    private String formatVehicleDisplay(Vehicle v) {
        StringBuilder sb = new StringBuilder();

        // Header: ID and Type
        sb.append(v.getId()).append(" (").append(v.getType()).append(")\n");

        // Status and Load
        sb.append("  Status: ").append(v.getStatus());
        sb.append("  |  Load: ").append(v.getCurrentLoad()).append("/").append(v.getCapacity());
        if (v.isFull()) {
            sb.append(" [FULL]");
        } else if (v.isEmpty()) {
            sb.append(" [empty]");
        } else {
            int pct = (int) (100.0 * v.getCurrentLoad() / v.getCapacity());
            sb.append(" (").append(pct).append("%)");
        }

        // Position
        sb.append("\n  Pos: (").append(String.format("%.1f", v.getPositionX()))
          .append(", ").append(String.format("%.1f", v.getPositionY())).append(")");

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

        // Maintenance cost
        sb.append("\n  Maint: $").append(String.format("%.1f", v.getMaintenanceCost())).append("/unit");

        return sb.toString();
    }

    private void updateCapacityLabel() {
        capacityLabel.setText("Capacity: " + garage.getStoredVehicles().size()
                + " / " + garage.getCapacity() + " vehicles");
    }

    // -------------------------------------------------------------------------
    // New vehicle purchase
    // -------------------------------------------------------------------------

    private VBox buildPurchaseBox() {
        Button buyTruck = new Button("Buy Truck ($" + (int) VehicleType.TRUCK.getPurchaseCost() + ")");
        buyTruck.setOnAction(e -> buyVehicle(VehicleType.TRUCK));

        Button buyBus = new Button("Buy Bus ($" + (int) VehicleType.BUS.getPurchaseCost() + ")");
        buyBus.setOnAction(e -> buyVehicle(VehicleType.BUS));

        VBox box = new VBox(6, buyTruck, buyBus);
        box.setStyle("-fx-background-color: #f0f0f0; -fx-border-color: #aaa; -fx-padding: 8;");
        return box;
    }

    private void togglePurchaseBox() {
        boolean show = !purchaseBox.isVisible();
        purchaseBox.setVisible(show);
        purchaseBox.setManaged(show);
    }

    private void buyVehicle(VehicleType type) {
        if (!garage.canAcceptVehicle()) {
            messageLabel.setText("Garage is full!");
            return;
        }
        double cost = type.getPurchaseCost();
        if (player.getMoney() < cost) {
            messageLabel.setText("Not enough money. Need $" + (int) cost
                    + ", have $" + (int) player.getMoney() + ".");
            return;
        }
        String id = type.name() + "-" + (System.currentTimeMillis() % 100000);
        // Place vehicle at tile centre (+0.5) so movement starts correctly
        Vehicle vehicle = type == VehicleType.TRUCK
                ? new Truck(id, garage.getX() + 0.5, garage.getY() + 0.5)
                : new Bus(id, garage.getX() + 0.5, garage.getY() + 0.5);
        garage.addVehicle(vehicle);
        player.spendMoney(cost);
        messageLabel.setText(type.getDisplayName() + " purchased for $" + (int) cost + ".");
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

        // Collect all potential stops: current garage + cities + facilities + other garages
        List<StopCandidate> stopCandidates = new ArrayList<>();

        // Add current garage as starting point
        stopCandidates.add(new StopCandidate(
            "Start: " + garage.getName(),
            garage.getX() + 0.5, garage.getY() + 0.5,
            StopType.NEUTRAL, "Garage"
        ));

        // Add cities as stop candidates
        for (City city : gameMap.getCities()) {
            stopCandidates.add(new StopCandidate(
                city.getName(),
                city.getStartX() + city.getWidth() / 2.0,
                city.getStartY() + city.getHeight() / 2.0,
                StopType.DEMAND,
                "City"
            ));
        }

        // Add facilities as stop candidates
        for (IndustrialFacility facility : gameMap.getFacilities()) {
            StopType type = facility.getProducedGoods().isEmpty() ? StopType.DEMAND : StopType.SUPPLY;
            stopCandidates.add(new StopCandidate(
                facility.getName(),
                facility.getStartX() + facility.getWidth() / 2.0,
                facility.getStartY() + facility.getHeight() / 2.0,
                type,
                "Facility"
            ));
        }

        // Add other garages as stop candidates
        for (Garage otherGarage : gameMap.getGarages()) {
            if (otherGarage != garage) {
                stopCandidates.add(new StopCandidate(
                    otherGarage.getName(),
                    otherGarage.getX() + 0.5, otherGarage.getY() + 0.5,
                    StopType.NEUTRAL,
                    "Garage"
                ));
            }
        }

        // Add player-built stops as stop candidates
        for (Stop stop : gameMap.getStops()) {
            stopCandidates.add(new StopCandidate(
                stop.getName(),
                stop.getPositionX(),
                stop.getPositionY(),
                stop.getType(),
                "Stop"
            ));
        }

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

            String stopId = "S" + selectedStops.size() + "-" + System.currentTimeMillis();
            Stop stop = new Stop(stopId, candidate.name, candidate.x, candidate.y, candidate.type);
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
     * Helper class to represent a potential stop location.
     */
    private static class StopCandidate {
        final String name;
        final double x;
        final double y;
        final StopType type;
        final String locationType;

        StopCandidate(String name, double x, double y, StopType type, String locationType) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.type = type;
            this.locationType = locationType;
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