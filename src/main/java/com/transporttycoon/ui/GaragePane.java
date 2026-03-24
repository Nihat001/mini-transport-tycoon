package com.transporttycoon.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;

/**
 * UI panel for garage management.
 *
 * <p>This panel is shown in a separate window for issue #20. It displays a list of garages
 * and allows the player to create a new garage or manage existing ones.</p>
 */
public class GaragePane extends VBox {

    private final ListView<String> garageList;

    public GaragePane() {
        setPadding(new Insets(10));
        setSpacing(8);

        Label title = new Label("Garage Management");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        garageList = new ListView<>();
        garageList.getItems().addAll("Garage A: capacity 5", "Garage B: capacity 8");
        garageList.setPrefHeight(150);

        Button addGarage = new Button("Add Garage");
        addGarage.setOnAction(e -> garageList.getItems().add("New Garage: capacity 5"));

        Button openGarage = new Button("Open Garage");
        openGarage.setOnAction(e -> {
            String selected = garageList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                System.out.println("Opened: " + selected);
            }
        });

        getChildren().addAll(title, garageList, addGarage, openGarage);
    }
}