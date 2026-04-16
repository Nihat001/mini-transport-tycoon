package com.transporttycoon.ui;

/**
 * Centralized UI styling constants for consistent application appearance.
 *
 * <p>M3-34: Provides standardized colors, fonts, and spacing values
 * across all UI components for Milestone 3 demo consistency.</p>
 *
 * @author Member 4
 * @since Milestone 3
 */
public final class UIStyles {

    private UIStyles() {
        // Utility class - prevent instantiation
    }

    // Color palette
    public static final String COLOR_PRIMARY = "#2196F3";
    public static final String COLOR_SUCCESS = "#4CAF50";
    public static final String COLOR_WARNING = "#FF9800";
    public static final String COLOR_ERROR = "#f44336";
    public static final String COLOR_INFO = "#607D8B";

    // Background colors
    public static final String BG_PANEL = "#ffffff";
    public static final String BG_LIGHT = "#f5f5f5";
    public static final String BG_DARK = "#222222";
    public static final String BG_SELECTED = "lightblue";
    public static final String BG_BUTTON_PRIMARY = "#4CAF50";
    public static final String BG_BUTTON_WARNING = "#FF9800";
    public static final String BG_BUTTON_SECONDARY = "#f0f0f0";

    // Text colors
    public static final String TEXT_PRIMARY = "#333333";
    public static final String TEXT_SECONDARY = "#666666";
    public static final String TEXT_MUTED = "#999999";
    public static final String TEXT_WHITE = "#ffffff";
    public static final String TEXT_ERROR = "#cc0000";
    public static final String TEXT_SUCCESS = "#009900";
    public static final String TEXT_STATUS = "#0066cc";

    // Font sizes
    public static final String FONT_SIZE_SMALL = "11px";
    public static final String FONT_SIZE_NORMAL = "12px";
    public static final String FONT_SIZE_LARGE = "14px";
    public static final String FONT_SIZE_TITLE = "16px";
    public static final String FONT_SIZE_HEADER = "18px";

    // Spacing
    public static final int SPACING_SMALL = 4;
    public static final int SPACING_NORMAL = 8;
    public static final int SPACING_LARGE = 10;
    public static final int SPACING_XLARGE = 14;

    // Padding
    public static final int PADDING_SMALL = 4;
    public static final int PADDING_NORMAL = 8;
    public static final int PADDING_LARGE = 10;
    public static final int PANEL_PADDING = 12;

    // Border styles
    public static final String BORDER_DEFAULT = "gray";
    public static final String BORDER_LIGHT = "#cccccc";
    public static final String BORDER_RADIUS_SMALL = "3px";

    // Pre-built style strings
    public static final String STYLE_PANEL = "-fx-border-color: " + BORDER_DEFAULT + "; -fx-background-color: " + BG_PANEL + ";";
    public static final String STYLE_TITLE_BOLD = "-fx-font-size: " + FONT_SIZE_LARGE + "; -fx-font-weight: bold;";
    public static final String STYLE_HEADER_BOLD = "-fx-font-size: " + FONT_SIZE_HEADER + "; -fx-font-weight: bold;";
    public static final String STYLE_LABEL_MUTED = "-fx-font-size: " + FONT_SIZE_NORMAL + "; -fx-text-fill: " + TEXT_SECONDARY + ";";
    public static final String STYLE_LABEL_SMALL = "-fx-font-size: " + FONT_SIZE_SMALL + ";";
    public static final String STYLE_MONOSPACE = "-fx-font-family: monospace; -fx-font-size: " + FONT_SIZE_SMALL + ";";
    public static final String STYLE_ERROR = "-fx-text-fill: " + TEXT_ERROR + "; -fx-font-size: " + FONT_SIZE_NORMAL + ";";
    public static final String STYLE_SUCCESS = "-fx-text-fill: " + TEXT_SUCCESS + "; -fx-font-size: " + FONT_SIZE_NORMAL + ";";
    public static final String STYLE_STATUS = "-fx-text-fill: " + TEXT_STATUS + "; -fx-font-size: " + FONT_SIZE_NORMAL + ";";

    // Button styles
    public static final String STYLE_BUTTON_PRIMARY = "-fx-background-color: " + BG_BUTTON_PRIMARY + "; -fx-text-fill: " + TEXT_WHITE + "; -fx-font-weight: bold;";
    public static final String STYLE_BUTTON_WARNING = "-fx-background-color: " + BG_BUTTON_WARNING + "; -fx-text-fill: " + TEXT_WHITE + "; -fx-font-weight: bold;";
    public static final String STYLE_BUTTON_SELECTED = "-fx-background-color: " + COLOR_PRIMARY + "; -fx-text-fill: " + TEXT_WHITE + "; -fx-font-weight: bold;";
    public static final String STYLE_BUTTON_DEFAULT = "-fx-background-color: " + BG_BUTTON_SECONDARY + "; -fx-text-fill: " + TEXT_PRIMARY + ";";

    // Status message backgrounds
    public static final String STYLE_ERROR_HIGHLIGHT = "-fx-text-fill: " + TEXT_ERROR + "; -fx-font-size: " + FONT_SIZE_NORMAL + "; -fx-font-weight: bold; -fx-background-color: #ffeeee; -fx-padding: " + PADDING_SMALL + "px; -fx-background-radius: " + BORDER_RADIUS_SMALL + ";";
    public static final String STYLE_SUCCESS_HIGHLIGHT = "-fx-text-fill: " + TEXT_SUCCESS + "; -fx-font-size: " + FONT_SIZE_NORMAL + "; -fx-font-weight: bold; -fx-background-color: #eeffee; -fx-padding: " + PADDING_SMALL + "px; -fx-background-radius: " + BORDER_RADIUS_SMALL + ";";

    /**
     * Creates a style string for simulation status based on running state.
     *
     * @param running true if simulation is running
     * @return appropriate CSS style string
     */
    public static String getSimulationStatusStyle(boolean running) {
        if (running) {
            return "-fx-font-size: " + FONT_SIZE_NORMAL + "; -fx-text-fill: " + COLOR_SUCCESS + "; -fx-font-weight: bold;";
        }
        return "-fx-font-size: " + FONT_SIZE_NORMAL + "; -fx-text-fill: " + TEXT_SECONDARY + ";";
    }

    /**
     * Creates a style string for simulation button based on running state.
     *
     * @param running true if simulation is running
     * @return appropriate CSS style string
     */
    public static String getSimulationButtonStyle(boolean running) {
        if (running) {
            return "-fx-background-color: " + BG_BUTTON_WARNING + "; -fx-text-fill: " + TEXT_WHITE + "; -fx-font-weight: bold;";
        }
        return "-fx-background-color: " + BG_BUTTON_PRIMARY + "; -fx-text-fill: " + TEXT_WHITE + "; -fx-font-weight: bold;";
    }
}
