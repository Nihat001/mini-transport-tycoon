package com.transporttycoon.ui;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.model.tile.TileType;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleType;
import javafx.application.Platform;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Mini-map component with navigation and viewport indication (M3-32).
 *
 * <p>This panel displays a scaled-down version of the map with:
 * <ul>
 *   <li>Full terrain, roads, cities, facilities, and garage rendering</li>
 *   <li>Vehicle positions updated in real-time</li>
 *   <li>Viewport rectangle showing current visible area</li>
 *   <li>Click-to-navigate functionality</li>
 * </ul>
 * </p>
 */
public class Minimap extends Pane {

    private static final int MINI_TILE_SIZE = 4;
    private static final int MAX_SIZE = 150;

    private GameMap gameMap;
    private List<Vehicle> vehicles = new ArrayList<>();
    private BiConsumer<Integer, Integer> clickHandler;

    // Viewport tracking
    private int viewPortX = 0;
    private int viewPortY = 0;
    private int viewPortWidth = 10;
    private int viewPortHeight = 10;

    private double scaleFactor = 1.0;

    /**
     * Creates a new minimap with no map loaded.
     */
    public Minimap() {
        this.gameMap = null;
        setStyle("-fx-border-color: gray; -fx-background-color: #222;");
    }

    /**
     * Sets the game map to display.
     */
    public void setGameMap(GameMap gameMap) {
        this.gameMap = gameMap;
        if (gameMap != null) {
            calculateScaleFactor();
        }
        requestRender();
    }

    /**
     * Sets the handler for minimap clicks.
     */
    public void setOnMinimapClick(BiConsumer<Integer, Integer> handler) {
        this.clickHandler = handler;
    }

    /**
     * Updates the viewport rectangle (M3-32).
     * Shows which area of the map is currently visible.
     */
    public void setViewPort(int x, int y, int width, int height) {
        this.viewPortX = x;
        this.viewPortY = y;
        this.viewPortWidth = width;
        this.viewPortHeight = height;
        requestRender();
    }

    /**
     * Sets vehicles to display.
     */
    public void setVehicles(List<Vehicle> vehicles) {
        this.vehicles = vehicles != null ? new ArrayList<>(vehicles) : new ArrayList<>();
        requestRender();
    }

    /**
     * Refreshes the minimap.
     */
    public void refresh() {
        requestRender();
    }

    private void calculateScaleFactor() {
        if (gameMap == null) return;
        int mapPixelWidth = gameMap.getWidth() * MINI_TILE_SIZE;
        int mapPixelHeight = gameMap.getHeight() * MINI_TILE_SIZE;
        double scaleX = MAX_SIZE / (double) mapPixelWidth;
        double scaleY = MAX_SIZE / (double) mapPixelHeight;
        scaleFactor = Math.min(1.0, Math.min(scaleX, scaleY));
    }

    private void requestRender() {
        if (Platform.isFxApplicationThread()) {
            renderMinimap();
        } else {
            Platform.runLater(this::renderMinimap);
        }
    }

