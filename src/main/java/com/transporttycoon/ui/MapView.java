package com.transporttycoon.ui;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleType;
import javafx.application.Platform;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * JavaFX component for rendering the game map.
 *
 * <p>This panel displays the tile-based map using a 2.5D isometric-style
 * projection while preserving logical tile coordinates for gameplay.</p>
 */
public class MapView extends Pane {

    private static final double TILE_WIDTH = 64.0;
    private static final double TILE_HEIGHT = 32.0;
    private static final double TILE_ELEVATION = 12.0;
    private static final double MAP_MARGIN = 24.0;

    private final IsometricProjection projection =
            new IsometricProjection(TILE_WIDTH, TILE_HEIGHT, TILE_ELEVATION);

    private GameMap gameMap;
    private List<Garage> garages = new ArrayList<>();
    private List<Vehicle> vehicles = new ArrayList<>();
    private BiConsumer<Integer, Integer> tileClickHandler;
    private Consumer<Vehicle> vehicleClickHandler;

    // Selection highlighting
    private int selectedTileX = -1;
    private int selectedTileY = -1;
    private boolean selectionActive = false;

    // Camera offset in screen-space pixels.
    private double cameraOffsetX = 0.0;
    private double cameraOffsetY = 0.0;

    /**
     * Creates a new map view with no map loaded.
     */
    public MapView() {
        this.gameMap = null;

        // Keep map drawings within the center region so side panels stay visible.
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);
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

    /**
     * Pans the map view by a screen-space delta.
     *
     * @param deltaX horizontal delta in pixels
     * @param deltaY vertical delta in pixels
     */
    public void panBy(double deltaX, double deltaY) {
        if (gameMap == null) {
            return;
        }

        cameraOffsetX += deltaX;
        cameraOffsetY += deltaY;
        clampCameraOffsets(computeMapDimensions());
        requestRender();
    }

    /**
     * Centers the viewport on a logical tile coordinate.
     *
     * @param tileX logical X coordinate (supports fractional values)
     * @param tileY logical Y coordinate (supports fractional values)
     */
    public void centerOnTile(double tileX, double tileY) {
        if (gameMap == null) {
            return;
        }

        MapDimensions mapDimensions = computeMapDimensions();
        double viewportWidth = getWidth() > 1.0 ? getWidth() : mapDimensions.width();
        double viewportHeight = getHeight() > 1.0 ? getHeight() : mapDimensions.height();

        IsometricProjection.ScreenPoint basePoint =
                projection.tileToScreen(tileX, tileY, mapDimensions.baseOriginX(), mapDimensions.baseOriginY());

        cameraOffsetX = (viewportWidth / 2.0) - basePoint.x();
        cameraOffsetY = (viewportHeight / 2.0) - basePoint.y();
        clampCameraOffsets(mapDimensions);
        requestRender();
    }

    /**
     * Returns the currently visible viewport bounds in logical tile units.
     */
    public ViewportTileBounds getViewportTileBounds() {
        if (gameMap == null) {
            return new ViewportTileBounds(0, 0, 1, 1);
        }

        RenderContext context = createRenderContext();
        double viewportWidth = getWidth() > 1.0 ? getWidth() : context.width();
        double viewportHeight = getHeight() > 1.0 ? getHeight() : context.height();

        double minTileX = Double.POSITIVE_INFINITY;
        double minTileY = Double.POSITIVE_INFINITY;
        double maxTileX = Double.NEGATIVE_INFINITY;
        double maxTileY = Double.NEGATIVE_INFINITY;

        double[][] corners = new double[][] {
                {0.0, 0.0},
                {viewportWidth, 0.0},
                {0.0, viewportHeight},
                {viewportWidth, viewportHeight}
        };

        for (double[] corner : corners) {
            IsometricProjection.ScreenPoint tilePoint =
                    screenToTile(corner[0], corner[1], context.originX(), context.originY());

            minTileX = Math.min(minTileX, tilePoint.x());
            minTileY = Math.min(minTileY, tilePoint.y());
            maxTileX = Math.max(maxTileX, tilePoint.x());
            maxTileY = Math.max(maxTileY, tilePoint.y());
        }

        int startX = clamp((int) Math.floor(minTileX), 0, Math.max(0, gameMap.getWidth() - 1));
        int startY = clamp((int) Math.floor(minTileY), 0, Math.max(0, gameMap.getHeight() - 1));
        int endX = clamp((int) Math.ceil(maxTileX), 0, Math.max(0, gameMap.getWidth() - 1));
        int endY = clamp((int) Math.ceil(maxTileY), 0, Math.max(0, gameMap.getHeight() - 1));

        int width = Math.max(1, endX - startX + 1);
        int height = Math.max(1, endY - startY + 1);
        return new ViewportTileBounds(startX, startY, width, height);
    }

