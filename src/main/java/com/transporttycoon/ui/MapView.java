package com.transporttycoon.ui;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.tile.Tile;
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
import java.util.function.Consumer;

/**
 * JavaFX component for rendering the game map.
 *
 * <p>This panel displays the tile-based map using a simple top-down view.
 * Each tile is rendered as a colored rectangle. Future enhancements may
 * include isometric projection for 2.5D graphics.</p>
 */
public class MapView extends Pane {

    private static final int TILE_SIZE = 32; // pixels per tile

    private GameMap gameMap;
    private List<Garage> garages = new ArrayList<>();
    private List<Vehicle> vehicles = new ArrayList<>();
    private BiConsumer<Integer, Integer> tileClickHandler;
    private Consumer<Vehicle> vehicleClickHandler;

    // Selection highlighting
    private int selectedTileX = -1;
    private int selectedTileY = -1;
    private boolean selectionActive = false;

    // Selection highlighting
    private int selectedTileX = -1;
    private int selectedTileY = -1;
    private boolean selectionActive = false;

    /**
     * Creates a new map view with no map loaded.
     */
    public MapView() {
        this.gameMap = null;
    }

    /**
     * Sets the game map to render and updates the display.
     *
     * @param gameMap the game map to display
     */
    public void setGameMap(GameMap gameMap) {
        this.gameMap = gameMap;
        requestRender();
    }

    /**
     * Sets the handler that is called when a tile is clicked.
     *
     * @param handler the handler with x,y tile coordinates
     */
    public void setOnTileClick(BiConsumer<Integer, Integer> handler) {
        this.tileClickHandler = handler;
    }

    /**
     * Sets the handler that is called when a vehicle is clicked.
     *
     * @param handler the handler with the clicked vehicle
     */
    public void setOnVehicleClick(Consumer<Vehicle> handler) {
        this.vehicleClickHandler = handler;
    }

    /**
     * Sets the garages to display as overlays.
     *
     * @param garages list of garages
     */
    public void setGarages(List<Garage> garages) {
        this.garages = garages != null ? new ArrayList<>(garages) : new ArrayList<>();
        requestRender();
    }

    /**
     * Sets the vehicles to display on the map and refreshes the view.
     * @param vehicles list of vehicles (may be null)
     */
    public void setVehicles(List<Vehicle> vehicles) {
        this.vehicles = vehicles != null ? new ArrayList<>(vehicles) : new ArrayList<>();
        requestRender();
    }

