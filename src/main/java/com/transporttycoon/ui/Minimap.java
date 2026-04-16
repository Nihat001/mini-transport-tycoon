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
 * Mini-map component showing an overview of the entire game world.
 *
 * <p>This panel displays a scaled-down version of the map with simplified
 * rendering showing terrain, roads, cities, facilities, garages, and vehicles
 * for quick navigation and situational awareness.</p>
 *
 * <p>M3-31: Renders roads, locations (cities, facilities, garages), and vehicles</p>
 */
public class Minimap extends Pane {

    private static final int MINI_TILE_SIZE = 4; // Small tiles for overview
    private static final int MAX_SIZE = 150; // Maximum minimap dimension in pixels

    private GameMap gameMap;
    private List<Vehicle> vehicles = new ArrayList<>();
    private BiConsumer<Integer, Integer> clickHandler;

    // Viewport tracking for main map view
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
     * Sets the game map to display and updates the minimap.
     *
     * @param gameMap the game map to display
     */
    public void setGameMap(GameMap gameMap) {
        this.gameMap = gameMap;
        if (gameMap != null) {
            calculateScaleFactor();
        }
        requestRender();
    }

    /**
     * Sets the handler for minimap clicks to navigate the main map.
     *
     * @param handler callback with x,y tile coordinates
     */
    public void setOnMinimapClick(BiConsumer<Integer, Integer> handler) {
        this.clickHandler = handler;
    }

    /**
     * Updates the current viewport rectangle position.
     *
     * @param x viewport x position in tiles
     * @param y viewport y position in tiles
     * @param width viewport width in tiles
     * @param height viewport height in tiles
     */
    public void setViewPort(int x, int y, int width, int height) {
        this.viewPortX = x;
        this.viewPortY = y;
        this.viewPortWidth = width;
        this.viewPortHeight = height;
        requestRender();
    }

    /**
     * Sets the vehicles to display on the minimap.
     *
     * @param vehicles list of vehicles
     */
    public void setVehicles(List<Vehicle> vehicles) {
        this.vehicles = vehicles != null ? new ArrayList<>(vehicles) : new ArrayList<>();
        requestRender();
    }

    /**
     * Refreshes the minimap rendering.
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

    /**
     * Renders the minimap showing terrain, roads, locations, and vehicles.
     * M3-31: Comprehensive rendering of all game elements.
     */
    private void renderMinimap() {
        getChildren().clear();

        if (gameMap == null) {
            return;
        }

        int tileSize = (int) Math.max(1, MINI_TILE_SIZE * scaleFactor);

        // Render terrain base layer
        renderTerrain(tileSize);

        // Render roads layer
        renderRoads(tileSize);

        // Render locations layer (cities, facilities, garages)
        renderLocations(tileSize);

        // Render vehicles layer
        renderVehicles(tileSize);

        // Render viewport indicator
        renderViewport(tileSize);

        // Add click handler for navigation
        setOnMouseClicked(this::handleMinimapClick);
    }

    /**
     * Renders the terrain base layer.
     */
    private void renderTerrain(int tileSize) {
        for (int y = 0; y < gameMap.getHeight(); y++) {
            for (int x = 0; x < gameMap.getWidth(); x++) {
                Tile tile = gameMap.getTile(x, y);
                if (tile != null) {
                    Rectangle rect = new Rectangle(x * tileSize, y * tileSize, tileSize, tileSize);
                    rect.setFill(getMinimapColor(tile.getTileType()));
                    rect.setStroke(null);
                    getChildren().add(rect);
                }
            }
        }
    }

    /**
     * Renders the roads layer.
     */
    private void renderRoads(int tileSize) {
        for (int y = 0; y < gameMap.getHeight(); y++) {
            for (int x = 0; x < gameMap.getWidth(); x++) {
                if (gameMap.hasRoad(x, y)) {
                    Rectangle road = new Rectangle(
                            x * tileSize,
                            y * tileSize,
                            tileSize,
                            tileSize
                    );
                    road.setFill(Color.SADDLEBROWN);
                    getChildren().add(road);
                }
            }
        }
    }

    /**
     * Renders locations: cities, facilities, and garages.
     */
    private void renderLocations(int tileSize) {
        // Render cities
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

        // Render facilities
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

        // Render garages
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
    }

    /**
     * Renders vehicles with type-specific colors.
     */
    private void renderVehicles(int tileSize) {
        if (vehicles == null) {
            return;
        }

        for (Vehicle vehicle : vehicles) {
            int vx = (int) vehicle.getPositionX();
            int vy = (int) vehicle.getPositionY();

            Rectangle vehicleRect = new Rectangle(
                    vx * tileSize,
                    vy * tileSize,
                    Math.max(2, tileSize),
                    Math.max(2, tileSize)
            );

            // Different colors for different vehicle types
            Color vehicleColor = getVehicleColor(vehicle.getType());
            vehicleRect.setFill(vehicleColor);
            vehicleRect.setStroke(Color.BLACK);
            vehicleRect.setStrokeWidth(0.5);
            getChildren().add(vehicleRect);
        }
    }

    /**
     * Renders the viewport indicator showing visible area.
     */
    private void renderViewport(int tileSize) {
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
    }

    /**
     * Handles clicks on the minimap for navigation.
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

    /**
     * Gets the preferred width for this minimap based on map size.
     *
     * @return preferred width in pixels
     */
    public double getMinimapWidth() {
        if (gameMap == null) return MAX_SIZE;
        int tileSize = (int) Math.max(1, MINI_TILE_SIZE * scaleFactor);
        return Math.min(MAX_SIZE, gameMap.getWidth() * tileSize + 4);
    }

    /**
     * Gets the preferred height for this minimap based on map size.
     *
     * @return preferred height in pixels
     */
    public double getMinimapHeight() {
        if (gameMap == null) return MAX_SIZE;
        int tileSize = (int) Math.max(1, MINI_TILE_SIZE * scaleFactor);
        return Math.min(MAX_SIZE, gameMap.getHeight() * tileSize + 4);
    }
}
