package com.transporttycoon.ui;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.model.vehicle.Vehicle;

import java.util.Map;
import java.util.Set;
import javafx.scene.control.Button;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.VBox;

/**
 * UI panel for displaying detailed information about selected game objects.
 *
 * <p>This panel shows relevant details when the player selects tiles, vehicles,
 * garages, or other game objects using the SELECT tool. The displayed information
 * varies based on the type of selected object.</p>
 *
 * <p>For tiles: terrain type, coordinates, buildability, traversability, modifiers</p>
 * <p>For garages: name, position, capacity, stored vehicles, maintenance cost</p>
 * <p>For vehicles: ID, type, status, position, route, load/capacity</p>
 *
 * @author Member 4
 * @since Milestone 2
 */
public class ObjectInfoPanel extends VBox {

    private Label titleLabel;
    private Label detailsLabel;
    private Label statusLabel;
    private Label errorLabel;
    private Label economyLabel;
    private ToggleButton economyDetailsToggle;
    private Button routeEconomyDetailsButton;
    private Runnable onRouteEconomyDetailsRequested;

    private double economyBalance;
    private double routeRevenue;
    private double routeRunningCosts;
    private double routeNetProfit;
    private int routeDeliveries;
    private boolean economyBankrupt;
    private boolean economyExpanded;

    /**
     * Creates a new object info panel with default styling.
     */
    public ObjectInfoPanel() {
        setPadding(new Insets(UIStyles.PADDING_LARGE));
        setSpacing(UIStyles.SPACING_NORMAL);
        getStyleClass().addAll("side-panel", "object-info-panel");
        setPrefWidth(250);

        titleLabel = new Label("Object Info");
        titleLabel.getStyleClass().add("panel-title");

        detailsLabel = new Label("Select a tile or object to view details...");
        detailsLabel.setWrapText(true);
        detailsLabel.getStyleClass().add("info-details-text");
        detailsLabel.setMaxWidth(Double.MAX_VALUE);

        statusLabel = new Label("Mode: SELECT");
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().addAll("info-message", "status-message");

        errorLabel = new Label();
        errorLabel.setWrapText(true);
        errorLabel.getStyleClass().add("info-message");

        economyExpanded = true;
        economyDetailsToggle = new ToggleButton();
        economyDetailsToggle.setSelected(true);
        economyDetailsToggle.setMaxWidth(Double.MAX_VALUE);
        updateEconomyToggleText();
        economyDetailsToggle.setOnAction(e -> {
            economyExpanded = economyDetailsToggle.isSelected();
            updateEconomyToggleText();
            renderEconomyValues();
        });

        routeEconomyDetailsButton = new Button("Route Economy Details");
        routeEconomyDetailsButton.setMaxWidth(Double.MAX_VALUE);
        routeEconomyDetailsButton.setOnAction(e -> {
            if (onRouteEconomyDetailsRequested != null) {
                onRouteEconomyDetailsRequested.run();
            }
        });

        economyLabel = new Label();
        economyLabel.setWrapText(true);
        economyLabel.getStyleClass().add("economy-text");
        setRouteEconomyValues(0.0, 0.0, 0.0, 0.0, 0, false);

        Label economyHeader = new Label("Economy");
        economyHeader.getStyleClass().add("section-title");
        VBox economySection = new VBox(8, economyHeader, economyDetailsToggle, economyLabel, routeEconomyDetailsButton);
        economySection.getStyleClass().add("info-section");

        Label detailsHeader = new Label("Selection");
        detailsHeader.getStyleClass().add("section-title");
        VBox detailsSection = new VBox(6, detailsHeader, detailsLabel);
        detailsSection.getStyleClass().add("info-section");

        getChildren().addAll(
                titleLabel,
                statusLabel,
                errorLabel,
                economySection,
                detailsSection);
    }

    public void setOnRouteEconomyDetailsRequested(Runnable onRouteEconomyDetailsRequested) {
        this.onRouteEconomyDetailsRequested = onRouteEconomyDetailsRequested;
    }