    /**
     * Rebuilds the vehicle overlay list from the vehicles stored in garages.
     *
     * <p>All vehicles currently stored in garages are shown on the map. Newly
     * bought vehicles therefore appear immediately on their garage tile.</p>
     */
    public void syncVehiclesFromGarages() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::syncVehiclesFromGarages);
            return;
        }

        if (gameMap == null) {
            this.vehicles = new ArrayList<>();
            renderMap();
            return;
        }

        List<Vehicle> garageVehicles = new ArrayList<>();
        for (Garage garage : gameMap.getGarages()) {
            for (Vehicle vehicle : garage.getStoredVehicles()) {
                if (vehicle != null) {
                    garageVehicles.add(vehicle);
                }
            }
        }

        this.vehicles = garageVehicles;
        renderMap();
    }

    /**
     * Refreshes the map rendering.
     */
    public void refresh() {
        requestRender();
    }

    /**
     * Sets the currently selected tile for highlighting.
     *
     * @param x the x coordinate of the selected tile
     * @param y the y coordinate of the selected tile
     */
    public void setSelectedTile(int x, int y) {
        this.selectedTileX = x;
        this.selectedTileY = y;
        this.selectionActive = true;
        requestRender();
    }

    /**
     * Clears the current tile selection highlight.
     */
    public void clearSelection() {
        this.selectionActive = false;
        this.selectedTileX = -1;
        this.selectedTileY = -1;
        requestRender();
    }

    private void requestRender() {
        if (Platform.isFxApplicationThread()) {
            renderMap();
        } else {
            Platform.runLater(this::renderMap);
        }
    }

    /**
     * Renders the current game map by drawing tiles and garage markers.
     */
    private void renderMap() {
        getChildren().clear();
        if (gameMap == null) {
            return;
        }

        for (int y = 0; y < gameMap.getHeight(); y++) {
            for (int x = 0; x < gameMap.getWidth(); x++) {
                Tile tile = gameMap.getTile(x, y);
                if (tile != null) {
                    Rectangle rect = new Rectangle(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                    rect.setFill(getTileColor(tile));
                    rect.setStroke(Color.BLACK);
                    rect.setStrokeWidth(0.5);
                    final int tileX = x;
                    final int tileY = y;
                    rect.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
                        if (tileClickHandler != null) {
                            tileClickHandler.accept(tileX, tileY);
                        }
                    });
                    getChildren().add(rect);

                    if (gameMap.hasRoad(x, y)) {
                        Rectangle road = new Rectangle(
                                x * TILE_SIZE + 4,
                                y * TILE_SIZE + (TILE_SIZE * 0.35),
                                TILE_SIZE - 8,
                                TILE_SIZE * 0.3
                        );
                        road.setFill(Color.SADDLEBROWN);
                        road.setOpacity(0.95);
                        road.setStroke(Color.BLACK);
                        road.setStrokeWidth(0.25);
                        road.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
                            if (tileClickHandler != null) tileClickHandler.accept(tileX, tileY);
                        });
                        getChildren().add(road);
                    }
                }
            }
        }

        // Draw garage overlay markers on top of tiles
        if (garages != null) {
            for (Garage garage : garages) {
                int gx = garage.getX();
                int gy = garage.getY();
                Rectangle marker = new Rectangle(
                        gx * TILE_SIZE + TILE_SIZE * 0.1,
                        gy * TILE_SIZE + TILE_SIZE * 0.1,
                        TILE_SIZE * 0.8,
                        TILE_SIZE * 0.8
                );
                marker.setFill(Color.DARKRED);
                marker.setStroke(Color.BLACK);
                marker.setStrokeWidth(1);
                marker.setOpacity(0.8);
                marker.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
                    if (tileClickHandler != null) tileClickHandler.accept(gx, gy);
                });
                getChildren().add(marker);
            }
        }

        // Draw city overlay markers covering their footprint
        if (gameMap != null && gameMap.getCities() != null) {
            for (City city : gameMap.getCities()) {
                int cityX = city.getStartX() * TILE_SIZE;
                int cityY = city.getStartY() * TILE_SIZE;
                int cityWidth = city.getWidth() * TILE_SIZE;
                int cityHeight = city.getHeight() * TILE_SIZE;
                
                Rectangle cityMarker = new Rectangle(cityX, cityY, cityWidth, cityHeight);
                cityMarker.setFill(Color.ORANGE);
                cityMarker.setStroke(Color.DARKORANGE);
                cityMarker.setStrokeWidth(1.5);
                cityMarker.setOpacity(0.7);
                
                // Add hover effect by clicking on city
                BiConsumer<Integer, Integer> finalTileClickHandler = tileClickHandler;
                cityMarker.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
                    if (finalTileClickHandler != null) {
                        finalTileClickHandler.accept(city.getStartX(), city.getStartY());
                    }
                });
                getChildren().add(cityMarker);
            }
        }

        // Draw vehicles on top of everything
        if (vehicles != null) {
            for (Vehicle vehicle : vehicles) {
                // positionX/Y are already in tile-centre units (e.g. 3.5 for tile 3)
                // so multiply directly — do NOT add another 0.5
                double centerX = vehicle.getPositionX() * TILE_SIZE;
                double centerY = vehicle.getPositionY() * TILE_SIZE;
                double size = TILE_SIZE * 0.55;
                Rectangle vehicleShape = new Rectangle(
                        centerX - (size / 2.0),
                        centerY - (size / 2.0),
                        size,
                        size
                );
                VehicleType type = vehicle.getType();
                Color fill = switch (type) {
                    case BUS -> Color.GOLD;
                    case TRUCK -> Color.DODGERBLUE;
                    default -> Color.GRAY;
                };
                vehicleShape.setFill(fill);
                vehicleShape.setStroke(Color.BLACK);
                vehicleShape.setStrokeWidth(0.75);
                vehicleShape.setOpacity(0.95);

                // Add click handler for vehicle selection
                Consumer<Vehicle> finalVehicleClickHandler = vehicleClickHandler;
                vehicleShape.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
                    if (finalVehicleClickHandler != null) {
                        finalVehicleClickHandler.accept(vehicle);
                    }
                    e.consume(); // Prevent tile click when vehicle is clicked
                });

                getChildren().add(vehicleShape);
            }
        }

        // Draw selection highlight on top of everything
        if (selectionActive && selectedTileX >= 0 && selectedTileY >= 0) {
            Rectangle highlight = new Rectangle(
                    selectedTileX * TILE_SIZE,
                    selectedTileY * TILE_SIZE,
                    TILE_SIZE,
                    TILE_SIZE
            );
            highlight.setFill(Color.TRANSPARENT);
            highlight.setStroke(Color.YELLOW);
            highlight.setStrokeWidth(3);
            highlight.setOpacity(0.8);
            getChildren().add(highlight);

            // Add a second inner highlight for better visibility
            Rectangle innerHighlight = new Rectangle(
                    selectedTileX * TILE_SIZE + 2,
                    selectedTileY * TILE_SIZE + 2,
                    TILE_SIZE - 4,
                    TILE_SIZE - 4
            );
            innerHighlight.setFill(Color.TRANSPARENT);
            innerHighlight.setStroke(Color.WHITE);
            innerHighlight.setStrokeWidth(1);
            innerHighlight.setOpacity(0.9);
            getChildren().add(innerHighlight);
        }
    }

    /**
     * Returns the color to use for rendering a tile.
     *
     * <p>This implementation shows different colors for different terrain types.</p>
     *
     * @param tile the tile to get color for
     * @return the color for the tile
     */
    private Color getTileColor(Tile tile) {
        if (tile == null) {
            return Color.BLACK;
        }

        return switch (tile.getTileType()) {
            case PLAIN -> Color.GREEN;
            case FOREST -> Color.DARKGREEN;
            case WATER -> Color.BLUE;
            case BRIDGE -> Color.BROWN;
        };
    }

}