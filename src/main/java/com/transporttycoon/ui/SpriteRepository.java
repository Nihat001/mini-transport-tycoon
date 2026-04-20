package com.transporttycoon.ui;

import javafx.scene.image.Image;

import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Centralized classpath sprite loader with caching and graceful missing-asset handling.
 */
public final class SpriteRepository {
    private static final SpriteRepository INSTANCE = new SpriteRepository();

    private final Map<String, Optional<Image>> imageCache = new ConcurrentHashMap<>();
    private final Set<String> missingLogged = ConcurrentHashMap.newKeySet();

    private SpriteRepository() {
    }

    public static SpriteRepository getInstance() {
        return INSTANCE;
    }

    /**
     * Gets an image from the classpath under resources. Paths are relative, e.g. assets/tiles/grass.png.
     */
    public Optional<Image> getImage(String resourcePath) {
        if (resourcePath == null || resourcePath.isBlank()) {
            return Optional.empty();
        }

        String normalized = normalize(resourcePath);
        return imageCache.computeIfAbsent(normalized, this::loadImage);
    }

    /**
     * Returns the first image that exists from the given candidates.
     */
    public Optional<Image> firstAvailable(String... resourcePaths) {
        if (resourcePaths == null) {
            return Optional.empty();
        }

        for (String resourcePath : resourcePaths) {
            Optional<Image> image = getImage(resourcePath);
            if (image.isPresent()) {
                return image;
            }
        }

        return Optional.empty();
    }

    private Optional<Image> loadImage(String normalizedPath) {
        String classpathPath = "/" + normalizedPath;
        try (InputStream stream = SpriteRepository.class.getResourceAsStream(classpathPath)) {
            if (stream == null) {
                logMissing(normalizedPath);
                return Optional.empty();
            }

            Image image = new Image(stream);
            if (image.isError()) {
                logMissing(normalizedPath);
                return Optional.empty();
            }

            return Optional.of(image);
        } catch (Exception ex) {
            logMissing(normalizedPath);
            return Optional.empty();
        }
    }

    private String normalize(String path) {
        String normalized = path.replace('\\', '/');
        if (normalized.startsWith("/")) {
            return normalized.substring(1);
        }
        return normalized;
    }

    private void logMissing(String normalizedPath) {
        if (missingLogged.add(normalizedPath)) {
            System.err.println("[SpriteRepository] Missing asset: " + normalizedPath);
        }
    }
}
