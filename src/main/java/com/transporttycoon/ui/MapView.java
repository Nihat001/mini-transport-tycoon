package com.transporttycoon.ui;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.road.BridgeType;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.tile.BridgeTile;
import com.transporttycoon.model.tile.Tile;
import com.transporttycoon.model.tile.TileType;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleType;
import javafx.application.Platform;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.ImagePattern;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.geometry.Point2D;
import javafx.geometry.VPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
    private static final double DEFAULT_VIEWPORT_WIDTH = 960.0;
    private static final double DEFAULT_VIEWPORT_HEIGHT = 640.0;
    private static final double CAMERA_EPSILON = 0.01;
    private static final double SPRITE_OPACITY_THRESHOLD = 0.10;
    private static final String MAP_BACKGROUND_STYLE = "-fx-background-color: #26382f;";
        private static final String[] CITY_BUILDING_SPRITES = new String[] {
            "assets/buildings/buildingTiles_000.png",
            "assets/buildings/buildingTiles_001.png",
            "assets/buildings/buildingTiles_002.png",
            "assets/buildings/buildingTiles_003.png",
            "assets/buildings/buildingTiles_004.png",
            "assets/buildings/buildingTiles_007.png",
            "assets/buildings/buildingTiles_008.png",
            "assets/buildings/buildingTiles_009.png",
            "assets/buildings/buildingTiles_010.png",
            "assets/buildings/buildingTiles_011.png",
            "assets/buildings/buildingTiles_012.png",
            "assets/buildings/buildingTiles_014.png",
            "assets/buildings/buildingTiles_015.png",
            "assets/buildings/buildingTiles_016.png",
            "assets/buildings/buildingTiles_017.png",
            "assets/buildings/buildingTiles_018.png",
            "assets/buildings/buildingTiles_019.png",
            "assets/buildings/buildingTiles_020.png",
            "assets/buildings/buildingTiles_021.png",
            "assets/buildings/buildingTiles_022.png",
            "assets/buildings/buildingTiles_023.png",
            "assets/buildings/buildingTiles_024.png",
            "assets/buildings/buildingTiles_025.png",
            "assets/buildings/buildingTiles_026.png",
            "assets/buildings/buildingTiles_027.png",
            "assets/buildings/buildingTiles_028.png",
            "assets/buildings/buildingTiles_029.png",
            "assets/buildings/buildingTiles_030.png",
            "assets/buildings/buildingTiles_033.png",
            "assets/buildings/buildingTiles_034.png",
            "assets/buildings/buildingTiles_035.png",
            "assets/buildings/buildingTiles_036.png",
            "assets/buildings/buildingTiles_037.png",
            "assets/buildings/buildingTiles_038.png",
            "assets/buildings/buildingTiles_039.png",
            "assets/buildings/buildingTiles_040.png",
            "assets/buildings/buildingTiles_041.png",
            "assets/buildings/buildingTiles_042.png",
            "assets/buildings/buildingTiles_043.png",
            "assets/buildings/buildingTiles_044.png",
            "assets/buildings/buildingTiles_045.png",
            "assets/buildings/buildingTiles_046.png",
            "assets/buildings/buildingTiles_047.png",
            "assets/buildings/buildingTiles_048.png",
            "assets/buildings/buildingTiles_049.png",
            "assets/buildings/buildingTiles_050.png",
            "assets/buildings/buildingTiles_051.png",
            "assets/buildings/buildingTiles_052.png",
            "assets/buildings/buildingTiles_053.png",
            "assets/buildings/buildingTiles_054.png",
            "assets/buildings/buildingTiles_085.png",
            "assets/buildings/buildingTiles_092.png",
            "assets/buildings/buildingTiles_093.png",
            "assets/buildings/buildingTiles_099.png",
            "assets/buildings/buildingTiles_100.png",
            "assets/buildings/buildingTiles_101.png",
            "assets/buildings/buildingTiles_106.png",
            "assets/buildings/buildingTiles_107.png",
            "assets/buildings/buildingTiles_108.png",
            "assets/buildings/buildingTiles_109.png",
            "assets/buildings/buildingTiles_113.png",
            "assets/buildings/buildingTiles_114.png",
            "assets/buildings/buildingTiles_115.png",
            "assets/buildings/buildingTiles_116.png",
            "assets/buildings/buildingTiles_117.png",
            "assets/buildings/buildingTiles_122.png",
            "assets/buildings/buildingTiles_123.png",
            "assets/buildings/buildingTiles_124.png",
            "assets/buildings/buildingTiles_125.png"
        };

    private final IsometricProjection projection =
            new IsometricProjection(TILE_WIDTH, TILE_HEIGHT, TILE_ELEVATION);
    private final SpriteRepository sprites = SpriteRepository.getInstance();

    private GameMap gameMap;
    private List<Garage> garages = new ArrayList<>();
    private List<Vehicle> vehicles = new ArrayList<>();
    private final Pane vehicleLayer = new Pane();
    private final Map<String, Double> vehicleHeadingById = new HashMap<>();
    private BiConsumer<Integer, Integer> tileClickHandler;
    private TileDragHandler tileDragStartHandler;
    private TileDragHandler tileDragHandler;
    private Runnable tileDragEndHandler;
    private Consumer<Vehicle> vehicleClickHandler;
    private boolean primaryDragActive = false;
    private boolean suppressNextTileClick = false;
    private TileCoordinate lastDragTile;

    // Selection highlighting
    private int selectedTileX = -1;
    private int selectedTileY = -1;
    private boolean selectionActive = false;

    // Camera offset in screen-space pixels.
    private double cameraOffsetX = 0.0;
    private double cameraOffsetY = 0.0;
    private boolean renderQueued = false;

    /**
     * Creates a new map view with no map loaded.
     */
    public MapView() {
        this.gameMap = null;
        setStyle(MAP_BACKGROUND_STYLE);

        // Keep map drawings within the center region so side panels stay visible.
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);
        setMinSize(0.0, 0.0);
        setPrefSize(DEFAULT_VIEWPORT_WIDTH, DEFAULT_VIEWPORT_HEIGHT);
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        vehicleLayer.setPickOnBounds(false);
        addEventFilter(MouseEvent.MOUSE_PRESSED, this::handleMapMousePressed);
        addEventFilter(MouseEvent.MOUSE_DRAGGED, this::handleMapMouseDragged);
        addEventFilter(MouseEvent.MOUSE_RELEASED, this::handleMapMouseReleased);
        addEventHandler(MouseEvent.MOUSE_CLICKED, this::handleUnconsumedMapClick);

        widthProperty().addListener((obs, oldWidth, newWidth) -> requestRender());
        heightProperty().addListener((obs, oldHeight, newHeight) -> requestRender());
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
     * Sets the handler called when a primary-button tile drag starts.
     *
     * @param handler handler returning true when the drag was handled
     */
    public void setOnTileDragStart(TileDragHandler handler) {
        this.tileDragStartHandler = handler;
    }

    /**
     * Sets the handler called when a primary-button drag enters a new tile.
     *
     * @param handler handler returning true when the drag was handled
     */
    public void setOnTileDrag(TileDragHandler handler) {
        this.tileDragHandler = handler;
    }

    /**
     * Sets the handler called after a primary-button tile drag ends.
     *
     * @param handler drag end callback
     */
    public void setOnTileDragEnd(Runnable handler) {
        this.tileDragEndHandler = handler;
    }

    /**
     * Sets the handler that is called when a vehicle is clicked.
     *
     * @param handler the handler with the clicked vehicle
     */
    public void setOnVehicleClick(Consumer<Vehicle> handler) {
        this.vehicleClickHandler = handler;
    }

    private void handleMapMousePressed(MouseEvent event) {
        if (!event.isPrimaryButtonDown()) {
            return;
        }

        suppressNextTileClick = false;
        primaryDragActive = true;
        lastDragTile = findTileAtMouseEvent(event).orElse(null);
        if (lastDragTile != null && tileDragStartHandler != null
                && tileDragStartHandler.handle(lastDragTile.x(), lastDragTile.y())) {
            suppressNextTileClick = true;
        }
    }

    private void handleMapMouseDragged(MouseEvent event) {
        if (!primaryDragActive || !event.isPrimaryButtonDown()) {
            return;
        }

        Optional<TileCoordinate> tile = findTileAtMouseEvent(event);
        if (tile.isEmpty()) {
            lastDragTile = null;
            return;
        }

        TileCoordinate currentTile = tile.get();
        if (currentTile.equals(lastDragTile)) {
            return;
        }

        lastDragTile = currentTile;
        if (tileDragHandler != null && tileDragHandler.handle(currentTile.x(), currentTile.y())) {
            suppressNextTileClick = true;
        }
    }

    private void handleMapMouseReleased(MouseEvent event) {
        if (!primaryDragActive) {
            return;
        }

        primaryDragActive = false;
        lastDragTile = null;
        if (tileDragEndHandler != null) {
            tileDragEndHandler.run();
        }
    }

    private void handleUnconsumedMapClick(MouseEvent event) {
        if (event.isConsumed() || event.getButton() != MouseButton.PRIMARY) {
            return;
        }

        Point2D panePoint = sceneToLocal(event.getSceneX(), event.getSceneY());
        dispatchTileClickAt(panePoint);
        event.consume();
    }

    private Optional<TileCoordinate> findTileAtMouseEvent(MouseEvent event) {
        if (gameMap == null || event == null) {
            return Optional.empty();
        }

        Point2D panePoint = sceneToLocal(event.getSceneX(), event.getSceneY());
        RenderContext context = createRenderContext();
        return findTileAtScreenPoint(
                panePoint.getX(),
                panePoint.getY(),
                context.originX(),
                context.originY());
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
     * Refreshes only the vehicle overlay from garage vehicle state.
     *
     * <p>Simulation ticks move vehicles frequently, but terrain, roads, stops,
     * and buildings usually stay unchanged. Updating only this layer keeps the
     * UI responsive while the simulation is running.</p>
     */
    public void syncVehicleOverlaysFromGarages() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::syncVehicleOverlaysFromGarages);
            return;
        }

        if (gameMap == null) {
            this.vehicles = new ArrayList<>();
            vehicleLayer.getChildren().clear();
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
        RenderContext context = createRenderContext();
        renderVehicles(context);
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
     * @return true when the camera moved and a render was requested
     */
    public boolean panBy(double deltaX, double deltaY) {
        if (gameMap == null) {
            return false;
        }

        double previousOffsetX = cameraOffsetX;
        double previousOffsetY = cameraOffsetY;
        cameraOffsetX += deltaX;
        cameraOffsetY += deltaY;
        clampCameraOffsets(computeMapDimensions());

        if (isSameCameraPosition(previousOffsetX, previousOffsetY)) {
            return false;
        }

        requestRender();
        return true;
    }

    /**
     * Centers the viewport on the middle of the active map.
     */
    public void centerOnMap() {
        if (gameMap == null) {
            return;
        }

        centerOnTile(gameMap.getWidth() / 2.0, gameMap.getHeight() / 2.0);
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
        double viewportWidth = getViewportWidth();
        double viewportHeight = getViewportHeight();
        double previousOffsetX = cameraOffsetX;
        double previousOffsetY = cameraOffsetY;

        IsometricProjection.ScreenPoint basePoint =
                projection.tileToScreen(tileX, tileY, mapDimensions.baseOriginX(), mapDimensions.baseOriginY());

        cameraOffsetX = (viewportWidth / 2.0) - basePoint.x();
        cameraOffsetY = (viewportHeight / 2.0) - basePoint.y();
        clampCameraOffsets(mapDimensions);
        if (!isSameCameraPosition(previousOffsetX, previousOffsetY)) {
            requestRender();
        }
    }

    /**
     * Returns the currently visible viewport bounds in logical tile units.
     */
    public ViewportTileBounds getViewportTileBounds() {
        if (gameMap == null) {
            return new ViewportTileBounds(0, 0, 1, 1);
        }

        RenderContext context = createRenderContext();
        double viewportWidth = getViewportWidth();
        double viewportHeight = getViewportHeight();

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
        if (renderQueued) {
            return;
        }

        renderQueued = true;
        Platform.runLater(() -> {
            renderQueued = false;
            renderMap();
        });
    }

    private boolean isSameCameraPosition(double previousOffsetX, double previousOffsetY) {
        return Math.abs(cameraOffsetX - previousOffsetX) < CAMERA_EPSILON
                && Math.abs(cameraOffsetY - previousOffsetY) < CAMERA_EPSILON;
    }

    /**
     * Renders the current game map using an isometric-style projection.
     */
    private void renderMap() {
        getChildren().clear();
        vehicleLayer.getChildren().clear();
        if (gameMap == null) {
            return;
        }

        RenderContext context = createRenderContext();
        setMinSize(0.0, 0.0);
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        ViewportTileBounds visibleBounds = calculateViewportTileBounds(context, 4);

        renderTerrainAndRoadsCanvas(context, visibleBounds);
        renderCityFootprints(context, visibleBounds);
        renderFacilityFootprints(context, visibleBounds);
        renderGarageMarkers(context);
        renderAvailableStops(context, collectAssignedStopKeys());
        renderRouteStopMarkers(context);
        renderLocationLabels(context, visibleBounds);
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
        double viewportWidth = getViewportWidth();
        double viewportHeight = getViewportHeight();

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
        return projection.screenToTile(screenX, screenY, originX, originY);
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private void renderTerrainAndRoads(RenderContext context, ViewportTileBounds visibleBounds) {
        int endY = Math.min(gameMap.getHeight(), visibleBounds.y() + visibleBounds.height());
        int endX = Math.min(gameMap.getWidth(), visibleBounds.x() + visibleBounds.width());

        for (int y = visibleBounds.y(); y < endY; y++) {
            for (int x = visibleBounds.x(); x < endX; x++) {
                Tile tile = gameMap.getTile(x, y);
                if (tile == null) {
                    continue;
                }

                IsometricProjection.ScreenPoint point =
                        projection.tileToScreen(x, y, context.originX(), context.originY());
                drawTileBlock(x, y, point, tile);

                if (gameMap.hasRoad(x, y)) {
                    drawRoadOverlay(x, y, point, tile);
                } else if (tile.getTileType() == TileType.FOREST) {
                    drawForestOverlay(point);
                }
            }
        }
    }

    private void renderTerrainAndRoadsCanvas(RenderContext context, ViewportTileBounds visibleBounds) {
        double viewportWidth = getViewportWidth();
        double viewportHeight = getViewportHeight();
        Canvas terrainCanvas = new Canvas(viewportWidth, viewportHeight);
        terrainCanvas.setMouseTransparent(false);
        terrainCanvas.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            dispatchTileClickAt(new Point2D(event.getX(), event.getY()));
            event.consume();
        });

        GraphicsContext graphics = terrainCanvas.getGraphicsContext2D();
        graphics.clearRect(0.0, 0.0, viewportWidth, viewportHeight);

        int endY = Math.min(gameMap.getHeight(), visibleBounds.y() + visibleBounds.height());
        int endX = Math.min(gameMap.getWidth(), visibleBounds.x() + visibleBounds.width());

        for (int y = visibleBounds.y(); y < endY; y++) {
            for (int x = visibleBounds.x(); x < endX; x++) {
                Tile tile = gameMap.getTile(x, y);
                if (tile == null) {
                    continue;
                }

                IsometricProjection.ScreenPoint point =
                        projection.tileToScreen(x, y, context.originX(), context.originY());
                drawTileBlock(graphics, point, tile);

                if (gameMap.hasRoad(x, y)) {
                    drawRoadOverlay(graphics, x, y, point, tile);
                } else if (tile.getTileType() == TileType.FOREST) {
                    drawForestOverlay(graphics, point);
                }
            }
        }

        getChildren().add(terrainCanvas);
    }

    private void drawTileBlock(GraphicsContext graphics, IsometricProjection.ScreenPoint point, Tile tile) {
        Color baseColor = getTileColor(tile);
        fillPolygon(graphics, projection.createWestFace(point.x(), point.y()),
                baseColor.deriveColor(0.0, 1.0, 0.65, 1.0));
        strokePolygon(graphics, projection.createWestFace(point.x(), point.y()), Color.color(0, 0, 0, 0.15), 0.5);

        fillPolygon(graphics, projection.createEastFace(point.x(), point.y()),
                baseColor.deriveColor(0.0, 1.0, 0.8, 1.0));
        strokePolygon(graphics, projection.createEastFace(point.x(), point.y()), Color.color(0, 0, 0, 0.15), 0.5);

        double[] topFace = projection.createDiamond(point.x(), point.y());
        fillPolygon(graphics, topFace, baseColor);
        strokePolygon(graphics, topFace, Color.color(0, 0, 0, 0.45), 0.75);
    }

    private void drawRoadOverlay(GraphicsContext graphics, int tileX, int tileY, IsometricProjection.ScreenPoint point, Tile tile) {
        double[] road = projection.createDiamond(point.x(), point.y());
        Paint roadFill = resolveRoadPaint(tileX, tileY, point, tile);
        if (roadFill == null) {
            roadFill = tile != null && tile.getTileType() == TileType.BRIDGE
                    ? Color.rgb(142, 96, 58)
                    : Color.SADDLEBROWN;
        }
        graphics.setGlobalAlpha(0.96);
        fillPolygon(graphics, road, roadFill);
        graphics.setGlobalAlpha(1.0);
        strokePolygon(graphics, road, Color.BLACK, 0.4);
    }

    private void drawForestOverlay(GraphicsContext graphics, IsometricProjection.ScreenPoint point) {
        sprites.firstAvailable(
            "assets/roads/coniferShort.png",
            "assets/roads/coniferAltShort.png",
            "assets/roads/treeShort.png",
            "assets/roads/treeAltShort.png"
        ).ifPresent(treeImage -> {
            double spriteWidth = projection.getHalfTileWidth() * 0.9;
            double spriteHeight = projection.getTileHeight() * 0.9;
            graphics.drawImage(
                    treeImage,
                    point.x() - (spriteWidth / 2.0),
                    point.y() - spriteHeight,
                    spriteWidth,
                    spriteHeight);
        });
    }

    private void fillPolygon(GraphicsContext graphics, double[] points, Paint fill) {
        double[] xPoints = polygonXPoints(points);
        double[] yPoints = polygonYPoints(points);
        graphics.setFill(fill);
        graphics.fillPolygon(xPoints, yPoints, xPoints.length);
    }

    private void strokePolygon(GraphicsContext graphics, double[] points, Paint stroke, double width) {
        double[] xPoints = polygonXPoints(points);
        double[] yPoints = polygonYPoints(points);
        graphics.setStroke(stroke);
        graphics.setLineWidth(width);
        graphics.strokePolygon(xPoints, yPoints, xPoints.length);
    }

    private double[] polygonXPoints(double[] points) {
        double[] xPoints = new double[points.length / 2];
        for (int i = 0; i < xPoints.length; i++) {
            xPoints[i] = points[i * 2];
        }
        return xPoints;
    }

    private double[] polygonYPoints(double[] points) {
        double[] yPoints = new double[points.length / 2];
        for (int i = 0; i < yPoints.length; i++) {
            yPoints[i] = points[(i * 2) + 1];
        }
        return yPoints;
    }

    private void drawTileBlock(int tileX, int tileY, IsometricProjection.ScreenPoint point, Tile tile) {
        Color baseColor = getTileColor(tile);
        Polygon westFace = new Polygon(projection.createWestFace(point.x(), point.y()));
        westFace.setFill(baseColor.deriveColor(0.0, 1.0, 0.65, 1.0));
        westFace.setStroke(Color.color(0, 0, 0, 0.15));
        westFace.setStrokeWidth(0.5);

        Polygon eastFace = new Polygon(projection.createEastFace(point.x(), point.y()));
        eastFace.setFill(baseColor.deriveColor(0.0, 1.0, 0.8, 1.0));
        eastFace.setStroke(Color.color(0, 0, 0, 0.15));
        eastFace.setStrokeWidth(0.5);

        Polygon topFace = new Polygon(projection.createDiamond(point.x(), point.y()));
        Paint topFill = resolveTerrainPaint(tile, point);
        topFace.setFill(topFill != null ? topFill : baseColor);
        topFace.setStroke(Color.color(0, 0, 0, 0.45));
        topFace.setStrokeWidth(0.75);

        addTileClickHandler(westFace, tileX, tileY);
        addTileClickHandler(eastFace, tileX, tileY);
        addTileClickHandler(topFace, tileX, tileY);

        getChildren().add(westFace);
        getChildren().add(eastFace);
        getChildren().add(topFace);
    }

    private void drawRoadOverlay(int tileX, int tileY, IsometricProjection.ScreenPoint point, Tile tile) {
        Polygon road = new Polygon(projection.createDiamond(point.x(), point.y()));
        Paint roadFill = resolveRoadPaint(tileX, tileY, point, tile);
        road.setFill(roadFill != null ? roadFill : Color.SADDLEBROWN);
        road.setOpacity(0.96);
        road.setStroke(Color.BLACK);
        road.setStrokeWidth(0.4);
        addTileClickHandler(road, tileX, tileY);
        getChildren().add(road);
    }

    private void drawForestOverlay(IsometricProjection.ScreenPoint point) {
        sprites.firstAvailable(
            "assets/roads/coniferShort.png",
            "assets/roads/coniferAltShort.png",
            "assets/roads/treeShort.png",
            "assets/roads/treeAltShort.png"
        ).ifPresent(treeImage -> {
            double spriteWidth = projection.getHalfTileWidth() * 0.9;
            double spriteHeight = projection.getTileHeight() * 0.9;

            ImageView treeView = new ImageView(treeImage);
            treeView.setFitWidth(spriteWidth);
            treeView.setFitHeight(spriteHeight);
            treeView.setPreserveRatio(true);
            treeView.setMouseTransparent(true);
            treeView.setX(point.x() - (spriteWidth / 2.0));
            treeView.setY(point.y() - spriteHeight);
            getChildren().add(treeView);
        });
    }

    private Paint resolveTerrainPaint(Tile tile, IsometricProjection.ScreenPoint point) {
        if (tile == null) {
            return null;
        }

        return switch (tile.getTileType()) {
            case PLAIN, FOREST -> createPattern(point.x(), point.y(), 1.0,
                    "assets/tiles/grass.png",
                    "assets/roads/grass.png",
                    "assets/roads/grassWhole.png"
            );
            case WATER, BRIDGE -> createPattern(point.x(), point.y(), 1.0,
                    "assets/tiles/water.png",
                    "assets/roads/water.png"
            );
        };
    }

    private Paint resolveRoadPaint(int tileX, int tileY, IsometricProjection.ScreenPoint point, Tile tile) {
        String roadSprite = chooseRoadSprite(tileX, tileY, tile);
        return createPattern(point.x(), point.y(), 1.0,
                "assets/roads/" + roadSprite,
                "assets/roads/road.png"
        );
    }

    private String chooseRoadSprite(int tileX, int tileY, Tile tile) {
        boolean north = hasRoadTile(tileX, tileY - 1);
        boolean east = hasRoadTile(tileX + 1, tileY);
        boolean south = hasRoadTile(tileX, tileY + 1);
        boolean west = hasRoadTile(tileX - 1, tileY);

        int count = (north ? 1 : 0) + (east ? 1 : 0) + (south ? 1 : 0) + (west ? 1 : 0);

        if (tile != null && tile.getTileType() == TileType.BRIDGE) {
            BridgeType bridgeType = tile instanceof BridgeTile bridgeTile
                    ? bridgeTile.getBridgeType()
                    : BridgeType.STONE;
            return chooseBridgeSprite(bridgeType, north || south);
        }

        if (count >= 3) {
            return "crossroad.png";
        }

        if (count == 2) {
            if (north && south) {
                return "roadEW.png";
            }
            if (east && west) {
                return "roadNS.png";
            }
            if (north && east) {
                return "roadES.png";
            }
            if (north && west) {
                return "roadNE.png";
            }
            if (south && east) {
                return "roadSW.png";
            }
            if (south && west) {
                return "roadNW.png";
            }
        }

        if (count == 1) {
            if (north) {
                return "endE.png";
            }
            if (east) {
                return "endS.png";
            }
            if (south) {
                return "endW.png";
            }
            return "endN.png";
        }

        return "road.png";
    }

    private String chooseBridgeSprite(BridgeType bridgeType, boolean northSouthConnection) {
        // Atlas orientation uses swapped NS/EW naming versus logical map directions.
        String orientation = northSouthConnection ? "EW" : "NS";
        return "bridge" + getBridgeSpriteTier(bridgeType) + orientation + ".png";
    }

    private String getBridgeSpriteTier(BridgeType bridgeType) {
        if (bridgeType == null) {
            return "Stone";
        }

        return switch (bridgeType) {
            case WOOD -> "Wood";
            case STONE -> "Stone";
            case STEEL -> "Steel";
        };
    }

    private boolean hasRoadTile(int x, int y) {
        return gameMap != null && gameMap.isInsideBounds(x, y) && gameMap.hasRoad(x, y);
    }

    private Paint createPattern(double centerX, double centerY, double ratio, String... textureCandidates) {
        if (textureCandidates == null || textureCandidates.length == 0) {
            return null;
        }

        return sprites.firstAvailable(textureCandidates)
                .map(image -> toImagePattern(image, centerX, centerY, ratio))
                .orElse(null);
    }

    private ImagePattern toImagePattern(Image image, double centerX, double centerY, double ratio) {
        double halfWidth = projection.getHalfTileWidth() * ratio;
        double halfHeight = projection.getHalfTileHeight() * ratio;
        return new ImagePattern(
                image,
                centerX - halfWidth,
                centerY - halfHeight,
                halfWidth * 2.0,
                halfHeight * 2.0,
                false
        );
    }

    private void renderCityFootprints(RenderContext context, ViewportTileBounds visibleBounds) {
        if (gameMap.getCities() == null) {
            return;
        }

        for (City city : gameMap.getCities()) {
            if (!overlapsVisibleBounds(
                    city.getStartX(), city.getStartY(), city.getWidth(), city.getHeight(), visibleBounds)) {
                continue;
            }
            for (int y = city.getStartY(); y < city.getStartY() + city.getHeight(); y++) {
                for (int x = city.getStartX(); x < city.getStartX() + city.getWidth(); x++) {
                    String[] spriteCandidates = getCitySpriteCandidates(x, y);
                    drawFootprintOverlayTile(
                            context,
                            x,
                            y,
                            Color.ORANGE,
                            Color.DARKORANGE,
                            x,
                            y,
                            spriteCandidates);
                }
            }
        }
    }

    private String[] getCitySpriteCandidates(int tileX, int tileY) {
        if (CITY_BUILDING_SPRITES.length == 0) {
            return new String[0];
        }

        int offset = Math.floorMod((tileX * 37) + (tileY * 17), CITY_BUILDING_SPRITES.length);
        String[] ordered = new String[CITY_BUILDING_SPRITES.length];
        for (int i = 0; i < CITY_BUILDING_SPRITES.length; i++) {
            ordered[i] = CITY_BUILDING_SPRITES[(offset + i) % CITY_BUILDING_SPRITES.length];
        }
        return ordered;
    }

    private void renderFacilityFootprints(RenderContext context, ViewportTileBounds visibleBounds) {
        if (gameMap.getFacilities() == null) {
            return;
        }

        for (IndustrialFacility facility : gameMap.getFacilities()) {
            if (!overlapsVisibleBounds(
                    facility.getStartX(), facility.getStartY(), facility.getWidth(), facility.getHeight(), visibleBounds)) {
                continue;
            }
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
                            x,
                            y);
                }
            }
            drawFacilitySprite(context, facility);
        }
    }

    private boolean drawFacilitySprite(RenderContext context, IndustrialFacility facility) {
        Optional<Image> facilitySprite = sprites.firstAvailable(getFacilitySpriteCandidates(facility.getName()));
        if (facilitySprite.isEmpty()) {
            return false;
        }

        double centerTileX = facility.getStartX() + ((facility.getWidth() - 1) / 2.0);
        double centerTileY = facility.getStartY() + ((facility.getHeight() - 1) / 2.0);
        IsometricProjection.ScreenPoint point =
                projection.tileToScreen(centerTileX, centerTileY, context.originX(), context.originY());

        double footprintWidth = (facility.getWidth() + facility.getHeight()) * projection.getHalfTileWidth();
        double footprintHeight = (facility.getWidth() + facility.getHeight()) * projection.getHalfTileHeight();
        double spriteWidth = Math.max(projection.getTileWidth() * 1.25, footprintWidth * 1.12);
        double spriteHeight = Math.max(projection.getTileHeight() * 2.0, footprintHeight * 1.55);
        double footprintBottomY = point.y() + (footprintHeight / 2.0);

        ImageView spriteView = new ImageView(facilitySprite.get());
        spriteView.setFitWidth(spriteWidth);
        spriteView.setFitHeight(spriteHeight);
        spriteView.setPreserveRatio(true);
        placeSpriteByOpaqueFooting(spriteView, facilitySprite.get(), point.x(), footprintBottomY);
        addOpaqueSpriteClickHandler(spriteView, facilitySprite.get(), facility.getStartX(), facility.getStartY());
        getChildren().add(spriteView);
        return true;
    }

    private String[] getFacilitySpriteCandidates(String facilityName) {
        if (isFacilityKind(facilityName, "Mine")) {
            return new String[] {"assets/buildings/mine.png"};
        }
        if (isFacilityKind(facilityName, "Farm")) {
            return new String[] {"assets/buildings/farm.png"};
        }
        if (isFacilityKind(facilityName, "Steel Mill")) {
            return new String[] {"assets/buildings/steel_mill.png"};
        }
        if (isFacilityKind(facilityName, "Factory")) {
            return new String[] {
                    "assets/buildings/buildingTiles_085.png",
                    "assets/buildings/garage.png"
            };
        }
        return new String[0];
    }

    private boolean isFacilityKind(String facilityName, String kind) {
        return facilityName != null
                && (facilityName.equals(kind) || facilityName.contains(" " + kind));
    }

    private void renderLocationLabels(RenderContext context, ViewportTileBounds visibleBounds) {
        if (gameMap.getCities() != null) {
            for (City city : gameMap.getCities()) {
                if (!overlapsVisibleBounds(
                        city.getStartX(), city.getStartY(), city.getWidth(), city.getHeight(), visibleBounds)) {
                    continue;
                }
                drawMapLabel(
                        city.getName(),
                        city.getStartX(),
                        city.getStartY(),
                        city.getWidth(),
                        city.getHeight(),
                        context,
                        Color.WHITE);
            }
        }

        if (gameMap.getFacilities() != null) {
            for (IndustrialFacility facility : gameMap.getFacilities()) {
                if (!overlapsVisibleBounds(
                        facility.getStartX(), facility.getStartY(),
                        facility.getWidth(), facility.getHeight(), visibleBounds)) {
                    continue;
                }
                drawMapLabel(
                        facility.getName(),
                        facility.getStartX(),
                        facility.getStartY(),
                        facility.getWidth(),
                        facility.getHeight(),
                        context,
                        Color.WHITE);
            }
        }
    }

    private void drawMapLabel(
            String text,
            int startX,
            int startY,
            int width,
            int height,
            RenderContext context,
            Color fill
    ) {
        if (text == null || text.isBlank()) {
            return;
        }

        double centerTileX = startX + ((width - 1) / 2.0);
        double centerTileY = startY + ((height - 1) / 2.0);
        IsometricProjection.ScreenPoint point =
                projection.tileToScreen(centerTileX, centerTileY, context.originX(), context.originY());

        double labelY = point.y() - projection.getTileElevation() - 4.0;

        Font labelFont = Font.font("System", FontWeight.BOLD, 11.0);

        Text outline = new Text(text);
        outline.setFont(labelFont);
        outline.setFill(Color.color(0.02, 0.025, 0.02, 0.82));
        outline.setStroke(Color.color(0.02, 0.025, 0.02, 0.88));
        outline.setStrokeWidth(3.0);
        outline.setTextOrigin(VPos.CENTER);
        outline.setMouseTransparent(true);

        Text label = new Text(text);
        label.setFont(labelFont);
        label.setFill(fill);
        label.setStroke(Color.TRANSPARENT);
        label.setStrokeWidth(0.0);
        label.setTextOrigin(VPos.CENTER);
        label.setMouseTransparent(true);

        double labelX = point.x() - (label.getLayoutBounds().getWidth() / 2.0);
        outline.setX(labelX);
        outline.setY(labelY);
        label.setX(labelX);
        label.setY(labelY);

        getChildren().add(outline);
        getChildren().add(label);
    }

    /**
     * Returns the fill and stroke colors for a facility based on its type name.
     * Different facility types have distinct colors for better visual differentiation.
     * 
     * @param facilityName the name of the facility
     * @return an array with [fillColor, strokeColor]
     */
    private Color[] getFacilityColors(String facilityName) {
        if (isFacilityKind(facilityName, "Mine")) {
            return new Color[]{Color.DARKGRAY, Color.BLACK};
        } else if (isFacilityKind(facilityName, "Farm")) {
            return new Color[]{Color.LIGHTGREEN, Color.DARKGREEN};
        } else if (isFacilityKind(facilityName, "Factory")) {
            return new Color[]{Color.BROWN, Color.DARKRED};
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
            int clickY,
            String... spriteCandidates
    ) {
        IsometricProjection.ScreenPoint point =
                projection.tileToScreen(tileX, tileY, context.originX(), context.originY());

        Polygon footprint = new Polygon(projection.createInsetDiamond(point.x(), point.y() - (projection.getTileElevation() * 0.18), 0.16));
        footprint.setFill(fill.deriveColor(0.0, 1.0, 1.0, 0.55));
        footprint.setStroke(stroke);
        footprint.setStrokeWidth(0.9);
        addTileClickHandler(footprint, clickX, clickY);
        getChildren().add(footprint);

        if (spriteCandidates != null && spriteCandidates.length > 0) {
            Optional<Image> footprintSprite = sprites.firstAvailable(spriteCandidates);
            if (footprintSprite.isPresent()) {
                double spriteWidth = projection.getHalfTileWidth() * 1.45;
                double spriteHeight = projection.getTileHeight() * 1.9;

                ImageView spriteView = new ImageView(footprintSprite.get());
                spriteView.setFitWidth(spriteWidth);
                spriteView.setFitHeight(spriteHeight);
                spriteView.setPreserveRatio(true);
                placeSpriteByOpaqueFooting(spriteView, footprintSprite.get(), point.x(), point.y() + projection.getHalfTileHeight());
                addOpaqueSpriteClickHandler(spriteView, footprintSprite.get(), clickX, clickY);
                getChildren().add(spriteView);
                return;
            }
        }
    }

    private void renderGarageMarkers(RenderContext context) {
        if (garages == null) {
            return;
        }

        for (Garage garage : garages) {
            int gx = garage.getX();
            int gy = garage.getY();
            IsometricProjection.ScreenPoint point = projection.tileToScreen(gx, gy, context.originX(), context.originY());

            Optional<Image> garageSprite = sprites.firstAvailable("assets/buildings/garage.png");
            if (garageSprite.isPresent()) {
                double spriteWidth = projection.getTileWidth() * 0.95;
                double spriteHeight = projection.getTileHeight() * 1.75;
                ImageView spriteView = new ImageView(garageSprite.get());
                spriteView.setFitWidth(spriteWidth);
                spriteView.setFitHeight(spriteHeight);
                spriteView.setPreserveRatio(true);
                placeSpriteByOpaqueFooting(spriteView, garageSprite.get(), point.x(), point.y() + projection.getHalfTileHeight());
                addOpaqueSpriteClickHandler(spriteView, garageSprite.get(), gx, gy);
                getChildren().add(spriteView);
                continue;
            }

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

            int stopTileX = (int) Math.floor(stop.getPositionX());
            int stopTileY = (int) Math.floor(stop.getPositionY());
            ImageView stopSprite = createStopSpriteView(stop, point.x(), point.y(), 1.0);
            if (stopSprite != null) {
                addOpaqueSpriteClickHandler(stopSprite, stopSprite.getImage(), stopTileX, stopTileY);
                getChildren().add(stopSprite);
                continue;
            }

            Circle stopMarker = new Circle(
                    point.x(),
                    point.y() - (projection.getTileElevation() * 0.86),
                    projection.getHalfTileHeight() * 0.30);
            stopMarker.setFill(getStopColor(stop.getType()));
            stopMarker.setStroke(Color.WHITE);
            stopMarker.setStrokeWidth(1.5);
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
                int stopTileX = (int) Math.floor(stop.getPositionX());
                int stopTileY = (int) Math.floor(stop.getPositionY());
                ImageView stopSprite = createStopSpriteView(stop, point.x(), point.y(), 0.88);
                if (stopSprite != null) {
                    addOpaqueSpriteClickHandler(stopSprite, stopSprite.getImage(), stopTileX, stopTileY);
                    getChildren().add(stopSprite);
                    continue;
                }

                Circle stopMarker = new Circle(
                        point.x(),
                        point.y() - (projection.getTileElevation() * 0.86),
                        projection.getHalfTileHeight() * 0.25);
                stopMarker.setFill(getStopColor(stop.getType()));
                stopMarker.setStroke(Color.BLACK);
                stopMarker.setStrokeWidth(0.75);

                addTileClickHandler(stopMarker, stopTileX, stopTileY);
                getChildren().add(stopMarker);
            }
        }
    }

    private void renderVehicles(RenderContext context) {
        vehicleLayer.getChildren().clear();
        if (vehicles == null) {
            return;
        }
        ensureVehicleLayerAttached();

        Set<String> activeVehicleIds = new HashSet<>();

        for (Vehicle vehicle : vehicles) {
            activeVehicleIds.add(vehicle.getId());
            IsometricProjection.ScreenPoint point =
                    vehicleToScreen(vehicle, context);

            double centerY = point.y() - (projection.getTileElevation() * 0.78);
            double size = projection.getHalfTileHeight() * 0.95;
            double headingDegrees = resolveVehicleHeadingDegrees(vehicle);

            ImageView spriteView = createVehicleSpriteView(vehicle, point.x(), centerY, size, headingDegrees);
            if (spriteView != null) {
                addVehicleSpriteClickHandler(spriteView, vehicle);
                vehicleLayer.getChildren().add(spriteView);
                continue;
            }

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
                if (consumeSuppressedTileClick()) {
                    e.consume();
                    return;
                }

                if (finalVehicleClickHandler != null) {
                    finalVehicleClickHandler.accept(vehicle);
                }
                e.consume();
            });

            vehicleLayer.getChildren().add(vehicleShape);
        }

        vehicleHeadingById.keySet().retainAll(activeVehicleIds);
    }

    private void ensureVehicleLayerAttached() {
        if (!getChildren().contains(vehicleLayer)) {
            getChildren().add(vehicleLayer);
        }
    }

    private IsometricProjection.ScreenPoint vehicleToScreen(Vehicle vehicle, RenderContext context) {
        return projection.tileToScreen(
                vehicle.getPositionX() - 0.5,
                vehicle.getPositionY() - 0.5,
                context.originX(),
                context.originY());
    }

    private double resolveVehicleHeadingDegrees(Vehicle vehicle) {
        List<int[]> path = vehicle.getCurrentPath();
        int waypointIndex = vehicle.getPathWaypointIndex();

        if (path != null && waypointIndex >= 0 && waypointIndex < path.size()) {
            int[] waypoint = path.get(waypointIndex);
            double targetX = waypoint[0] + 0.5;
            double targetY = waypoint[1] + 0.5;

            double dxTile = targetX - vehicle.getPositionX();
            double dyTile = targetY - vehicle.getPositionY();

            // Ignore near-zero vectors when the vehicle is exactly on a waypoint.
            if ((Math.abs(dxTile) + Math.abs(dyTile)) > 1e-5) {
                double dxScreen = (dxTile - dyTile) * projection.getHalfTileWidth();
                double dyScreen = (dxTile + dyTile) * projection.getHalfTileHeight();
                double headingDegrees = Math.toDegrees(Math.atan2(dyScreen, dxScreen));

                vehicleHeadingById.put(vehicle.getId(), headingDegrees);
                return headingDegrees;
            }
        }

        return vehicleHeadingById.getOrDefault(vehicle.getId(), 0.0);
    }

    private ImageView createVehicleSpriteView(Vehicle vehicle, double centerX, double centerY, double baseSize, double headingDegrees) {
        int sideProfileFrame = 12;
        String[] spriteCandidates = switch (vehicle.getType()) {
            case TRUCK -> new String[] {
                    vehicleFramePath("assets/vehicles/Civilian/Blue/Truck 1/carBlue6", sideProfileFrame),
                    vehicleFramePath("assets/vehicles/Civilian/Black/Truck 1/carBlack6", sideProfileFrame),
                    vehicleFramePath("assets/vehicles/Civilian/Red/Truck 1/carRed6", sideProfileFrame),
                    "assets/vehicles/Civilian/Blue/Truck 1/carBlue6_000.png"
            };
            case BUS -> new String[] {
                    vehicleFramePath("assets/vehicles/Civilian/Red/Bus 1/busRed1", sideProfileFrame),
                    "assets/vehicles/bus.png",
                    "assets/vehicles/Civilian/Red/Bus 1/busRed1_000.png",
                    "assets/vehicles/Civilian/Blue/Sedan 1/carBlue2_000.png",
                    "assets/vehicles/Civilian/Silver/Sedan 1/carSilver2_000.png",
                    "assets/vehicles/Civilian/Red/Pick-up 1/carRed1_000.png"
            };
        };

        Optional<Image> sprite = sprites.firstAvailable(spriteCandidates);
        if (sprite.isEmpty()) {
            return null;
        }

        ImageView spriteView = new ImageView(sprite.get());
        double width = baseSize * 1.55;
        double height = baseSize * 1.25;
        spriteView.setFitWidth(width);
        spriteView.setFitHeight(height);
        spriteView.setPreserveRatio(true);
        spriteView.setX(centerX - (width / 2.0));
        spriteView.setY(centerY - (height / 2.0));
        spriteView.setRotate(headingDegrees);
        spriteView.setSmooth(true);
        return spriteView;
    }

    private String vehicleFramePath(String prefix, int frame) {
        int clampedFrame = Math.floorMod(frame, 16);
        return String.format("%s_%03d.png", prefix, clampedFrame);
    }

    private ImageView createStopSpriteView(Stop stop, double centerX, double tileCenterY, double scale) {
        Optional<Image> sprite = sprites.firstAvailable(getStopSpriteCandidates(stop));
        if (sprite.isEmpty()) {
            return null;
        }

        double width = projection.getHalfTileWidth() * 1.15 * scale;
        double height = projection.getTileHeight() * 1.25 * scale;
        ImageView spriteView = new ImageView(sprite.get());
        spriteView.setFitWidth(width);
        spriteView.setFitHeight(height);
        spriteView.setPreserveRatio(true);
        placeSpriteByOpaqueFooting(spriteView, sprite.get(), centerX, tileCenterY + projection.getHalfTileHeight());
        return spriteView;
    }

    private String[] getStopSpriteCandidates(Stop stop) {
        if (stop != null && stop.getType() == StopType.SUPPLY) {
            return new String[] {"assets/stops/cargo_stop.png"};
        }
        return new String[] {"assets/stops/passenger_stop.png"};
    }

    private void renderSelection(RenderContext context) {
        if (!selectionActive || selectedTileX < 0 || selectedTileY < 0) {
            return;
        }

        if (gameMap != null) {
            for (City city : gameMap.getCities()) {
                if (city.contains(selectedTileX, selectedTileY)) {
                    renderSelectionFootprint(
                            context,
                            city.getStartX(),
                            city.getStartY(),
                            city.getEndX(),
                            city.getEndY());
                    return;
                }
            }

            for (IndustrialFacility facility : gameMap.getFacilities()) {
                if (facility.contains(selectedTileX, selectedTileY)) {
                    renderSelectionFootprint(
                            context,
                            facility.getStartX(),
                            facility.getStartY(),
                            facility.getEndX(),
                            facility.getEndY());
                    return;
                }
            }
        }

        renderSelectionTile(context, selectedTileX, selectedTileY);
    }

    private void renderSelectionFootprint(RenderContext context, int startX, int startY, int endX, int endY) {
        for (int y = startY; y < endY; y++) {
            for (int x = startX; x < endX; x++) {
                renderSelectionTile(context, x, y);
            }
        }
    }

    private void renderSelectionTile(RenderContext context, int tileX, int tileY) {
        IsometricProjection.ScreenPoint point =
                projection.tileToScreen(tileX, tileY, context.originX(), context.originY());
        Polygon outer = new Polygon(projection.createDiamond(point.x(), point.y()));
        outer.setFill(Color.TRANSPARENT);
        outer.setStroke(Color.YELLOW);
        outer.setStrokeWidth(2.5);
        outer.setOpacity(0.9);
        outer.setMouseTransparent(true);

        Polygon inner = new Polygon(projection.createInsetDiamond(point.x(), point.y(), 0.12));
        inner.setFill(Color.TRANSPARENT);
        inner.setStroke(Color.WHITE);
        inner.setStrokeWidth(1.1);
        inner.setOpacity(0.95);
        inner.setMouseTransparent(true);

        getChildren().add(outer);
        getChildren().add(inner);
    }

    private void addTileClickHandler(javafx.scene.Node node, int tileX, int tileY) {
        node.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
            dispatchTileClick(tileX, tileY);
            e.consume();
        });
    }

    private void addOpaqueSpriteClickHandler(ImageView imageView, Image image, int objectTileX, int objectTileY) {
        imageView.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
            if (consumeSuppressedTileClick() || tileClickHandler == null) {
                e.consume();
                return;
            }

            if (isOpaqueSpritePixel(imageView, image, e.getX(), e.getY())) {
                dispatchTileClick(objectTileX, objectTileY);
            } else {
                dispatchTileClickAt(imageView.localToParent(e.getX(), e.getY()));
            }
            e.consume();
        });
    }

    private void addVehicleSpriteClickHandler(ImageView imageView, Vehicle vehicle) {
        imageView.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
            if (consumeSuppressedTileClick()) {
                e.consume();
                return;
            }

            if (isOpaqueSpritePixel(imageView, imageView.getImage(), e.getX(), e.getY())) {
                if (vehicleClickHandler != null) {
                    vehicleClickHandler.accept(vehicle);
                }
            } else {
                dispatchTileClickAt(imageView.localToParent(e.getX(), e.getY()));
            }
            e.consume();
        });
    }

    private boolean isOpaqueSpritePixel(ImageView imageView, Image image, double localX, double localY) {
        if (image == null || image.getPixelReader() == null) {
            return true;
        }

        double displayedWidth = imageView.getBoundsInLocal().getWidth();
        double displayedHeight = imageView.getBoundsInLocal().getHeight();
        if (displayedWidth <= 0.0 || displayedHeight <= 0.0
                || localX < 0.0 || localY < 0.0
                || localX >= displayedWidth || localY >= displayedHeight) {
            return false;
        }

        int pixelX = clamp((int) Math.floor((localX / displayedWidth) * image.getWidth()), 0, (int) image.getWidth() - 1);
        int pixelY = clamp((int) Math.floor((localY / displayedHeight) * image.getHeight()), 0, (int) image.getHeight() - 1);
        return image.getPixelReader().getColor(pixelX, pixelY).getOpacity() > SPRITE_OPACITY_THRESHOLD;
    }

    private void placeSpriteByOpaqueFooting(ImageView imageView, Image image, double anchorX, double anchorY) {
        SpriteOpaqueBounds opaqueBounds = findOpaqueBounds(image);
        double displayedWidth = getDisplayedSpriteWidth(imageView, image);
        double displayedHeight = getDisplayedSpriteHeight(imageView, image);
        double scaleX = displayedWidth / image.getWidth();
        double scaleY = displayedHeight / image.getHeight();

        double opaqueCenterX = ((opaqueBounds.minX() + opaqueBounds.maxX() + 1.0) / 2.0) * scaleX;
        double opaqueBottomY = (opaqueBounds.maxY() + 1.0) * scaleY;

        imageView.setX(anchorX - opaqueCenterX);
        imageView.setY(anchorY - opaqueBottomY);
    }

    private SpriteOpaqueBounds findOpaqueBounds(Image image) {
        if (image == null || image.getPixelReader() == null) {
            return new SpriteOpaqueBounds(0, 0, 0, 0);
        }

        int width = Math.max(1, (int) image.getWidth());
        int height = Math.max(1, (int) image.getHeight());
        int minX = width - 1;
        int minY = height - 1;
        int maxX = 0;
        int maxY = 0;
        boolean found = false;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (image.getPixelReader().getColor(x, y).getOpacity() <= SPRITE_OPACITY_THRESHOLD) {
                    continue;
                }
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                maxX = Math.max(maxX, x);
                maxY = Math.max(maxY, y);
                found = true;
            }
        }

        if (!found) {
            return new SpriteOpaqueBounds(0, 0, width - 1, height - 1);
        }
        return new SpriteOpaqueBounds(minX, minY, maxX, maxY);
    }

    private double getDisplayedSpriteWidth(ImageView imageView, Image image) {
        if (!imageView.isPreserveRatio()) {
            return imageView.getFitWidth() > 0.0 ? imageView.getFitWidth() : image.getWidth();
        }
        double scale = getPreservedRatioScale(imageView, image);
        return image.getWidth() * scale;
    }

    private double getDisplayedSpriteHeight(ImageView imageView, Image image) {
        if (!imageView.isPreserveRatio()) {
            return imageView.getFitHeight() > 0.0 ? imageView.getFitHeight() : image.getHeight();
        }
        double scale = getPreservedRatioScale(imageView, image);
        return image.getHeight() * scale;
    }

    private double getPreservedRatioScale(ImageView imageView, Image image) {
        double fitWidth = imageView.getFitWidth() > 0.0 ? imageView.getFitWidth() : image.getWidth();
        double fitHeight = imageView.getFitHeight() > 0.0 ? imageView.getFitHeight() : image.getHeight();
        return Math.min(fitWidth / image.getWidth(), fitHeight / image.getHeight());
    }

    private void dispatchTileClickAt(Point2D panePoint) {
        if (gameMap == null || tileClickHandler == null || panePoint == null) {
            return;
        }

        if (consumeSuppressedTileClick()) {
            return;
        }

        RenderContext context = createRenderContext();
        findTileAtScreenPoint(
                panePoint.getX(),
                panePoint.getY(),
                context.originX(),
                context.originY())
                .ifPresent(tile -> dispatchTileClick(tile.x(), tile.y()));
    }

    private void dispatchTileClick(int tileX, int tileY) {
        if (tileClickHandler == null || consumeSuppressedTileClick()) {
            return;
        }

        tileClickHandler.accept(tileX, tileY);
    }

    private boolean consumeSuppressedTileClick() {
        if (!suppressNextTileClick) {
            return false;
        }

        suppressNextTileClick = false;
        return true;
    }

    private Optional<TileCoordinate> findTileAtScreenPoint(double screenX, double screenY, double originX, double originY) {
        IsometricProjection.ScreenPoint tilePoint = screenToTile(screenX, screenY, originX, originY);
        int baseX = (int) Math.floor(tilePoint.x());
        int baseY = (int) Math.floor(tilePoint.y());

        TileCoordinate bestTile = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (int y = baseY - 1; y <= baseY + 2; y++) {
            for (int x = baseX - 1; x <= baseX + 2; x++) {
                if (!gameMap.isInsideBounds(x, y)) {
                    continue;
                }

                IsometricProjection.ScreenPoint center = projection.tileToScreen(x, y, originX, originY);
                double normalizedDistance = projection.normalizedDiamondDistance(
                        screenX,
                        screenY,
                        center.x(),
                        center.y());
                if (normalizedDistance < bestDistance) {
                    bestDistance = normalizedDistance;
                    bestTile = new TileCoordinate(x, y);
                }
            }
        }

        double sideFaceTolerance = 1.0 + (projection.getTileElevation() / projection.getHalfTileHeight());
        if (bestTile != null && bestDistance <= sideFaceTolerance) {
            return Optional.of(bestTile);
        }
        return Optional.empty();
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

    private ViewportTileBounds calculateViewportTileBounds(RenderContext context, int paddingTiles) {
        double viewportWidth = getViewportWidth();
        double viewportHeight = getViewportHeight();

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

        int startX = clamp((int) Math.floor(minTileX) - paddingTiles, 0, Math.max(0, gameMap.getWidth() - 1));
        int startY = clamp((int) Math.floor(minTileY) - paddingTiles, 0, Math.max(0, gameMap.getHeight() - 1));
        int endX = clamp((int) Math.ceil(maxTileX) + paddingTiles, 0, Math.max(0, gameMap.getWidth() - 1));
        int endY = clamp((int) Math.ceil(maxTileY) + paddingTiles, 0, Math.max(0, gameMap.getHeight() - 1));

        int width = Math.max(1, endX - startX + 1);
        int height = Math.max(1, endY - startY + 1);
        return new ViewportTileBounds(startX, startY, width, height);
    }

    private boolean overlapsVisibleBounds(
            int startX,
            int startY,
            int width,
            int height,
            ViewportTileBounds visibleBounds
    ) {
        int endX = startX + width;
        int endY = startY + height;
        int visibleEndX = visibleBounds.x() + visibleBounds.width();
        int visibleEndY = visibleBounds.y() + visibleBounds.height();
        return endX >= visibleBounds.x()
                && startX <= visibleEndX
                && endY >= visibleBounds.y()
                && startY <= visibleEndY;
    }

    private double getViewportWidth() {
        double measuredWidth = getWidth() > 1.0 ? getWidth() : Double.POSITIVE_INFINITY;
        double sceneWidth = getScene() != null && getScene().getWidth() > 1.0
                ? getScene().getWidth()
                : Double.POSITIVE_INFINITY;
        double viewportWidth = Math.min(measuredWidth, sceneWidth);
        if (Double.isFinite(viewportWidth) && viewportWidth > 1.0) {
            return viewportWidth;
        }
        return DEFAULT_VIEWPORT_WIDTH;
    }

    private double getViewportHeight() {
        double measuredHeight = getHeight() > 1.0 ? getHeight() : Double.POSITIVE_INFINITY;
        double sceneHeight = getScene() != null && getScene().getHeight() > 1.0
                ? getScene().getHeight()
                : Double.POSITIVE_INFINITY;
        double viewportHeight = Math.min(measuredHeight, sceneHeight);
        if (Double.isFinite(viewportHeight) && viewportHeight > 1.0) {
            return viewportHeight;
        }
        return DEFAULT_VIEWPORT_HEIGHT;
    }

    private record RenderContext(double originX, double originY, double width, double height) {
    }

    private record MapDimensions(double baseOriginX, double baseOriginY, double width, double height) {
    }

    private record SpriteOpaqueBounds(int minX, int minY, int maxX, int maxY) {
    }

    private record TileCoordinate(int x, int y) {
    }

    @FunctionalInterface
    public interface TileDragHandler {
        boolean handle(int tileX, int tileY);
    }

    /**
     * Logical tile viewport bounds used to sync minimap viewport indication.
     */
    public record ViewportTileBounds(int x, int y, int width, int height) {
    }

}
