package com.transporttycoon.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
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

        setStyle("-fx-background-color: #203523;");

        Pane background = createMenuBackground();
        Rectangle dimOverlay = new Rectangle();
        dimOverlay.widthProperty().bind(widthProperty());
        dimOverlay.heightProperty().bind(heightProperty());
        dimOverlay.setFill(Color.color(0.05, 0.09, 0.07, 0.42));

        VBox menuPanel = createMenuPanel(onNewGame, onLoadGame, onExit);

        Label footer = new Label("Milestone 3  |  ELTE Software Technology");
        footer.setStyle("-fx-font-size: 11px; -fx-text-fill: rgba(236, 244, 232, 0.78);");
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
        panel.setStyle("""
                -fx-background-color: rgba(246, 250, 240, 0.93);
                -fx-background-radius: 10px;
                -fx-border-color: rgba(50, 79, 45, 0.55);
                -fx-border-width: 1px;
                -fx-border-radius: 10px;
                """);
        panel.setEffect(new DropShadow(28.0, Color.color(0.0, 0.0, 0.0, 0.36)));

        Label title = new Label("Mini Transport Tycoon");
        title.setStyle("""
                -fx-font-size: 38px;
                -fx-font-weight: bold;
                -fx-text-fill: #203523;
                """);
        title.setWrapText(true);
        title.setAlignment(Pos.CENTER);
        title.setMaxWidth(360);

        Label subtitle = new Label("Build routes. Transport goods. Grow profit.");
        subtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #5a684e;");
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
        hint.setStyle("-fx-font-size: 11px; -fx-text-fill: #7b856f;");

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
        button.setStyle(buttonStyle(tone, ButtonState.NORMAL));
        button.setOnMouseEntered(event -> button.setStyle(buttonStyle(tone, ButtonState.HOVER)));
        button.setOnMouseExited(event -> button.setStyle(buttonStyle(tone, ButtonState.NORMAL)));
        button.setOnMousePressed(event -> button.setStyle(buttonStyle(tone, ButtonState.PRESSED)));
        button.setOnMouseReleased(event -> {
            if (button.isHover()) {
                button.setStyle(buttonStyle(tone, ButtonState.HOVER));
            } else {
                button.setStyle(buttonStyle(tone, ButtonState.NORMAL));
            }
        });
        button.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (isFocused) {
                button.setStyle(buttonStyle(tone, ButtonState.FOCUSED));
            } else {
                button.setStyle(buttonStyle(tone, ButtonState.NORMAL));
            }
        });
        return button;
    }

    private String buttonStyle(ButtonTone tone, ButtonState state) {
        String background;
        String text;
        String border;

        switch (tone) {
            case PRIMARY -> {
                background = switch (state) {
                    case HOVER, FOCUSED -> "#3f9d47";
                    case PRESSED -> "#2e7834";
                    default -> "#357f3a";
                };
                text = "#ffffff";
                border = "#245a29";
            }
            case SECONDARY -> {
                background = switch (state) {
                    case HOVER, FOCUSED -> "#edf2e6";
                    case PRESSED -> "#d8e0d1";
                    default -> "#f7f9f2";
                };
                text = "#263528";
                border = "#a9b79d";
            }
            case DANGER -> {
                background = switch (state) {
                    case HOVER, FOCUSED -> "#b75a48";
                    case PRESSED -> "#884032";
                    default -> "#9f4d3e";
                };
                text = "#ffffff";
                border = "#743529";
            }
            default -> throw new IllegalStateException("Unexpected button tone: " + tone);
        }

        String focusRing = state == ButtonState.FOCUSED ? " -fx-effect: dropshadow(gaussian, rgba(64, 141, 214, 0.45), 10, 0.35, 0, 0);" : "";
        return String.format("""
                -fx-background-color: %s;
                -fx-text-fill: %s;
                -fx-font-size: 14px;
                -fx-font-weight: bold;
                -fx-background-radius: 7px;
                -fx-border-color: %s;
                -fx-border-radius: 7px;
                -fx-border-width: 1px;
                -fx-cursor: hand;
                %s
                """, background, text, border, focusRing);
    }

    private enum ButtonTone {
        PRIMARY,
        SECONDARY,
        DANGER
    }

    private enum ButtonState {
        NORMAL,
        HOVER,
        PRESSED,
        FOCUSED
    }
}
