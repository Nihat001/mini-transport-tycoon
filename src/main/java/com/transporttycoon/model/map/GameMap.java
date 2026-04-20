package com.transporttycoon.model.map;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.facility.City;
import com.transporttycoon.model.facility.IndustrialFacility;
import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.tile.Tile;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Represents the game's tile-based map.
 *
 * <p>The map stores tile references in a two-dimensional array and provides
 * basic accessors for reading and updating map contents.</p>
 */
public class GameMap {
    private final int width;
    private final int height;
    private final Tile[][] tiles;
    private final boolean[][] roads;
    private final List<Garage> garages = new CopyOnWriteArrayList<>();
    private final List<Route> routes = new CopyOnWriteArrayList<>();
    private final List<City> cities = new CopyOnWriteArrayList<>();
    private final List<IndustrialFacility> facilities = new CopyOnWriteArrayList<>();
    private final List<Stop> stops = new CopyOnWriteArrayList<>();

    /**
     * Creates a new empty map with the given dimensions.
     *
     * @param width the number of columns in the map
     * @param height the number of rows in the map
     * @throws IllegalArgumentException if width or height is not positive
     */
    public GameMap(int width, int height) {
        if (width <= 0) {
            throw new IllegalArgumentException("Width must be positive");
        }
        if (height <= 0) {
            throw new IllegalArgumentException("Height must be positive");
        }
        this.width = width;
        this.height = height;
        this.tiles = new Tile[height][width];
        this.roads = new boolean[height][width];
    }

    /**
     * Returns the map width in tiles.
     *
     * @return the map width
     */
    public int getWidth() {
        return width;
    }

    /**
     * Returns the map height in tiles.
     *
     * @return the map height
     */
    public int getHeight() {
        return height;
    }

    /**
     * Returns the tile stored at the given coordinates.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return the tile at the requested position, or {@code null} if none is set
     * @throws IndexOutOfBoundsException if the coordinates are outside the map
     */
    public Tile getTile(int x, int y) {
        validateCoordinates(x, y);
        return tiles[y][x];
    }

    /**
     * Stores a tile at the given coordinates.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @param tile the tile to store
     * @throws IndexOutOfBoundsException if the coordinates are outside the map
     * @throws IllegalArgumentException if the tile is not {@code null} and its
     *         coordinates do not match the target position
     */
    public void setTile(int x, int y, Tile tile) {
        validateCoordinates(x, y);
        if (tile != null && (tile.getX() != x || tile.getY() != y)) {
            throw new IllegalArgumentException("Tile coordinates must match the map position");
        }
        tiles[y][x] = tile;
    }

    /**
     * Checks whether the given coordinates are inside the map bounds.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} when the coordinates are inside the map, otherwise {@code false}
     */
    public boolean isInsideBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    /**
     * Returns an unmodifiable list of garages placed on the map.
     *
     * @return list of garages
     */
    public List<Garage> getGarages() {
        return Collections.unmodifiableList(garages);
    }

    /**
     * Determines whether a garage can be placed at the given tile.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} if the tile exists, is buildable, and not occupied
     */
    public boolean canPlaceGarage(int x, int y) {
        if (!isInsideBounds(x, y)) {
            return false;
        }
        Tile tile = getTile(x, y);
        if (tile == null || !tile.isBuildable()) {
            return false;
        }
        if (roads[y][x]) {
            return false;
        }
        return !isTileOccupied(x, y);
    }

    /**
     * Places a garage at the given tile location.
     *
     * @param garage the garage to place
     * @throws IllegalArgumentException if placement is invalid
     */
    public void placeGarage(Garage garage) {
        if (garage == null) {
            throw new IllegalArgumentException("Garage cannot be null");
        }
        int x = garage.getX();
        int y = garage.getY();
        if (!canPlaceGarage(x, y)) {
            throw new IllegalArgumentException("Cannot place garage at coordinates: " + x + ", " + y);
        }
        garages.add(garage);
    }

    /**
     * Removes an empty player-placed garage at the given tile.
     *
     * @return {@code true} if an empty garage was removed
     */
    public boolean removeGarageAt(int x, int y) {
        for (Garage garage : garages) {
            if (garage.getX() == x && garage.getY() == y && garage.getVehicleCount() == 0) {
                return garages.remove(garage);
            }
        }
        return false;
    }

    /**
     * Returns whether a garage exists at the given tile.
     */
    public boolean hasGarageAt(int x, int y) {
        return garages.stream().anyMatch(g -> g.getX() == x && g.getY() == y);
    }

    /**
     * Returns whether a garage at the given tile can be safely removed.
     */
    public boolean canRemoveGarageAt(int x, int y) {
        return garages.stream().anyMatch(g -> g.getX() == x && g.getY() == y && g.getVehicleCount() == 0);
    }