    /**
     * Updates the panel to display information about a selected tile.
     *
     * @param tile the selected tile
     * @param gameMap the game map to check for roads
     */
    public void showTileInfo(Tile tile, GameMap gameMap) {
        if (tile == null) {
            clearInfo();
            return;
        }

        StringBuilder info = new StringBuilder();
        info.append("Tile Information\n");
        info.append("Type: ").append(tile.getTileType()).append("\n");
        info.append("Position: (").append(tile.getX()).append(", ").append(tile.getY()).append(")\n");
        info.append("Buildable: ").append(tile.isBuildable() ? "Yes" : "No").append("\n");
        info.append("Traversable: ").append(tile.isTraversable() ? "Yes" : "No").append("\n");

        if (gameMap != null && gameMap.hasRoad(tile.getX(), tile.getY())) {
            info.append("Has Road: Yes\n");
        } else {
            info.append("Has Road: No\n");
        }

        if (tile.getConstructionCostModifier() != 1.0) {
            info.append("Construction Cost: ").append(String.format("%.1fx", tile.getConstructionCostModifier())).append("\n");
        }

        if (tile.getSpeedModifier() != 1.0) {
            info.append("Speed Modifier: ").append(String.format("%.1fx", tile.getSpeedModifier())).append("\n");
        }

        detailsLabel.setText(info.toString());
    }

    /**
     * Updates the panel to display information about a selected garage.
     *
     * @param garage the selected garage
     */
    public void showGarageInfo(Garage garage) {
        if (garage == null) {
            clearInfo();
            return;
        }

        StringBuilder info = new StringBuilder();
        info.append("Garage Information\n");
        info.append("Name: ").append(garage.getName()).append("\n");
        info.append("Position: (").append(garage.getX()).append(", ").append(garage.getY()).append(")\n");
        info.append("Capacity: ").append(garage.getVehicleCount()).append("/").append(garage.getCapacity()).append("\n");
        info.append("Available Space: ").append(garage.getRemainingCapacity()).append("\n");

        if (garage.getVehicleCount() > 0) {
            info.append("Maintenance Cost: $").append(String.format("%.1f", garage.calculateMaintenanceCost())).append("/time unit\n");
            info.append("\nStored Vehicles:\n");
            for (Vehicle vehicle : garage.getStoredVehicles()) {
                info.append("• ").append(vehicle.getId()).append(" (").append(vehicle.getType()).append(")\n");
                if (vehicle.hasRouteError()) {
                    info.append("  Route problem: ").append(vehicle.getRouteErrorMessage()).append("\n");
                }
            }
        }

        detailsLabel.setText(info.toString());
    }

    /**
     * Updates the panel to display information about a selected industrial facility.
     *
     * @param facility the selected facility
     */
    public void showFacilityInfo(IndustrialFacility facility) {
        if (facility == null) {
            clearInfo();
            return;
        }

        StringBuilder info = new StringBuilder();
        info.append("Facility Information\n");
        info.append("Name: ").append(facility.getName()).append("\n");
        info.append("Location: (").append(facility.getStartX()).append(", ").append(facility.getStartY()).append(")\n");
        info.append("Size: ").append(facility.getWidth()).append("x").append(facility.getHeight()).append(" tiles\n");
        info.append("Area: ").append(facility.getWidth() * facility.getHeight()).append(" tiles\n\n");

        Set<GoodsType> producedGoods = facility.getProducedGoods();
        if (!producedGoods.isEmpty()) {
            info.append("Produces:\n");
            for (GoodsType goodsType : producedGoods) {
                int stored = facility.getStoredAmount(goodsType);
                info.append("  ").append(goodsType).append(": ");
                info.append(stored).append(" stored");
                info.append(" (").append(String.format("%.1f", facility.getProductionRatePerSecond(goodsType))).append("/sec)");
                info.append("\n");
            }
            info.append("\n");
        }

        Set<GoodsType> consumedGoods = facility.getConsumedGoods();
        if (!consumedGoods.isEmpty()) {
            info.append("Consumes:\n");
            for (GoodsType goodsType : consumedGoods) {
                int inventory = facility.getConsumedInventoryAmount(goodsType);
                int totalConsumed = facility.getTotalConsumedAmount(goodsType);
                info.append("  ").append(goodsType).append(": ");
                info.append(inventory).append(" in stock");
                info.append(" (").append(String.format("%.1f", facility.getConsumptionRatePerSecond(goodsType))).append("/sec)");
                if (totalConsumed > 0) {
                    info.append(", total consumed: ").append(totalConsumed);
                }
                info.append("\n");
            }
        }

        if (producedGoods.isEmpty() && consumedGoods.isEmpty()) {
            info.append("No production or consumption configured.\n");
        }

        detailsLabel.setText(info.toString());
    }