    private void requestRender() {
        if (Platform.isFxApplicationThread()) {
            renderMap();
        } else {
            Platform.runLater(this::renderMap);
        }
    }

    /**
     * Renders the current game map using an isometric-style projection.
     */
    private void renderMap() {
        getChildren().clear();
        if (gameMap == null) {
            return;
        }

        RenderContext context = createRenderContext();
        setPrefSize(context.width(), context.height());
        setMinSize(0.0, 0.0);

        renderTerrainAndRoads(context);
        renderCityFootprints(context);
        renderFacilityFootprints(context);
        renderGarageMarkers(context);
        renderAvailableStops(context, collectAssignedStopKeys());
        renderRouteStopMarkers(context);
        renderVehicles(context);
        renderSelection(context);
    }

    private Set<String> collectAssignedStopKeys() {
        Set<String> keys = new HashSet<>();
        if (gameMap == null || gameMap.getRoutes() == null) {
            return keys;
        }

        for (Route route : gameMap.getRoutes()) {
            for (Stop stop : route.getStops()) {
                if (stop != null) {
                    keys.add(stopKey(stop));
                }
            }
        }
        return keys;
    }

    private String stopKey(Stop stop) {
        if (stop.getId() != null) {
            return stop.getId();
        }
        return String.format("%.2f:%.2f", stop.getPositionX(), stop.getPositionY());
    }

    private RenderContext createRenderContext() {
        MapDimensions mapDimensions = computeMapDimensions();
        clampCameraOffsets(mapDimensions);

        return new RenderContext(
                mapDimensions.baseOriginX() + cameraOffsetX,
                mapDimensions.baseOriginY() + cameraOffsetY,
                mapDimensions.width(),
                mapDimensions.height());
    }

    private MapDimensions computeMapDimensions() {
        double mapWidthInPixels = (gameMap.getWidth() + gameMap.getHeight()) * projection.getHalfTileWidth()
                + projection.getTileWidth() + (2 * MAP_MARGIN);
        double mapHeightInPixels = (gameMap.getWidth() + gameMap.getHeight()) * projection.getHalfTileHeight()
                + projection.getTileHeight() + projection.getTileElevation() + (2 * MAP_MARGIN);

        double baseOriginX = gameMap.getHeight() * projection.getHalfTileWidth() + projection.getHalfTileWidth() + MAP_MARGIN;
        double baseOriginY = MAP_MARGIN + projection.getTileElevation();

        return new MapDimensions(baseOriginX, baseOriginY, mapWidthInPixels, mapHeightInPixels);
    }

    private void clampCameraOffsets(MapDimensions mapDimensions) {
        double viewportWidth = getWidth() > 1.0 ? getWidth() : mapDimensions.width();
        double viewportHeight = getHeight() > 1.0 ? getHeight() : mapDimensions.height();

        if (viewportWidth >= mapDimensions.width()) {
            cameraOffsetX = (viewportWidth - mapDimensions.width()) / 2.0;
        } else {
            double minOffsetX = viewportWidth - mapDimensions.width();
            cameraOffsetX = Math.max(minOffsetX, Math.min(0.0, cameraOffsetX));
        }

        if (viewportHeight >= mapDimensions.height()) {
            cameraOffsetY = (viewportHeight - mapDimensions.height()) / 2.0;
        } else {
            double minOffsetY = viewportHeight - mapDimensions.height();
            cameraOffsetY = Math.max(minOffsetY, Math.min(0.0, cameraOffsetY));
        }
    }

