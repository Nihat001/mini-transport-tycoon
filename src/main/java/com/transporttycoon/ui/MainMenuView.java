package com.transporttycoon.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;

/**
 * Main menu screen for launching core game actions.
 */
public class MainMenuView extends StackPane {
    private static final double TILE_WIDTH = 96.0;
    private static final double TILE_HEIGHT = 48.0;
    private static final double BUTTON_WIDTH = 260.0;
    private static final double BUTTON_HEIGHT = 44.0;

    /**
     * Creates the main menu view.
     *
     * @param onNewGame callback for starting a new game
     * @param onLoadGame callback for loading a saved game
     * @param onExit callback for exiting the application
     */
    public MainMenuView(Runnable onNewGame, Runnable onLoadGame, Runnable onExit) {
        if (onNewGame == null || onLoadGame == null || onExit == null) {
            throw new IllegalArgumentException("Main menu callbacks cannot be null");
        }

        getStyleClass().add("main-menu-root");

        Pane background = createMenuBackground();
        Rectangle dimOverlay = new Rectangle();
        dimOverlay.widthProperty().bind(widthProperty());
        dimOverlay.heightProperty().bind(heightProperty());
        dimOverlay.setFill(Color.color(0.05, 0.09, 0.07, 0.42));

        VBox menuPanel = createMenuPanel(onNewGame, onLoadGame, onExit);

        Label footer = new Label(Branding.GAME_TITLE + "  |  ELTE Software Technology");
        footer.getStyleClass().add("main-menu-footer");
        StackPane.setAlignment(footer, Pos.BOTTOM_CENTER);
        StackPane.setMargin(footer, new Insets(0, 0, 18, 0));

        getChildren().addAll(background, dimOverlay, menuPanel, footer);
    }

    private Pane createMenuBackground() {
        Pane pane = new Pane();
        pane.setMouseTransparent(true);
        pane.prefWidthProperty().bind(widthProperty());
        pane.prefHeightProperty().bind(heightProperty());

        pane.widthProperty().addListener((obs, oldValue, newValue) -> drawBackground(pane));
        pane.heightProperty().addListener((obs, oldValue, newValue) -> drawBackground(pane));
        return pane;
    }

    private void drawBackground(Pane pane) {
        double width = pane.getWidth();
        double height = pane.getHeight();
        if (width <= 0.0 || height <= 0.0) {
            return;
        }

        pane.getChildren().clear();

        Rectangle base = new Rectangle(width, height);
        base.setFill(Color.web("#264629"));
        pane.getChildren().add(base);

        double originX = width * 0.50;
        double originY = 58.0;
        int columns = (int) Math.ceil(width / TILE_WIDTH) + 8;
        int rows = (int) Math.ceil(height / TILE_HEIGHT) + 8;

        for (int y = -2; y < rows; y++) {
            for (int x = -columns / 2; x < columns / 2; x++) {
                double centerX = originX + (x - y) * (TILE_WIDTH / 2.0);
                double centerY = originY + (x + y) * (TILE_HEIGHT / 2.0);
                if (centerX < -TILE_WIDTH || centerX > width + TILE_WIDTH
                        || centerY < -TILE_HEIGHT || centerY > height + TILE_HEIGHT) {
                    continue;
                }

                Polygon tile = createDiamond(centerX, centerY, TILE_WIDTH / 2.0, TILE_HEIGHT / 2.0);
                tile.setFill(resolveBackgroundTileColor(x, y));
                tile.setStroke(Color.color(0.10, 0.18, 0.08, 0.42));
                tile.setStrokeWidth(0.8);
                pane.getChildren().add(tile);

                if (isRoadTile(x, y)) {
                    Polygon road = createDiamond(centerX, centerY, TILE_WIDTH / 2.0, TILE_HEIGHT / 2.0);
                    road.setFill(Color.color(0.24, 0.26, 0.25, 0.82));
                    road.setStroke(Color.color(0.86, 0.88, 0.77, 0.34));
                    road.setStrokeWidth(0.7);
                    pane.getChildren().add(road);
                }
            }
        }
    }

    private Color resolveBackgroundTileColor(int x, int y) {
        if ((x + y) % 11 == 0) {
            return Color.web("#4d8fce").deriveColor(0.0, 0.95, 0.95, 0.82);
        }
        if ((x * 3 + y * 5) % 17 == 0) {
            return Color.web("#356b38");
        }
        if ((x - y) % 9 == 0) {
            return Color.web("#7aa74a");
        }
        return Color.web("#6fa143");
    }

    private boolean isRoadTile(int x, int y) {
        return y == 4 || x == 2 || (x + y) == 9;
    }

    private Polygon createDiamond(double centerX, double centerY, double halfWidth, double halfHeight) {
        return new Polygon(
                centerX, centerY - halfHeight,
                centerX + halfWidth, centerY,
                centerX, centerY + halfHeight,
                centerX - halfWidth, centerY
        );
    }

    private VBox createMenuPanel(Runnable onNewGame, Runnable onLoadGame, Runnable onExit) {
        VBox panel = new VBox(16);
        panel.setAlignment(Pos.CENTER);
        panel.setPadding(new Insets(38, 42, 34, 42));
        panel.setMaxWidth(430);
        panel.getStyleClass().add("main-menu-card");

        Label title = new Label(Branding.GAME_TITLE);
        title.getStyleClass().add("main-menu-title");
        title.setWrapText(true);
        title.setAlignment(Pos.CENTER);
        title.setMaxWidth(360);

        Label subtitle = new Label(Branding.TAGLINE);
        subtitle.getStyleClass().add("main-menu-subtitle");
        subtitle.setAlignment(Pos.CENTER);

        VBox buttons = new VBox(11);
        buttons.setAlignment(Pos.CENTER);
        buttons.setPadding(new Insets(12, 0, 4, 0));
        VBox.setVgrow(buttons, Priority.NEVER);

        Button newGameButton = createMenuButton("New Game", ButtonTone.PRIMARY);
        Button loadGameButton = createMenuButton("Load Game", ButtonTone.SECONDARY);
        Button exitButton = createMenuButton("Exit", ButtonTone.DANGER);

        newGameButton.setOnAction(event -> onNewGame.run());
        loadGameButton.setOnAction(event -> onLoadGame.run());
        exitButton.setOnAction(event -> onExit.run());

        buttons.getChildren().addAll(newGameButton, loadGameButton, exitButton);

        Label hint = new Label("2.5D transport management demo");
        hint.getStyleClass().add("main-menu-hint");

        panel.getChildren().addAll(title, subtitle, buttons, hint);
        return panel;
    }

    private Button createMenuButton(String text, ButtonTone tone) {
        Button button = new Button(text);
        button.setPrefWidth(BUTTON_WIDTH);
        button.setMinWidth(BUTTON_WIDTH);
        button.setPrefHeight(BUTTON_HEIGHT);
        button.setMinHeight(BUTTON_HEIGHT);
        button.setFocusTraversable(true);
        button.getStyleClass().addAll("main-menu-button", tone.styleClass());
        return button;
    }

    private enum ButtonTone {
        PRIMARY("menu-button-primary"),
        SECONDARY("menu-button-secondary"),
        DANGER("menu-button-danger");

        private final String styleClass;

        ButtonTone(String styleClass) {
            this.styleClass = styleClass;
        }

        private String styleClass() {
            return styleClass;
        }
    }
}