    /**
     * Updates the panel to display information about a selected city.
     *
     * @param city the selected city
     */
    public void showCityInfo(City city) {
        if (city == null) {
            clearInfo();
            return;
        }

        StringBuilder info = new StringBuilder();
        info.append("City Information\n");
        info.append("Name: ").append(city.getName()).append("\n");
        info.append("Location: (").append(city.getStartX()).append(", ").append(city.getStartY()).append(")\n");
        info.append("Size: ").append(city.getWidth()).append("x").append(city.getHeight()).append(" tiles\n");
        info.append("Area: ").append(city.getWidth() * city.getHeight()).append(" tiles\n\n");

        info.append("Demand Profile:\n");
        Map<GoodsType, Integer> demandProfile = city.getDemandProfile();
        if (demandProfile.isEmpty()) {
            info.append("  No demand data available\n");
        } else {
            for (Map.Entry<GoodsType, Integer> entry : demandProfile.entrySet()) {
                GoodsType goodsType = entry.getKey();
                int currentDemand = entry.getValue();
                int maxDemand = city.getMaxDemandFor(goodsType);
                info.append("  ").append(goodsType).append(": ");
                info.append(currentDemand).append(" / ").append(maxDemand);
                if (currentDemand > 0) {
                    info.append(" (needs delivery)");
                } else {
                    info.append(" (satisfied)");
                }
                info.append("\n");
            }
        }

        detailsLabel.setText(info.toString());
    }

    /**
     * Updates the panel to display information about a selected vehicle.
     *
     * @param vehicle the selected vehicle
     */
    public void showVehicleInfo(Vehicle vehicle) {
        if (vehicle == null) {
            clearInfo();
            return;
        }

        StringBuilder info = new StringBuilder();
        info.append("Vehicle Information\n");
        info.append("ID: ").append(vehicle.getId()).append("\n");
        info.append("Type: ").append(vehicle.getType()).append("\n");
        info.append("Status: ").append(vehicle.getStatus()).append("\n\n");
        if (vehicle.hasRouteError()) {
            info.append("Route Status: Route unreachable\n");
            info.append("Problem: ").append(vehicle.getRouteErrorMessage()).append("\n");
            info.append("Fix: Check road or bridge connections between stops\n\n");
        }

        info.append("Position: (").append(String.format("%.1f", vehicle.getPositionX()))
             .append(", ").append(String.format("%.1f", vehicle.getPositionY())).append(")\n");
        info.append("Speed: ").append(String.format("%.1f", vehicle.getSpeed())).append(" tiles/sec\n");
        info.append("Load: ").append(vehicle.getCurrentLoad()).append("/").append(vehicle.getCapacity());
        info.append(" | Cargo: ");
        info.append(vehicle.getCargoType() != null && !vehicle.isEmpty()
                ? vehicle.getCargoType().getDisplayName()
                : "-");
        if (vehicle.isFull()) {
            info.append(" (Full)");
        } else if (vehicle.isEmpty()) {
            info.append(" (Empty)");
        } else {
            int pct = (int) (100.0 * vehicle.getCurrentLoad() / vehicle.getCapacity());
            info.append(" (").append(pct).append("%)");
        }
        info.append("\n");
        info.append("Maintenance: $").append(String.format("%.1f", vehicle.getMaintenanceCost())).append("/time unit\n\n");

        if (vehicle.getAssignedRoute() != null) {
            info.append("Route: ").append(vehicle.getAssignedRoute().getName()).append("\n");
            info.append("Stops: ").append(vehicle.getAssignedRoute().getStopCount()).append(" total\n");
            info.append("Heading to stop #").append(vehicle.getVehicleStopIndex() + 1).append("\n");

            String direction = vehicle.getRouteDirection() > 0 ? "Forward" : "Backward";
            if (vehicle.getAssignedRoute().isCircular()) {
                direction = "Circular";
            }
            info.append("Direction: ").append(direction).append("\n");

            if (vehicle.getDwellTimeRemaining() > 0) {
                info.append("Waiting: ").append(String.format("%.1f", vehicle.getDwellTimeRemaining())).append(" sec remaining\n");
            }

            if (vehicle.hasActivePath()) {
                info.append("Moving: Yes (path active)\n");
            }
        } else {
            info.append("Route: None assigned\n");
        }

        detailsLabel.setText(info.toString());
    }