    private IsometricProjection.ScreenPoint screenToTile(double screenX, double screenY, double originX, double originY) {
        double a = (screenX - originX) / projection.getHalfTileWidth();
        double b = (screenY - originY) / projection.getHalfTileHeight();

        double tileX = (a + b) / 2.0;
        double tileY = (b - a) / 2.0;
        return new IsometricProjection.ScreenPoint(tileX, tileY);
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private void renderTerrainAndRoads(RenderContext context) {
        for (int y = 0; y < gameMap.getHeight(); y++) {
            for (int x = 0; x < gameMap.getWidth(); x++) {
                Tile tile = gameMap.getTile(x, y);
                if (tile == null) {
                    continue;
                }

                IsometricProjection.ScreenPoint point =
                        projection.tileToScreen(x, y, context.originX(), context.originY());
                drawTileBlock(x, y, point, getTileColor(tile));

                if (gameMap.hasRoad(x, y)) {
                    drawRoadOverlay(x, y, point);
                }
            }
        }
    }

    private void drawTileBlock(int tileX, int tileY, IsometricProjection.ScreenPoint point, Color baseColor) {
        Polygon westFace = new Polygon(projection.createWestFace(point.x(), point.y()));
        westFace.setFill(baseColor.deriveColor(0.0, 1.0, 0.65, 1.0));
        westFace.setStroke(Color.color(0, 0, 0, 0.15));
        westFace.setStrokeWidth(0.5);

        Polygon eastFace = new Polygon(projection.createEastFace(point.x(), point.y()));
        eastFace.setFill(baseColor.deriveColor(0.0, 1.0, 0.8, 1.0));
        eastFace.setStroke(Color.color(0, 0, 0, 0.15));
        eastFace.setStrokeWidth(0.5);

        Polygon topFace = new Polygon(projection.createDiamond(point.x(), point.y()));
        topFace.setFill(baseColor);
        topFace.setStroke(Color.color(0, 0, 0, 0.45));
        topFace.setStrokeWidth(0.75);

        addTileClickHandler(westFace, tileX, tileY);
        addTileClickHandler(eastFace, tileX, tileY);
        addTileClickHandler(topFace, tileX, tileY);

        getChildren().add(westFace);
        getChildren().add(eastFace);
        getChildren().add(topFace);
    }

    private void drawRoadOverlay(int tileX, int tileY, IsometricProjection.ScreenPoint point) {
        Polygon road = new Polygon(projection.createInsetDiamond(point.x(), point.y(), 0.52));
        road.setFill(Color.SADDLEBROWN);
        road.setOpacity(0.96);
        road.setStroke(Color.BLACK);
        road.setStrokeWidth(0.4);
        addTileClickHandler(road, tileX, tileY);
        getChildren().add(road);
    }

    private void renderCityFootprints(RenderContext context) {
        if (gameMap.getCities() == null) {
            return;
        }

        for (City city : gameMap.getCities()) {
            for (int y = city.getStartY(); y < city.getStartY() + city.getHeight(); y++) {
                for (int x = city.getStartX(); x < city.getStartX() + city.getWidth(); x++) {
                    drawFootprintOverlayTile(
                            context,
                            x,
                            y,
                            Color.ORANGE,
                            Color.DARKORANGE,
                            city.getStartX(),
                            city.getStartY());
                }
            }
        }
    }

    private void renderFacilityFootprints(RenderContext context) {
        if (gameMap.getFacilities() == null) {
            return;
        }

        for (IndustrialFacility facility : gameMap.getFacilities()) {
            Color[] colors = getFacilityColors(facility.getName());
            Color fillColor = colors[0];
            Color strokeColor = colors[1];
            
            for (int y = facility.getStartY(); y < facility.getStartY() + facility.getHeight(); y++) {
                for (int x = facility.getStartX(); x < facility.getStartX() + facility.getWidth(); x++) {
                    drawFootprintOverlayTile(
                            context,
                            x,
                            y,
                            fillColor,
                            strokeColor,
                            facility.getStartX(),
                            facility.getStartY());
                }
            }
        }
    }

    /**
     * Returns the fill and stroke colors for a facility based on its type name.
     * Different facility types have distinct colors for better visual differentiation.
     * 
     * @param facilityName the name of the facility
     * @return an array with [fillColor, strokeColor]
     */
    private Color[] getFacilityColors(String facilityName) {
        if (facilityName.startsWith("Coal Mine")) {
            return new Color[]{Color.DARKGRAY, Color.BLACK};
        } else if (facilityName.startsWith("Food Farm")) {
            return new Color[]{Color.LIGHTGREEN, Color.DARKGREEN};
        } else if (facilityName.startsWith("Steel Mill")) {
            return new Color[]{Color.BROWN, Color.DARKRED};
        } else if (facilityName.startsWith("Food Market")) {
            return new Color[]{Color.KHAKI, Color.ORANGE};
        } else {
            // Default colors for unknown facility types
            return new Color[]{Color.MEDIUMPURPLE, Color.PURPLE};
        }
    }

    private void drawFootprintOverlayTile(
            RenderContext context,
            int tileX,
            int tileY,
            Color fill,
            Color stroke,
            int clickX,
            int clickY
    ) {
        IsometricProjection.ScreenPoint point =
                projection.tileToScreen(tileX, tileY, context.originX(), context.originY());
        Polygon footprint = new Polygon(projection.createInsetDiamond(point.x(), point.y() - (projection.getTileElevation() * 0.18), 0.16));
        footprint.setFill(fill.deriveColor(0.0, 1.0, 1.0, 0.55));
        footprint.setStroke(stroke);
        footprint.setStrokeWidth(0.9);
        addTileClickHandler(footprint, clickX, clickY);
        getChildren().add(footprint);
    }

    private void renderGarageMarkers(RenderContext context) {
        if (garages == null) {
            return;
        }

        for (Garage garage : garages) {
            int gx = garage.getX();
            int gy = garage.getY();
            IsometricProjection.ScreenPoint point = projection.tileToScreen(gx, gy, context.originX(), context.originY());

            Polygon marker = new Polygon(
                    projection.createInsetDiamond(point.x(), point.y() - (projection.getTileElevation() * 0.62), 0.50));
            marker.setFill(Color.DARKRED);
            marker.setStroke(Color.BLACK);
            marker.setStrokeWidth(1.0);
            marker.setOpacity(0.9);
            addTileClickHandler(marker, gx, gy);
            getChildren().add(marker);
        }
    }

    /**
     * Renders available stops that are not yet assigned to any route.
     * These are stops placed near cities and facilities waiting to be used.
     */
    private void renderAvailableStops(RenderContext context, Set<String> assignedStopKeys) {
        if (gameMap == null || gameMap.getStops() == null || gameMap.getStops().isEmpty()) {
            return;
        }

        for (Stop stop : gameMap.getStops()) {
            if (stop == null) {
                continue;
            }

            if (assignedStopKeys.contains(stopKey(stop))) {
                continue;
            }

            IsometricProjection.ScreenPoint point =
                    projection.tileToScreen(stop.getPositionX(), stop.getPositionY(), 
                                          context.originX(), context.originY());
            
            // Draw as a star/marker with slightly larger size
            Circle stopMarker = new Circle(
                    point.x(),
                    point.y() - (projection.getTileElevation() * 0.86),
                    projection.getHalfTileHeight() * 0.30);
            stopMarker.setFill(getStopColor(stop.getType()));
            stopMarker.setStroke(Color.WHITE);
            stopMarker.setStrokeWidth(1.5);
            int stopTileX = (int) Math.floor(stop.getPositionX());
            int stopTileY = (int) Math.floor(stop.getPositionY());
            addTileClickHandler(stopMarker, stopTileX, stopTileY);
            getChildren().add(stopMarker);
        }
    }

    private void renderRouteStopMarkers(RenderContext context) {
        if (gameMap.getRoutes() == null || gameMap.getRoutes().isEmpty()) {
            return;
        }

        Set<String> renderedStopKeys = new HashSet<>();
        for (Route route : gameMap.getRoutes()) {
            for (Stop stop : route.getStops()) {
                if (stop == null) {
                    continue;
                }

                String key = stopKey(stop);
                if (!renderedStopKeys.add(key)) {
                    continue;
                }

                IsometricProjection.ScreenPoint point =
                        projection.tileToScreen(stop.getPositionX(), stop.getPositionY(), context.originX(), context.originY());
                Circle stopMarker = new Circle(
                        point.x(),
                        point.y() - (projection.getTileElevation() * 0.86),
                        projection.getHalfTileHeight() * 0.25);
                stopMarker.setFill(getStopColor(stop.getType()));
                stopMarker.setStroke(Color.BLACK);
                stopMarker.setStrokeWidth(0.75);

                int stopTileX = (int) Math.floor(stop.getPositionX());
                int stopTileY = (int) Math.floor(stop.getPositionY());
                addTileClickHandler(stopMarker, stopTileX, stopTileY);
                getChildren().add(stopMarker);
            }
        }
    }

    private void renderVehicles(RenderContext context) {
        if (vehicles == null) {
            return;
        }

        for (Vehicle vehicle : vehicles) {
            IsometricProjection.ScreenPoint point =
                    projection.tileToScreen(vehicle.getPositionX(), vehicle.getPositionY(), context.originX(), context.originY());

            double centerY = point.y() - (projection.getTileElevation() * 0.78);
            double size = projection.getHalfTileHeight() * 0.95;
            Rectangle vehicleShape = new Rectangle(
                    point.x() - (size / 2.0),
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
            vehicleShape.setStrokeWidth(0.85);
            vehicleShape.setOpacity(0.95);

            Consumer<Vehicle> finalVehicleClickHandler = vehicleClickHandler;
            vehicleShape.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
                if (finalVehicleClickHandler != null) {
                    finalVehicleClickHandler.accept(vehicle);
                }
                e.consume();
            });

            getChildren().add(vehicleShape);
        }
    }

