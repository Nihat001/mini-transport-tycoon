package com.transporttycoon.ui;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.vehicle.Bus;
import com.transporttycoon.model.vehicle.Truck;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleType;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;

/**
 * UI panel for garage management and vehicle buying.
 *
 * <p>This panel shows garages from the game map and allows the player to buy vehicles
 * into selected garage, respecting capacity and player money.</p>
 */
public class GaragePane extends VBox {

    private final GameMap gameMap;
    private final Player player;
    private final Runnable onMoneyChanged;
    private final ListView<Garage> garageList;
    private final Label messageLabel;

    public GaragePane(GameMap gameMap, Player player, Runnable onMoneyChanged) {
        this.gameMap = gameMap;
        this.player = player;
        this.onMoneyChanged = onMoneyChanged;

        setPadding(new Insets(10));
        setSpacing(8);

        Label title = new Label("Garage Management");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        garageList = new ListView<>();
        garageList.setPrefHeight(150);

        Button refresh = new Button("Refresh Garages");
        refresh.setOnAction(e -> reloadGarageList());

        Button buyTruck = new Button("Buy Truck ($" + VehicleType.TRUCK.getPurchaseCost() + ")");
        buyTruck.setOnAction(e -> buyVehicle(VehicleType.TRUCK));

        Button buyBus = new Button("Buy Bus ($" + VehicleType.BUS.getPurchaseCost() + ")");
        buyBus.setOnAction(e -> buyVehicle(VehicleType.BUS));

        messageLabel = new Label();

        getChildren().addAll(title, garageList, refresh, buyTruck, buyBus, messageLabel);

        reloadGarageList();
    }

    private void reloadGarageList() {
        garageList.getItems().setAll(gameMap.getGarages());
        messageLabel.setText("Garages loaded: " + gameMap.getGarages().size());
    }

    private void buyVehicle(VehicleType type) {
        Garage selectedGarage = garageList.getSelectionModel().getSelectedItem();
        if (selectedGarage == null) {
            messageLabel.setText("Select a garage first.");
            return;
        }

        if (!selectedGarage.canAcceptVehicle()) {
            messageLabel.setText("Selected garage is full.");
            return;
        }

        double cost = type.getPurchaseCost();
        if (player.getMoney() < cost) {
            messageLabel.setText("Not enough money to buy " + type.getDisplayName() + ".");
            return;
        }

        Vehicle vehicle;
        String id = type.name() + "-" + (selectedGarage.getStoredVehicles().size() + 1);
        if (type == VehicleType.TRUCK) {
            vehicle = new Truck(id, selectedGarage.getX(), selectedGarage.getY());
        } else {
            vehicle = new Bus(id, selectedGarage.getX(), selectedGarage.getY());
        }

        selectedGarage.addVehicle(vehicle);
        player.spendMoney(cost);
        if (onMoneyChanged != null) {
            onMoneyChanged.run();
        }

        messageLabel.setText(type.getDisplayName() + " bought and added to " + selectedGarage.getName() + ".");
        reloadGarageList();
    }
}