    /**
     * Updates the status message displayed in the panel.
     * Displays a clean, user-friendly status with subtle styling.
     *
     * @param status the status message to display
     */
    public void setStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            statusLabel.setText("Ready");
            setMessageState(statusLabel, "muted-message");
        } else {
            statusLabel.setText(status);
            setMessageState(statusLabel, "status-message");
        }
    }

    /**
     * Updates the error message displayed in the panel.
     * Displays errors with clear visual indication and helpful formatting.
     *
     * @param error the error message to display, or null/empty to clear
     */
    public void setError(String error) {
        if (error == null || error.trim().isEmpty()) {
            errorLabel.setText("");
            setMessageState(errorLabel, null);
        } else {
            // Format error message to be more user-friendly
            String formattedError = formatErrorMessage(error);
            errorLabel.setText("Warning: " + formattedError);
            setMessageState(errorLabel, "error-message");
        }
    }

    /**
     * Displays a success message with positive visual feedback.
     *
     * @param message the success message to display
     */
    public void setSuccess(String message) {
        if (message == null || message.trim().isEmpty()) {
            errorLabel.setText("");
            setMessageState(errorLabel, null);
        } else {
            errorLabel.setText("Success: " + message);
            setMessageState(errorLabel, "success-message");
        }
    }

    /**
     * Updates the compact economy summary shown in the info panel.
     *
     * @param balance current player balance
     * @param income last simulated income amount
     * @param costs last simulated costs amount
     * @param netChange last simulated net change
     * @param bankrupt true when the player is bankrupt
     */
    public void setEconomyValues(double balance, double income, double costs, double netChange, boolean bankrupt) {
        setRouteEconomyValues(balance, income, costs, netChange, 0, bankrupt);
    }

    /**
     * Updates the route-based economy summary shown in the info panel.
     *
     * @param balance current player balance
     * @param revenue total delivery revenue recorded for routes
     * @param runningCosts total arrival running costs recorded for routes
     * @param netProfit total route net profit
     * @param deliveries number of successful route deliveries
     * @param bankrupt true when the player is bankrupt
     */
    public void setRouteEconomyValues(
            double balance,
            double revenue,
            double runningCosts,
            double netProfit,
            int deliveries,
            boolean bankrupt
    ) {
        economyBalance = balance;
        routeRevenue = Math.max(0.0, revenue);
        routeRunningCosts = Math.max(0.0, runningCosts);
        routeNetProfit = netProfit;
        routeDeliveries = Math.max(0, deliveries);
        economyBankrupt = bankrupt;

        renderEconomyValues();
    }

    private void renderEconomyValues() {
        StringBuilder info = new StringBuilder();
        info.append("Balance: $").append((long) Math.floor(Math.max(0.0, economyBalance))).append("\n");

        if (economyExpanded) {
            info.append("Route Revenue: $").append(String.format("%.1f", routeRevenue)).append("\n");
            info.append("Route Running Costs: $").append(String.format("%.1f", routeRunningCosts)).append("\n");
            info.append("Route Net Profit: ").append(formatSignedMoney(routeNetProfit)).append("\n");
            info.append("Deliveries: ").append(routeDeliveries).append("\n");
            info.append("State: ").append(economyBankrupt ? "BANKRUPT" : "Stable");
        } else {
            info.append("Route Net: ").append(formatSignedMoney(routeNetProfit)).append("\n");
            info.append("Deliveries: ").append(routeDeliveries).append("\n");
            info.append("State: ").append(economyBankrupt ? "BANKRUPT" : "Stable");
        }

        economyLabel.setText(info.toString());
        economyLabel.getStyleClass().remove("economy-alert");
        if (economyBankrupt) {
            economyLabel.getStyleClass().add("economy-alert");
        }
    }

    private void updateEconomyToggleText() {
        if (economyExpanded) {
            economyDetailsToggle.setText("Economy Details: Expanded");
        } else {
            economyDetailsToggle.setText("Economy Details: Compact");
        }
    }

    /**
     * Clears all messages (status, error, success).
     */
    public void clearMessages() {
        setStatus("");
        setError("");
    }

    /**
     * Formats error messages to be more user-friendly.
     */
    private String formatErrorMessage(String error) {
        if (error == null) return "";

        // Make common error messages more friendly
        String lower = error.toLowerCase();

        if (lower.contains("not enough money")) {
            return "Insufficient funds: " + error;
        }
        if (lower.contains("cannot build") || lower.contains("cannot place")) {
            return "Construction not possible: " + error;
        }
        if (lower.contains("full")) {
            return "Capacity limit reached: " + error;
        }
        if (lower.contains("not found")) {
            return "Item not found: " + error;
        }

        return error;
    }

    private String formatSignedMoney(double value) {
        String sign = value >= 0.0 ? "+" : "-";
        return sign + "$" + String.format("%.1f", Math.abs(value));
    }

    private void setMessageState(Label label, String stateClass) {
        label.getStyleClass().removeAll("status-message", "muted-message", "error-message", "success-message");
        if (stateClass != null && !label.getStyleClass().contains(stateClass)) {
            label.getStyleClass().add(stateClass);
        }
    }

    /**
     * Clears all object-specific information from the panel.
     */
    public void clearInfo() {
        detailsLabel.setText("Select a tile or object to view details...");
    }
}