    /**
     * Returns whether a road already exists at the given coordinates.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} if a road is present, otherwise {@code false}
     */
    public boolean hasRoad(int x, int y) {
        validateCoordinates(x, y);
        return roads[y][x];
    }

    /**
     * Checks whether a road can be built at the given tile.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} if the tile is buildable and not occupied
     */
    public boolean canBuildRoad(int x, int y) {
        if (!isInsideBounds(x, y)) {
            return false;
        }
        Tile tile = getTile(x, y);
        if (tile == null || !tile.isBuildable() || roads[y][x]) {
            return false;
        }
        return !isTileOccupied(x, y);
    }

    /**
     * Builds a road at the given tile coordinates.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @throws IllegalArgumentException if the road cannot be built there
     */
    public void buildRoad(int x, int y) {
        if (!canBuildRoad(x, y)) {
            throw new IllegalArgumentException("Cannot build road at coordinates: " + x + ", " + y);
        }
        roads[y][x] = true;
    }

    /**
     * Removes a player-built road from the given tile.
     *
     * @return {@code true} if a road was removed
     */
    public boolean removeRoad(int x, int y) {
        if (!isInsideBounds(x, y) || !roads[y][x]) {
            return false;
        }
        roads[y][x] = false;
        return true;
    }

    /**
     * Returns an unmodifiable list of routes registered on this map.
     *
     * @return list of routes
     */
    public List<Route> getRoutes() {
        return Collections.unmodifiableList(routes);
    }

    /**
     * Registers a route on this map.
     *
     * @param route the route to add
     * @throws IllegalArgumentException if route is null
     */
    public void addRoute(Route route) {
        if (route == null) {
            throw new IllegalArgumentException("Route cannot be null");
        }
        routes.add(route);
    }

    /**
     * Returns an unmodifiable list of cities on this map.
     *
     * @return list of cities
     */
    public List<City> getCities() {
        return Collections.unmodifiableList(cities);
    }