    private void renderMinimap() {
        getChildren().clear();
        if (gameMap == null) return;

        int tileSize = (int) Math.max(1, MINI_TILE_SIZE * scaleFactor);

        // Terrain
        for (int y = 0; y < gameMap.getHeight(); y++) {
            for (int x = 0; x < gameMap.getWidth(); x++) {
                Tile tile = gameMap.getTile(x, y);
                if (tile != null) {
                    Rectangle rect = new Rectangle(x * tileSize, y * tileSize, tileSize, tileSize);
                    rect.setFill(getMinimapColor(tile.getTileType()));
                    getChildren().add(rect);
                }
            }
        }

        // Roads
        for (int y = 0; y < gameMap.getHeight(); y++) {
            for (int x = 0; x < gameMap.getWidth(); x++) {
                if (gameMap.hasRoad(x, y)) {
                    Rectangle road = new Rectangle(x * tileSize, y * tileSize, tileSize, tileSize);
                    road.setFill(Color.SADDLEBROWN);
                    getChildren().add(road);
                }
            }
        }

        // Cities
        if (gameMap.getCities() != null) {
            for (City city : gameMap.getCities()) {
                Rectangle cityRect = new Rectangle(
                        city.getStartX() * tileSize,
                        city.getStartY() * tileSize,
                        city.getWidth() * tileSize,
                        city.getHeight() * tileSize
                );
                cityRect.setFill(Color.ORANGE);
                cityRect.setOpacity(0.6);
                getChildren().add(cityRect);
            }
        }

        // Facilities
        if (gameMap.getFacilities() != null) {
            for (IndustrialFacility facility : gameMap.getFacilities()) {
                Rectangle facilityRect = new Rectangle(
                        facility.getStartX() * tileSize,
                        facility.getStartY() * tileSize,
                        facility.getWidth() * tileSize,
                        facility.getHeight() * tileSize
                );
                facilityRect.setFill(Color.PURPLE);
                facilityRect.setOpacity(0.6);
                getChildren().add(facilityRect);
            }
        }

        // Garages
        List<Garage> garages = gameMap.getGarages();
        if (garages != null) {
            for (Garage garage : garages) {
                Rectangle garageRect = new Rectangle(
                        garage.getX() * tileSize,
                        garage.getY() * tileSize,
                        tileSize,
                        tileSize
                );
                garageRect.setFill(Color.DARKRED);
                getChildren().add(garageRect);
            }
        }

        // Vehicles
        if (vehicles != null) {
            for (Vehicle vehicle : vehicles) {
                int vx = (int) vehicle.getPositionX();
                int vy = (int) vehicle.getPositionY();
                Rectangle vehicleRect = new Rectangle(
                        vx * tileSize,
                        vy * tileSize,
                        Math.max(2, tileSize),
                        Math.max(2, tileSize)
                );
                vehicleRect.setFill(getVehicleColor(vehicle.getType()));
                vehicleRect.setStroke(Color.BLACK);
                vehicleRect.setStrokeWidth(0.5);
                getChildren().add(vehicleRect);
            }
        }

        // Viewport indicator (M3-32)
        Rectangle viewPortRect = new Rectangle(
                viewPortX * tileSize,
                viewPortY * tileSize,
                viewPortWidth * tileSize,
                viewPortHeight * tileSize
        );
        viewPortRect.setFill(Color.TRANSPARENT);
        viewPortRect.setStroke(Color.WHITE);
        viewPortRect.setStrokeWidth(2);
        getChildren().add(viewPortRect);

        // Click handler for navigation (M3-32)
        setOnMouseClicked(this::handleMinimapClick);
    }

    /**
     * Handles clicks on the minimap for navigation (M3-32).
     */
    private void handleMinimapClick(MouseEvent event) {
        if (clickHandler == null || gameMap == null) return;

        int tileSize = (int) Math.max(1, MINI_TILE_SIZE * scaleFactor);
        int x = (int) (event.getX() / tileSize);
        int y = (int) (event.getY() / tileSize);

        // Clamp to map bounds
        x = Math.max(0, Math.min(x, gameMap.getWidth() - 1));
        y = Math.max(0, Math.min(y, gameMap.getHeight() - 1));

        clickHandler.accept(x, y);
    }

    private Color getMinimapColor(TileType type) {
        return switch (type) {
            case PLAIN -> Color.DARKGREEN;
            case FOREST -> Color.GREEN;
            case WATER -> Color.DARKBLUE;
            case BRIDGE -> Color.SADDLEBROWN;
        };
    }

    private Color getVehicleColor(VehicleType type) {
        return switch (type) {
            case BUS -> Color.GOLD;
            case TRUCK -> Color.DODGERBLUE;
            default -> Color.GRAY;
        };
    }

    public double getMinimapWidth() {
        if (gameMap == null) return MAX_SIZE;
        int tileSize = (int) Math.max(1, MINI_TILE_SIZE * scaleFactor);
        return Math.min(MAX_SIZE, gameMap.getWidth() * tileSize + 4);
    }

    public double getMinimapHeight() {
        if (gameMap == null) return MAX_SIZE;
        int tileSize = (int) Math.max(1, MINI_TILE_SIZE * scaleFactor);
        return Math.min(MAX_SIZE, gameMap.getHeight() * tileSize + 4);
    }
}
