package com.transporttycoon.ui;

import java.util.List;

/**
 * Centralized user-facing branding for the application.
 */
public final class Branding {
    public static final String GAME_TITLE = "Paprika Transit";
    public static final String GAME_WINDOW_TITLE = GAME_TITLE + " - Game";
    public static final String TAGLINE = "Build routes. Transport goods. Grow profit.";

    public static final List<String> ICON_RESOURCE_PATHS = List.of(
            "/icons/paprika-transit-16.png",
            "/icons/paprika-transit-32.png",
            "/icons/paprika-transit-64.png",
            "/icons/paprika-transit-128.png",
            "/icons/paprika-transit-256.png"
    );

    private Branding() {
        // Utility class.
    }
}
