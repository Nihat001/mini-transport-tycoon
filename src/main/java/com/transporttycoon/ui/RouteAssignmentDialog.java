package com.transporttycoon.ui;

import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.vehicle.Vehicle;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;
import java.util.function.Consumer;

/**
 * Dialog for assigning a route to a selected vehicle.
 *
 * <p>Allows the user to choose a vehicle and a predefined route, then assign
 * the route to the vehicle. This is part of Milestone 2 issue #21.</p>
 */
public class RouteAssignmentDialog extends Stage {

    private final ComboBox<Vehicle> vehicleCombo;
    private final ComboBox<Route> routeCombo;
    private final Label messageLabel;

    /**
     * Creates a route assignment dialog.
     *
     * @param owner       parent window owner
     * @param vehicles    available vehicles for assignment
     * @param routes      available routes to assign
     * @param onAssigned  callback invoked with success message after assignment
     */
    public RouteAssignmentDialog(Stage owner,
                                 List<Vehicle> vehicles,
                                 List<Route> routes,
                                 Consumer<String> onAssigned) {
        initOwner(owner);
        initModality(Modality.APPLICATION_MODAL);
        setTitle("Assign Route to Vehicle");

        vehicleCombo = new ComboBox<>(FXCollections.observableArrayList(vehicles));
        vehicleCombo.setPromptText("Select vehicle");
        vehicleCombo.setPrefWidth(300);

        routeCombo = new ComboBox<>(FXCollections.observableArrayList(routes));
        routeCombo.setPromptText("Select route");
        routeCombo.setPrefWidth(300);

        Button assignButton = new Button("Assign Route");
        assignButton.setOnAction(e -> assignRoute(onAssigned));

        messageLabel = new Label();

        VBox root = new VBox(10, new Label("Vehicle"), vehicleCombo,
                new Label("Route"), routeCombo,
                assignButton, messageLabel);
        root.setPadding(new Insets(12));

        setScene(new Scene(root));
    }

    private void assignRoute(Consumer<String> onAssigned) {
        Vehicle vehicle = vehicleCombo.getValue();
        Route route = routeCombo.getValue();

        if (vehicle == null) {
            messageLabel.setText("Please select a vehicle.");
            return;
        }
        if (route == null) {
            messageLabel.setText("Please select a route.");
            return;
        }

        vehicle.setAssignedRoute(route);
        messageLabel.setText("Assigned " + route.getName() + " to " + vehicle.getId() + ".");

        if (onAssigned != null) {
            onAssigned.accept("Assigned " + route.getName() + " to " + vehicle.getId() + ".");
        }

        close();
    }
}
