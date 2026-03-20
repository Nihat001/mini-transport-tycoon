package com.transporttycoon;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();

        Label titleLabel = new Label("Mini Transport Tycoon");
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

        StackPane mapPlaceholder = new StackPane(new Label("Map View Placeholder"));
        mapPlaceholder.setStyle("-fx-border-color: black; -fx-background-color: #d9ead3;");

        VBox infoPanel = new VBox(10,
                new Label("Object Info"),
                new Label("Select a tile or object...")
        );
        infoPanel.setPadding(new Insets(10));
        infoPanel.setStyle("-fx-border-color: gray;");

        root.setTop(topBar);
        root.setLeft(toolBar);
        root.setCenter(mapPlaceholder);
        root.setRight(infoPanel);

        Scene scene = new Scene(root, 1200, 700);
        stage.setTitle("Mini Transport Tycoon");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}