package com.transporttycoon.service;

import java.util.Set;

import com.transporttycoon.MainApp;
import com.transporttycoon.service.SaveGamePersistence.SaveGameException;
import com.transporttycoon.service.SaveGamePersistence.SaveStatus;

/**
 * Validates saved game data before it is written to or restored from persistence.
 */
public final class SaveGameStateValidator {
    private static final Set<Integer> SUPPORTED_SPEEDS = Set.of(1, 2, 4);

    private SaveGameStateValidator() {
    }

    public static void validate(MainApp.SavedGameState state) throws SaveGameException {
        if (state == null) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save does not contain game state.",
                    "SavedGameState is null");
        }
        if (state.width() <= 0 || state.height() <= 0) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save has invalid map dimensions.",
                    "width=" + state.width() + ", height=" + state.height());
        }
        if (!Double.isFinite(state.playerMoney())) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save is missing valid player economy state.",
                    "playerMoney=" + state.playerMoney());
        }
        if (state.tiles() == null || state.tiles().length != state.height()) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save is missing map terrain data.",
                    "Tile row count does not match map height");
        }
        if (state.roads() == null || state.roads().length != state.height()) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save is missing road data.",
                    "Road row count does not match map height");
        }
        for (int y = 0; y < state.height(); y++) {
            if (state.tiles()[y] == null || state.tiles()[y].length != state.width()) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has incomplete map terrain data.",
                        "Tile row " + y + " width does not match map width");
            }
            if (state.roads()[y] == null || state.roads()[y].length != state.width()) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has incomplete road data.",
                        "Road row " + y + " width does not match map width");
            }
            for (int x = 0; x < state.width(); x++) {
                if (state.tiles()[y][x] == null || state.tiles()[y][x].tileType() == null) {
                    throw new SaveGameException(
                            SaveStatus.INVALID,
                            "This save has incomplete map terrain data.",
                            "Tile at " + x + "," + y + " is missing");
                }
            }
        }
        if (state.stops() == null
                || state.garages() == null
                || state.cities() == null
                || state.facilities() == null
                || state.routes() == null) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save is missing required world objects.",
                    "One or more world object lists are null");
        }
        Set<String> savedStopIds = validateStops(state.stops(), "stop", state.width(), state.height(), true);
        validateRoutes(state.routes(), savedStopIds, state.width(), state.height());
        validateGaragesAndVehicles(state.garages(), state.routes());
        validateCities(state.cities());
        validateFacilities(state.facilities());
        if (!SUPPORTED_SPEEDS.contains(state.simulationSpeedMultiplier())) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "This save has an invalid simulation speed.",
                    "speedMultiplier=" + state.simulationSpeedMultiplier());
        }
    }

    private static Set<String> validateStops(
            Iterable<MainApp.StopState> stops,
            String context,
            int mapWidth,
            int mapHeight,
            boolean rejectDuplicateIds) throws SaveGameException {
        Set<String> ids = new java.util.HashSet<>();
        for (MainApp.StopState stop : stops) {
            if (stop == null || stop.id() == null || stop.id().isBlank()) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has an invalid " + context + " reference.",
                        "Stop id is missing");
            }
            if (stop.name() == null || stop.name().isBlank() || stop.type() == null) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has incomplete " + context + " data.",
                        "stopId=" + stop.id());
            }
            if (rejectDuplicateIds && !ids.add(stop.id())) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has duplicate stop identifiers.",
                        "stopId=" + stop.id());
            }
            if (!Double.isFinite(stop.positionX()) || !Double.isFinite(stop.positionY())) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has invalid " + context + " coordinates.",
                        "stopId=" + stop.id() + ", x=" + stop.positionX() + ", y=" + stop.positionY());
            }
            int tileX = (int) Math.floor(stop.positionX());
            int tileY = (int) Math.floor(stop.positionY());
            if (tileX < 0 || tileX >= mapWidth || tileY < 0 || tileY >= mapHeight) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has a " + context + " outside the map.",
                        "stopId=" + stop.id() + ", x=" + stop.positionX() + ", y=" + stop.positionY());
            }
        }
        return ids;
    }

    private static void validateRoutes(
            Iterable<MainApp.RouteState> routes,
            Set<String> savedStopIds,
            int mapWidth,
            int mapHeight) throws SaveGameException {
        for (MainApp.RouteState route : routes) {
            if (route == null || route.id() == null || route.id().isBlank()) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has an invalid route reference.",
                        "Route id is missing");
            }
            if (route.name() == null || route.name().isBlank() || route.stops() == null) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has incomplete route data.",
                        "routeId=" + route.id());
            }
            validateStops(route.stops(), "route stop", mapWidth, mapHeight, false);
            for (MainApp.StopState stop : route.stops()) {
                if (!savedStopIds.contains(stop.id())) {
                    throw new SaveGameException(
                            SaveStatus.INVALID,
                            "This save has a route referencing a missing stop.",
                            "routeId=" + route.id() + ", stopId=" + stop.id());
                }
            }
        }
    }

    private static void validateGaragesAndVehicles(
            Iterable<MainApp.GarageState> garages,
            Iterable<MainApp.RouteState> routes) throws SaveGameException {
        Set<String> routeIds = routeIds(routes);
        for (MainApp.GarageState garage : garages) {
            if (garage == null || garage.name() == null || garage.name().isBlank() || garage.vehicles() == null) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has incomplete garage data.",
                        "Garage or vehicle list is missing");
            }
            for (MainApp.VehicleState vehicle : garage.vehicles()) {
                if (vehicle == null || vehicle.id() == null || vehicle.id().isBlank() || vehicle.type() == null) {
                    throw new SaveGameException(
                            SaveStatus.INVALID,
                            "This save has incomplete vehicle data.",
                            "Vehicle id or type is missing");
                }
                if (vehicle.status() == null) {
                    throw new SaveGameException(
                            SaveStatus.INVALID,
                            "This save has incomplete vehicle data.",
                            "Vehicle status is missing for " + vehicle.id());
                }
                if (vehicle.assignedRouteId() != null && !routeIds.contains(vehicle.assignedRouteId())) {
                    throw new SaveGameException(
                            SaveStatus.INVALID,
                            "This save has a vehicle assigned to a missing route.",
                            "vehicleId=" + vehicle.id() + ", routeId=" + vehicle.assignedRouteId());
                }
            }
        }
    }

    private static Set<String> routeIds(Iterable<MainApp.RouteState> routes) {
        Set<String> ids = new java.util.HashSet<>();
        for (MainApp.RouteState route : routes) {
            if (route != null && route.id() != null) {
                ids.add(route.id());
            }
        }
        return ids;
    }

    private static void validateCities(Iterable<MainApp.CityState> cities) throws SaveGameException {
        for (MainApp.CityState city : cities) {
            if (city == null || city.name() == null || city.name().isBlank()
                    || city.demandProfile() == null
                    || city.maxDemandProfile() == null
                    || city.demandIncreaseRatePerSecond() == null) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has incomplete city data.",
                        "City demand data is missing");
            }
        }
    }

    private static void validateFacilities(Iterable<MainApp.FacilityState> facilities) throws SaveGameException {
        for (MainApp.FacilityState facility : facilities) {
            if (facility == null || facility.name() == null || facility.name().isBlank()
                    || facility.producedGoods() == null
                    || facility.consumedGoods() == null
                    || facility.storedGoods() == null
                    || facility.consumedGoodsInventory() == null
                    || facility.productionRatePerSecond() == null
                    || facility.consumptionRatePerSecond() == null
                    || facility.totalConsumedGoods() == null) {
                throw new SaveGameException(
                        SaveStatus.INVALID,
                        "This save has incomplete facility data.",
                        "Facility goods data is missing");
            }
        }
    }
}
