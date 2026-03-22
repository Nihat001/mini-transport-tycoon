package com.transporttycoon.ui;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.tile.Tile;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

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
        renderMap();
    }

    /**
     * Renders the current game map by drawing tiles.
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
                    getChildren().add(rect);
                }
            }
        }
    }

    /**
     * Returns the color to use for rendering a tile.
     *
     * <p>This is a placeholder implementation. Subclasses of Tile should
     * override or provide specific colors in the future.</p>
     *
     * @param tile the tile to get color for
     * @return the color for the tile
     */
    private Color getTileColor(Tile tile) {
        // Placeholder: all tiles are green for now
        return Color.GREEN;
    }
}