    /**
     * Checks whether a city can be placed on this map.
     *
     * <p>Validates that the entire city footprint is within bounds, all underlying
     * tiles are buildable, and no overlap exists with other cities, facilities,
     * garages, stops, or roads.</p>
     *
     * @param city the city to validate
     * @return {@code true} if the city can be placed
     */
    public boolean canPlaceCity(City city) {
        if (city == null) {
            return false;
        }
        // Bounds check for the full footprint
        if (!isInsideBounds(city.getStartX(), city.getStartY())
                || !isInsideBounds(city.getEndX() - 1, city.getEndY() - 1)) {
            return false;
        }
        // All tiles must be buildable
        for (int y = city.getStartY(); y < city.getEndY(); y++) {
            for (int x = city.getStartX(); x < city.getEndX(); x++) {
                Tile tile = getTile(x, y);
                if (tile == null || !tile.isBuildable()) {
                    return false;
                }
                if (roads[y][x]) {
                    return false;
                }
            }
        }
        // No overlap with existing cities
        if (cities.stream().anyMatch(c -> c.overlaps(city))) {
            return false;
        }
        // No overlap with existing facilities
        if (facilities.stream().anyMatch(f -> f.overlaps(city))) {
            return false;
        }
        // No garage or stop inside the footprint
        for (int y = city.getStartY(); y < city.getEndY(); y++) {
            for (int x = city.getStartX(); x < city.getEndX(); x++) {
                final int fx = x;
                final int fy = y;
                if (garages.stream().anyMatch(g -> g.getX() == fx && g.getY() == fy)) {
                    return false;
                }
                if (stops.stream().anyMatch(s -> (int) s.getPositionX() == fx && (int) s.getPositionY() == fy)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Adds a city to this map.
     *
     * @param city the city to add
     * @throws IllegalArgumentException if city is null or placement is invalid
     */
    public void addCity(City city) {
        if (city == null) {
            throw new IllegalArgumentException("City cannot be null");
        }
        if (!canPlaceCity(city)) {
            throw new IllegalArgumentException("Cannot place city at: " + city);
        }
        cities.add(city);
    }

    /**
     * Returns an unmodifiable list of industrial facilities on this map.
     */
    public List<IndustrialFacility> getFacilities() {
        return Collections.unmodifiableList(facilities);
    }

    /**
     * Checks whether a facility can be placed on this map.
     *
     * <p>Validates that the entire facility footprint is within bounds, all underlying
     * tiles are buildable, and no overlap exists with other facilities, cities,
     * garages, stops, or roads.</p>
     *
     * @param facility the facility to validate
     * @return {@code true} if the facility can be placed
     */
    public boolean canPlaceFacility(IndustrialFacility facility) {
        if (facility == null) {
            return false;
        }
        // Bounds check for the full footprint
        if (!isInsideBounds(facility.getStartX(), facility.getStartY())
                || !isInsideBounds(facility.getEndX() - 1, facility.getEndY() - 1)) {
            return false;
        }
        // All tiles must be buildable
        for (int y = facility.getStartY(); y < facility.getEndY(); y++) {
            for (int x = facility.getStartX(); x < facility.getEndX(); x++) {
                Tile tile = getTile(x, y);
                if (tile == null || !tile.isBuildable()) {
                    return false;
                }
                if (roads[y][x]) {
                    return false;
                }
            }
        }
        // No overlap with existing facilities
        if (facilities.stream().anyMatch(f -> f.overlaps(facility))) {
            return false;
        }
        // No overlap with existing cities
        if (cities.stream().anyMatch(c -> c.overlaps(facility))) {
            return false;
        }
        // No garage or stop inside the footprint
        for (int y = facility.getStartY(); y < facility.getEndY(); y++) {
            for (int x = facility.getStartX(); x < facility.getEndX(); x++) {
                final int fx = x;
                final int fy = y;
                if (garages.stream().anyMatch(g -> g.getX() == fx && g.getY() == fy)) {
                    return false;
                }
                if (stops.stream().anyMatch(s -> (int) s.getPositionX() == fx && (int) s.getPositionY() == fy)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Adds an industrial facility to this map.
     *
     * @param facility facility to add
     * @throws IllegalArgumentException if facility is null or placement is invalid
     */
    public void addFacility(IndustrialFacility facility) {
        if (facility == null) {
            throw new IllegalArgumentException("Facility cannot be null");
        }
        if (!canPlaceFacility(facility)) {
            throw new IllegalArgumentException("Cannot place facility at: " + facility);
        }
        facilities.add(facility);
    }

    /**
     * Returns an unmodifiable list of stops on this map.
     *
     * @return list of stops
     */
    public List<Stop> getStops() {
        return Collections.unmodifiableList(stops);
    }

    /**
     * Determines whether a stop can be placed at the given tile.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} if the tile exists, is buildable, and not occupied
     */
    public boolean canPlaceStop(int x, int y) {
        if (!isInsideBounds(x, y)) {
            return false;
        }
        Tile tile = getTile(x, y);
        if (tile == null || !tile.isBuildable()) {
            return false;
        }
        if (roads[y][x]) {
            return false;
        }
        return !isTileOccupied(x, y);
    }

    /**
     * Adds a stop to this map.
     *
     * @param stop the stop to add
     * @throws IllegalArgumentException if stop is null
     */
    public void addStop(Stop stop) {
        if (stop == null) {
            throw new IllegalArgumentException("Stop cannot be null");
        }
        stops.add(stop);
    }

    /**
     * Removes an unassigned player-placed stop at the given tile.
     *
     * @return {@code true} if a stop was removed
     */
    public boolean removeStopAt(int x, int y) {
        for (Stop stop : stops) {
            if (isStopAt(stop, x, y) && !isStopUsedByRoute(stop)) {
                return stops.remove(stop);
            }
        }
        return false;
    }

    /**
     * Returns whether a stop exists at the given tile.
     */
    public boolean hasStopAt(int x, int y) {
        return stops.stream().anyMatch(stop -> isStopAt(stop, x, y));
    }

    /**
     * Returns whether the stop at the given tile can be safely removed.
     */
    public boolean canRemoveStopAt(int x, int y) {
        return stops.stream().anyMatch(stop -> isStopAt(stop, x, y) && !isStopUsedByRoute(stop));
    }

    /**
     * Checks whether the given tile is occupied by a garage, stop, city, or facility.
     *
     * @param x the tile x-coordinate
     * @param y the tile y-coordinate
     * @return {@code true} if the tile is occupied by any structure
     */
    public boolean isTileOccupied(int x, int y) {
        if (garages.stream().anyMatch(g -> g.getX() == x && g.getY() == y)) {
            return true;
        }
        if (stops.stream().anyMatch(s -> (int) s.getPositionX() == x && (int) s.getPositionY() == y)) {
            return true;
        }
        if (cities.stream().anyMatch(c -> c.contains(x, y))) {
            return true;
        }
        return facilities.stream().anyMatch(f -> f.contains(x, y));
    }

    private boolean isStopAt(Stop stop, int x, int y) {
        return stop != null && (int) stop.getPositionX() == x && (int) stop.getPositionY() == y;
    }

    private boolean isStopUsedByRoute(Stop stop) {
        return routes.stream().anyMatch(route -> route.getStops().contains(stop));
    }

    private void validateCoordinates(int x, int y) {
        if (!isInsideBounds(x, y)) {
            throw new IndexOutOfBoundsException(
                    "Coordinates out of bounds: (" + x + ", " + y + ")");
        }
    }
}