    private void renderSelection(RenderContext context) {
        if (!selectionActive || selectedTileX < 0 || selectedTileY < 0) {
            return;
        }

        IsometricProjection.ScreenPoint point =
                projection.tileToScreen(selectedTileX, selectedTileY, context.originX(), context.originY());
        Polygon outer = new Polygon(projection.createDiamond(point.x(), point.y()));
        outer.setFill(Color.TRANSPARENT);
        outer.setStroke(Color.YELLOW);
        outer.setStrokeWidth(2.5);
        outer.setOpacity(0.9);

        Polygon inner = new Polygon(projection.createInsetDiamond(point.x(), point.y(), 0.12));
        inner.setFill(Color.TRANSPARENT);
        inner.setStroke(Color.WHITE);
        inner.setStrokeWidth(1.1);
        inner.setOpacity(0.95);

        getChildren().add(outer);
        getChildren().add(inner);
    }

    private void addTileClickHandler(javafx.scene.Node node, int tileX, int tileY) {
        node.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
            if (tileClickHandler != null) {
                tileClickHandler.accept(tileX, tileY);
            }
        });
    }

    private Color getStopColor(StopType type) {
        if (type == null) {
            return Color.LIGHTGRAY;
        }
        return switch (type) {
            case SUPPLY -> Color.LIGHTGREEN;
            case DEMAND -> Color.SALMON;
            case NEUTRAL -> Color.KHAKI;
        };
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

    private record RenderContext(double originX, double originY, double width, double height) {
    }

    private record MapDimensions(double baseOriginX, double baseOriginY, double width, double height) {
    }

    /**
     * Logical tile viewport bounds used to sync minimap viewport indication.
     */
    public record ViewportTileBounds(int x, int y, int width, int height) {
    }

}
