package com.transporttycoon.ui;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.stage.Stage;

/**
 * Loads Paprika Transit window icons from resources, with a generated fallback.
 */
public final class GameIconLoader {
    private static final double FALLBACK_ICON_SIZE = 128.0;

    private GameIconLoader() {
        // Utility class.
    }

    public static void applyTo(Stage stage) {
        if (stage == null || !stage.getIcons().isEmpty()) {
            return;
        }

        List<Image> icons = loadResourceIcons();
        if (icons.isEmpty()) {
            icons.add(createFallbackIcon());
        }
        stage.getIcons().addAll(icons);
    }

    private static List<Image> loadResourceIcons() {
        List<Image> icons = new ArrayList<>();
        for (String path : Branding.ICON_RESOURCE_PATHS) {
            try (InputStream stream = GameIconLoader.class.getResourceAsStream(path)) {
                if (stream == null) {
                    continue;
                }

                Image icon = new Image(stream);
                if (!icon.isError()) {
                    icons.add(icon);
                }
            } catch (RuntimeException | java.io.IOException ignored) {
                // Missing or invalid optional icon files must not prevent startup.
            }
        }
        return icons;
    }

    private static Image createFallbackIcon() {
        Canvas canvas = new Canvas(FALLBACK_ICON_SIZE, FALLBACK_ICON_SIZE);
        GraphicsContext graphics = canvas.getGraphicsContext2D();

        graphics.setFill(Color.web("#17231d"));
        graphics.fillRoundRect(0, 0, FALLBACK_ICON_SIZE, FALLBACK_ICON_SIZE, 28, 28);

        graphics.setStroke(Color.web("#101712"));
        graphics.setLineWidth(8);
        graphics.setFill(Color.web("#b84033"));
        graphics.fillOval(31, 28, 66, 82);
        graphics.strokeOval(31, 28, 66, 82);

        graphics.setFill(Color.web("#d95a45"));
        graphics.fillOval(44, 32, 37, 70);

        graphics.setStroke(Color.web("#f1e2bc"));
        graphics.setLineWidth(12);
        graphics.strokeArc(24, 45, 76, 52, 205, 125, ArcType.OPEN);

        graphics.setStroke(Color.web("#5c332b"));
        graphics.setLineWidth(2.5);
        graphics.strokeArc(24, 45, 76, 52, 205, 125, ArcType.OPEN);

        graphics.setFill(Color.web("#5f8f46"));
        graphics.fillRoundRect(58, 12, 14, 26, 7, 7);
        graphics.setStroke(Color.web("#263b24"));
        graphics.setLineWidth(4);
        graphics.strokeRoundRect(58, 12, 14, 26, 7, 7);

        graphics.setStroke(Color.web("#e7d49f"));
        graphics.setLineWidth(3);
        graphics.strokeLine(52, 68, 62, 69);
        graphics.strokeLine(71, 70, 82, 71);

        SnapshotParameters parameters = new SnapshotParameters();
        parameters.setFill(Color.TRANSPARENT);
        return canvas.snapshot(parameters, new WritableImage((int) FALLBACK_ICON_SIZE, (int) FALLBACK_ICON_SIZE));
    }
}
