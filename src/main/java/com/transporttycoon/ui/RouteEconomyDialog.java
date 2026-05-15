package com.transporttycoon.ui;

import com.transporttycoon.engine.RouteEconomyTracker.RouteEconomySnapshot;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;

/**
 * Dialog that displays route-level revenue, running cost, and profit snapshots.
 */
public class RouteEconomyDialog {
    private static final String GAME_UI_STYLESHEET = "/styles/game-ui.css";
    private final Stage dialog;

    public RouteEconomyDialog(Stage owner, List<RouteEconomySnapshot> snapshots) {
        dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.NONE);
        dialog.setTitle("Route Economy Details");

        TableView<RouteEconomySnapshot> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("No route economy data yet."));
        List<TableColumn<RouteEconomySnapshot, ?>> columns = List.of(
                textColumn("Route", RouteEconomySnapshot::routeName, 150),
                textColumn("Vehicle", RouteEconomySnapshot::vehicleId, 100),
                textColumn("Stops", RouteEconomySnapshot::stopSummary, 220),
                textColumn("Deliveries", snapshot -> Integer.toString(snapshot.deliveries()), 80),
                textColumn("Revenue", snapshot -> formatMoney(snapshot.revenue()), 100),
                textColumn("Running Cost", snapshot -> formatMoney(snapshot.runningCost()), 110),
                textColumn("Net Profit", snapshot -> formatSignedMoney(snapshot.netProfit()), 100),
                textColumn("Last Delivery Income", snapshot -> formatMoney(snapshot.lastDeliveryIncome()), 130),
                textColumn("Last Running Cost", snapshot -> formatMoney(snapshot.lastRunningCost()), 125),
                textColumn("Status", RouteEconomySnapshot::status, 120));
        table.getColumns().setAll(columns);
        table.setItems(FXCollections.observableArrayList(snapshots));

        Label title = new Label("Route Economy Details");
        title.getStyleClass().add("panel-title");

        Button closeButton = new Button("Close");
        closeButton.setOnAction(event -> dialog.close());

        HBox header = new HBox(UIStyles.SPACING_NORMAL, title);
        header.setPadding(new Insets(UIStyles.PADDING_NORMAL));
        header.getStyleClass().add("route-economy-header");

        HBox footer = new HBox(closeButton);
        footer.setPadding(new Insets(UIStyles.PADDING_NORMAL));
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("route-economy-footer");

        BorderPane root = new BorderPane();
        root.getStyleClass().add("route-economy-root");
        root.setTop(header);
        root.setCenter(table);
        root.setBottom(footer);

        Scene scene = new Scene(root, 1080, 460);
        scene.getStylesheets().add(RouteEconomyDialog.class.getResource(GAME_UI_STYLESHEET).toExternalForm());
        dialog.setScene(scene);
    }

    public void show() {
        dialog.show();
    }

    private TableColumn<RouteEconomySnapshot, String> textColumn(
            String title,
            SnapshotTextProvider provider,
            double width
    ) {
        TableColumn<RouteEconomySnapshot, String> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new SimpleStringProperty(provider.text(data.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    private String formatMoney(double value) {
        return "$" + String.format("%.1f", Math.max(0.0, value));
    }

    private String formatSignedMoney(double value) {
        String sign = value >= 0.0 ? "+" : "-";
        return sign + "$" + String.format("%.1f", Math.abs(value));
    }

    @FunctionalInterface
    private interface SnapshotTextProvider {
        String text(RouteEconomySnapshot snapshot);
    }
}
