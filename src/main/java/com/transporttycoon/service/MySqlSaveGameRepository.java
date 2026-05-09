package com.transporttycoon.service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.transporttycoon.MainApp;
import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.road.BridgeType;
import com.transporttycoon.model.route.StopType;
import com.transporttycoon.model.tile.TileType;
import com.transporttycoon.model.vehicle.VehicleStatus;
import com.transporttycoon.model.vehicle.VehicleType;
import com.transporttycoon.service.SaveGamePersistence.SaveEntry;
import com.transporttycoon.service.SaveGamePersistence.SaveGameException;
import com.transporttycoon.service.SaveGamePersistence.SaveStatus;

/**
 * MySQL/JDBC implementation of saved-game storage.
 */
public class MySqlSaveGameRepository implements SaveGameRepository {
    private static final String CONNECTION_ERROR =
            "Database connection failed. Please check MySQL is running and database settings are correct.";

    private final ConnectionProvider connectionProvider;

    public MySqlSaveGameRepository(DatabaseConfig config) {
        this(() -> DriverManager.getConnection(config.url(), config.user(), config.password()));
    }

    public MySqlSaveGameRepository(ConnectionProvider connectionProvider) {
        if (connectionProvider == null) {
            throw new IllegalArgumentException("Connection provider cannot be null");
        }
        this.connectionProvider = connectionProvider;
    }

    public static MySqlSaveGameRepository fromEnvironment() {
        return new MySqlSaveGameRepository(DatabaseConfig.fromEnvironment());
    }

    @Override
    public List<SaveEntry> listSaves() throws SaveGameException {
        try (Connection connection = connectionProvider.getConnection()) {
            initializeSchema(connection);
            List<SaveEntry> saves = new ArrayList<>();
            String sql = """
                    SELECT sg.id, sg.save_name, sg.updated_at, sg.format_version, sg.map_width, sg.map_height,
                           ps.save_game_id AS has_player_state,
                           ss.save_game_id AS has_simulation_state,
                           COUNT(mt.save_game_id) AS tile_count
                    FROM save_games sg
                    LEFT JOIN player_state ps ON ps.save_game_id = sg.id
                    LEFT JOIN simulation_state ss ON ss.save_game_id = sg.id
                    LEFT JOIN map_tiles mt ON mt.save_game_id = sg.id
                    GROUP BY sg.id, sg.save_name, sg.updated_at, sg.format_version, sg.map_width, sg.map_height,
                             ps.save_game_id, ss.save_game_id
                    ORDER BY sg.updated_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    saves.add(toSaveEntry(resultSet));
                }
            }
            return saves;
        } catch (SQLException e) {
            throw databaseException(e);
        }
    }

    @Override
    public SaveEntry save(String saveName, MainApp.SavedGameState state) throws SaveGameException {
        if (saveName == null || saveName.trim().isEmpty()) {
            throw new SaveGameException(SaveStatus.INVALID, "Save name cannot be empty.");
        }
        SaveGameStateValidator.validate(state);
        String normalizedName = saveName.trim();

        try (Connection connection = connectionProvider.getConnection()) {
            initializeSchema(connection);
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                deleteSaveByName(connection, normalizedName);
                long saveId = insertSaveGame(connection, normalizedName, state);
                insertPlayerState(connection, saveId, state);
                insertSimulationState(connection, saveId, state);
                insertMapTiles(connection, saveId, state);
                insertRoads(connection, saveId, state);
                insertCities(connection, saveId, state);
                insertFacilities(connection, saveId, state);
                insertStops(connection, saveId, state);
                insertRoutes(connection, saveId, state);
                insertGaragesAndVehicles(connection, saveId, state);
                connection.commit();
                connection.setAutoCommit(originalAutoCommit);
                return findSaveEntryById(connection, saveId);
            } catch (SQLException | RuntimeException e) {
                rollbackQuietly(connection);
                connection.setAutoCommit(originalAutoCommit);
                throw e;
            }
        } catch (SaveGameException e) {
            throw e;
        } catch (SQLException e) {
            throw databaseException(e);
        } catch (RuntimeException e) {
            throw new SaveGameException(
                    SaveStatus.INVALID,
                    "Could not save game data.",
                    e.getClass().getSimpleName() + ": " + e.getMessage(),
                    e);
        }
    }

    @Override
    public MainApp.SavedGameState load(String saveId) throws SaveGameException {
        long id = parseSaveId(saveId);
        try (Connection connection = connectionProvider.getConnection()) {
            initializeSchema(connection);
            SaveMetadata metadata = loadMetadata(connection, id);
            if (metadata.formatVersion() != SaveGamePersistence.FORMAT_VERSION) {
                throw new SaveGameException(
                        SaveStatus.INCOMPATIBLE,
                        "This save was created with an unsupported save format version: "
                                + metadata.formatVersion() + ".",
                        "Supported format version is " + SaveGamePersistence.FORMAT_VERSION);
            }

            MainApp.SavedGameState state = new MainApp.SavedGameState(
                    metadata.width(),
                    metadata.height(),
                    loadTiles(connection, id, metadata.width(), metadata.height()),
                    loadRoads(connection, id, metadata.width(), metadata.height()),
                    loadStops(connection, id),
                    loadGarages(connection, id),
                    loadCities(connection, id),
                    loadFacilities(connection, id),
                    loadRoutes(connection, id),
                    loadPlayerMoney(connection, id),
                    loadSimulationRunning(connection, id),
                    loadSimulationSpeed(connection, id));
            SaveGameStateValidator.validate(state);
            return state;
        } catch (SaveGameException e) {
            throw e;
        } catch (SQLException e) {
            throw databaseException(e);
        } catch (RuntimeException e) {
            throw new SaveGameException(
                    SaveStatus.CORRUPTED,
                    "Failed to restore save from database.",
                    e.getClass().getSimpleName() + ": " + e.getMessage(),
                    e);
        }
    }

    void initializeSchema(Connection connection) throws SQLException {
        for (String statement : schemaStatements()) {
            try (Statement sql = connection.createStatement()) {
                sql.execute(statement);
            }
        }
    }

    private SaveEntry toSaveEntry(ResultSet resultSet) throws SQLException {
        long id = resultSet.getLong("id");
        int version = resultSet.getInt("format_version");
        int width = resultSet.getInt("map_width");
        int height = resultSet.getInt("map_height");
        boolean hasPlayerState = resultSet.getObject("has_player_state") != null;
        boolean hasSimulationState = resultSet.getObject("has_simulation_state") != null;
        long tileCount = resultSet.getLong("tile_count");
        Instant updatedAt = toInstant(resultSet.getTimestamp("updated_at"));

        if (version != SaveGamePersistence.FORMAT_VERSION) {
            return new SaveEntry(
                    String.valueOf(id),
                    resultSet.getString("save_name"),
                    updatedAt,
                    SaveStatus.INCOMPATIBLE,
                    "Unsupported save format version: " + version + ".",
                    "Supported format version is " + SaveGamePersistence.FORMAT_VERSION);
        }
        if (!hasPlayerState || !hasSimulationState || tileCount != (long) width * height) {
            return new SaveEntry(
                    String.valueOf(id),
                    resultSet.getString("save_name"),
                    updatedAt,
                    SaveStatus.INVALID,
                    "This save is incomplete and cannot be loaded.",
                    "playerState=" + hasPlayerState + ", simulationState=" + hasSimulationState
                            + ", tileCount=" + tileCount + ", expectedTiles=" + ((long) width * height));
        }
        return new SaveEntry(String.valueOf(id), resultSet.getString("save_name"), updatedAt, SaveStatus.VALID, "", "");
    }

    private SaveEntry findSaveEntryById(Connection connection, long saveId) throws SQLException, SaveGameException {
        String sql = """
                SELECT sg.id, sg.save_name, sg.updated_at, sg.format_version, sg.map_width, sg.map_height,
                       ps.save_game_id AS has_player_state,
                       ss.save_game_id AS has_simulation_state,
                       COUNT(mt.save_game_id) AS tile_count
                FROM save_games sg
                LEFT JOIN player_state ps ON ps.save_game_id = sg.id
                LEFT JOIN simulation_state ss ON ss.save_game_id = sg.id
                LEFT JOIN map_tiles mt ON mt.save_game_id = sg.id
                WHERE sg.id = ?
                GROUP BY sg.id, sg.save_name, sg.updated_at, sg.format_version, sg.map_width, sg.map_height,
                         ps.save_game_id, ss.save_game_id
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saveId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return toSaveEntry(resultSet);
                }
            }
        }
        throw new SaveGameException(SaveStatus.MISSING, "Save file does not exist: " + saveId);
    }

    private void deleteSaveByName(Connection connection, String saveName) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM save_games WHERE save_name = ?")) {
            statement.setString(1, saveName);
            statement.executeUpdate();
        }
    }

    private long insertSaveGame(Connection connection, String saveName, MainApp.SavedGameState state) throws SQLException {
        String sql = """
                INSERT INTO save_games (save_name, format_version, map_width, map_height)
                VALUES (?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, saveName);
            statement.setInt(2, SaveGamePersistence.FORMAT_VERSION);
            statement.setInt(3, state.width());
            statement.setInt(4, state.height());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("Save game insert did not return an id.");
    }

    private void insertPlayerState(Connection connection, long saveId, MainApp.SavedGameState state) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO player_state (save_game_id, money) VALUES (?, ?)")) {
            statement.setLong(1, saveId);
            statement.setDouble(2, state.playerMoney());
            statement.executeUpdate();
        }
    }

    private void insertSimulationState(Connection connection, long saveId, MainApp.SavedGameState state) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO simulation_state (save_game_id, running, speed_multiplier) VALUES (?, ?, ?)")) {
            statement.setLong(1, saveId);
            statement.setBoolean(2, state.simulationRunning());
            statement.setInt(3, state.simulationSpeedMultiplier());
            statement.executeUpdate();
        }
    }

    private void insertMapTiles(Connection connection, long saveId, MainApp.SavedGameState state) throws SQLException {
        String sql = """
                INSERT INTO map_tiles (save_game_id, x, y, terrain_type, water_river, bridge_type,
                                       bridge_span_length, bridge_original_water_river)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int y = 0; y < state.height(); y++) {
                for (int x = 0; x < state.width(); x++) {
                    MainApp.TileState tile = state.tiles()[y][x];
                    statement.setLong(1, saveId);
                    statement.setInt(2, x);
                    statement.setInt(3, y);
                    statement.setString(4, enumName(tile.tileType()));
                    statement.setBoolean(5, tile.waterRiver());
                    setNullableString(statement, 6, enumName(tile.bridgeType()));
                    statement.setInt(7, tile.bridgeSpanLength());
                    statement.setBoolean(8, tile.bridgeOriginalWaterRiver());
                    statement.addBatch();
                }
            }
            statement.executeBatch();
        }
    }

    private void insertRoads(Connection connection, long saveId, MainApp.SavedGameState state) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO roads (save_game_id, x, y, road_type) VALUES (?, ?, ?, ?)")) {
            for (int y = 0; y < state.height(); y++) {
                for (int x = 0; x < state.width(); x++) {
                    if (!state.roads()[y][x]) {
                        continue;
                    }
                    statement.setLong(1, saveId);
                    statement.setInt(2, x);
                    statement.setInt(3, y);
                    statement.setString(4, state.tiles()[y][x].tileType() == TileType.BRIDGE ? "BRIDGE" : "ROAD");
                    statement.addBatch();
                }
            }
            statement.executeBatch();
        }
    }

    private void insertCities(Connection connection, long saveId, MainApp.SavedGameState state) throws SQLException {
        String citySql = """
                INSERT INTO cities (save_game_id, city_index, name, x, y, width, height)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        String demandSql = """
                INSERT INTO city_demands (save_game_id, city_index, goods_type, demand, max_demand, increase_rate)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement cityStatement = connection.prepareStatement(citySql);
             PreparedStatement demandStatement = connection.prepareStatement(demandSql)) {
            for (int i = 0; i < state.cities().size(); i++) {
                MainApp.CityState city = state.cities().get(i);
                cityStatement.setLong(1, saveId);
                cityStatement.setInt(2, i);
                cityStatement.setString(3, city.name());
                cityStatement.setInt(4, city.startX());
                cityStatement.setInt(5, city.startY());
                cityStatement.setInt(6, city.width());
                cityStatement.setInt(7, city.height());
                cityStatement.addBatch();

                for (GoodsType goodsType : unionGoods(city.demandProfile(), city.maxDemandProfile(), city.demandIncreaseRatePerSecond())) {
                    demandStatement.setLong(1, saveId);
                    demandStatement.setInt(2, i);
                    demandStatement.setString(3, goodsType.name());
                    demandStatement.setInt(4, intValue(city.demandProfile(), goodsType));
                    demandStatement.setInt(5, intValue(city.maxDemandProfile(), goodsType));
                    demandStatement.setDouble(6, doubleValue(city.demandIncreaseRatePerSecond(), goodsType));
                    demandStatement.addBatch();
                }
            }
            cityStatement.executeBatch();
            demandStatement.executeBatch();
        }
    }

    private void insertFacilities(Connection connection, long saveId, MainApp.SavedGameState state) throws SQLException {
        String facilitySql = """
                INSERT INTO facilities (save_game_id, facility_index, name, x, y, width, height)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        String goodsSql = """
                INSERT INTO facility_goods (save_game_id, facility_index, goods_type, produced, consumed,
                                            stored_amount, consumed_inventory, production_rate,
                                            consumption_rate, total_consumed)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement facilityStatement = connection.prepareStatement(facilitySql);
             PreparedStatement goodsStatement = connection.prepareStatement(goodsSql)) {
            for (int i = 0; i < state.facilities().size(); i++) {
                MainApp.FacilityState facility = state.facilities().get(i);
                facilityStatement.setLong(1, saveId);
                facilityStatement.setInt(2, i);
                facilityStatement.setString(3, facility.name());
                facilityStatement.setInt(4, facility.startX());
                facilityStatement.setInt(5, facility.startY());
                facilityStatement.setInt(6, facility.width());
                facilityStatement.setInt(7, facility.height());
                facilityStatement.addBatch();

                for (GoodsType goodsType : facilityGoodsTypes(facility)) {
                    goodsStatement.setLong(1, saveId);
                    goodsStatement.setInt(2, i);
                    goodsStatement.setString(3, goodsType.name());
                    goodsStatement.setBoolean(4, facility.producedGoods().contains(goodsType));
                    goodsStatement.setBoolean(5, facility.consumedGoods().contains(goodsType));
                    goodsStatement.setInt(6, intValue(facility.storedGoods(), goodsType));
                    goodsStatement.setInt(7, intValue(facility.consumedGoodsInventory(), goodsType));
                    goodsStatement.setDouble(8, doubleValue(facility.productionRatePerSecond(), goodsType));
                    goodsStatement.setDouble(9, doubleValue(facility.consumptionRatePerSecond(), goodsType));
                    goodsStatement.setInt(10, intValue(facility.totalConsumedGoods(), goodsType));
                    goodsStatement.addBatch();
                }
            }
            facilityStatement.executeBatch();
            goodsStatement.executeBatch();
        }
    }

    private void insertStops(Connection connection, long saveId, MainApp.SavedGameState state) throws SQLException {
        String sql = "INSERT INTO stops (save_game_id, stop_id, name, position_x, position_y, stop_type) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (MainApp.StopState stop : state.stops()) {
                statement.setLong(1, saveId);
                statement.setString(2, stop.id());
                statement.setString(3, stop.name());
                statement.setDouble(4, stop.positionX());
                statement.setDouble(5, stop.positionY());
                statement.setString(6, enumName(stop.type()));
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void insertRoutes(Connection connection, long saveId, MainApp.SavedGameState state) throws SQLException {
        String routeSql = "INSERT INTO routes (save_game_id, route_id, name, circular) VALUES (?, ?, ?, ?)";
        String stopSql = """
                INSERT INTO route_stops (save_game_id, route_id, stop_id, stop_order, stop_name,
                                         position_x, position_y, stop_type)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement routeStatement = connection.prepareStatement(routeSql);
             PreparedStatement stopStatement = connection.prepareStatement(stopSql)) {
            for (MainApp.RouteState route : state.routes()) {
                routeStatement.setLong(1, saveId);
                routeStatement.setString(2, route.id());
                routeStatement.setString(3, route.name());
                routeStatement.setBoolean(4, route.isCircular());
                routeStatement.addBatch();

                for (int i = 0; i < route.stops().size(); i++) {
                    MainApp.StopState stop = route.stops().get(i);
                    stopStatement.setLong(1, saveId);
                    stopStatement.setString(2, route.id());
                    stopStatement.setString(3, stop.id());
                    stopStatement.setInt(4, i);
                    stopStatement.setString(5, stop.name());
                    stopStatement.setDouble(6, stop.positionX());
                    stopStatement.setDouble(7, stop.positionY());
                    stopStatement.setString(8, enumName(stop.type()));
                    stopStatement.addBatch();
                }
            }
            routeStatement.executeBatch();
            stopStatement.executeBatch();
        }
    }

    private void insertGaragesAndVehicles(Connection connection, long saveId, MainApp.SavedGameState state) throws SQLException {
        String garageSql = "INSERT INTO garages (save_game_id, garage_index, name, x, y, capacity) VALUES (?, ?, ?, ?, ?, ?)";
        String vehicleSql = """
                INSERT INTO vehicles (save_game_id, garage_index, vehicle_id, vehicle_type, position_x, position_y,
                                      status, current_load, cargo_type, assigned_route_id, vehicle_stop_index,
                                      dwell_time_remaining, route_direction, home_garage_x, home_garage_y,
                                      returning_to_garage)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement garageStatement = connection.prepareStatement(garageSql);
             PreparedStatement vehicleStatement = connection.prepareStatement(vehicleSql)) {
            for (int garageIndex = 0; garageIndex < state.garages().size(); garageIndex++) {
                MainApp.GarageState garage = state.garages().get(garageIndex);
                garageStatement.setLong(1, saveId);
                garageStatement.setInt(2, garageIndex);
                garageStatement.setString(3, garage.name());
                garageStatement.setInt(4, garage.x());
                garageStatement.setInt(5, garage.y());
                garageStatement.setInt(6, garage.capacity());
                garageStatement.addBatch();

                for (MainApp.VehicleState vehicle : garage.vehicles()) {
                    vehicleStatement.setLong(1, saveId);
                    vehicleStatement.setInt(2, garageIndex);
                    vehicleStatement.setString(3, vehicle.id());
                    vehicleStatement.setString(4, enumName(vehicle.type()));
                    vehicleStatement.setDouble(5, vehicle.positionX());
                    vehicleStatement.setDouble(6, vehicle.positionY());
                    vehicleStatement.setString(7, enumName(vehicle.status()));
                    vehicleStatement.setInt(8, vehicle.currentLoad());
                    setNullableString(vehicleStatement, 9, enumName(vehicle.cargoType()));
                    setNullableString(vehicleStatement, 10, vehicle.assignedRouteId());
                    vehicleStatement.setInt(11, vehicle.vehicleStopIndex());
                    vehicleStatement.setDouble(12, vehicle.dwellTimeRemaining());
                    vehicleStatement.setInt(13, vehicle.routeDirection());
                    vehicleStatement.setDouble(14, vehicle.homeGarageX());
                    vehicleStatement.setDouble(15, vehicle.homeGarageY());
                    vehicleStatement.setBoolean(16, vehicle.returningToGarage());
                    vehicleStatement.addBatch();
                }
            }
            garageStatement.executeBatch();
            vehicleStatement.executeBatch();
        }
    }

    private SaveMetadata loadMetadata(Connection connection, long saveId) throws SQLException, SaveGameException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, format_version, map_width, map_height FROM save_games WHERE id = ?")) {
            statement.setLong(1, saveId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return new SaveMetadata(
                            resultSet.getLong("id"),
                            resultSet.getInt("format_version"),
                            resultSet.getInt("map_width"),
                            resultSet.getInt("map_height"));
                }
            }
        }
        throw new SaveGameException(SaveStatus.MISSING, "Save does not exist: " + saveId);
    }

    private MainApp.TileState[][] loadTiles(Connection connection, long saveId, int width, int height)
            throws SQLException, SaveGameException {
        MainApp.TileState[][] tiles = new MainApp.TileState[height][width];
        String sql = """
                SELECT x, y, terrain_type, water_river, bridge_type, bridge_span_length, bridge_original_water_river
                FROM map_tiles
                WHERE save_game_id = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saveId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    int x = resultSet.getInt("x");
                    int y = resultSet.getInt("y");
                    if (x < 0 || x >= width || y < 0 || y >= height) {
                        throw new SaveGameException(SaveStatus.INVALID, "This save has map tiles outside the map bounds.");
                    }
                    tiles[y][x] = new MainApp.TileState(
                            parseEnum(TileType.class, resultSet.getString("terrain_type"), TileType.PLAIN),
                            resultSet.getBoolean("water_river"),
                            parseNullableEnum(BridgeType.class, resultSet.getString("bridge_type")),
                            resultSet.getInt("bridge_span_length"),
                            resultSet.getBoolean("bridge_original_water_river"));
                }
            }
        }
        return tiles;
    }

    private boolean[][] loadRoads(Connection connection, long saveId, int width, int height) throws SQLException {
        boolean[][] roads = new boolean[height][width];
        try (PreparedStatement statement = connection.prepareStatement("SELECT x, y FROM roads WHERE save_game_id = ?")) {
            statement.setLong(1, saveId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    int x = resultSet.getInt("x");
                    int y = resultSet.getInt("y");
                    if (x >= 0 && x < width && y >= 0 && y < height) {
                        roads[y][x] = true;
                    }
                }
            }
        }
        return roads;
    }

    private List<MainApp.StopState> loadStops(Connection connection, long saveId) throws SQLException {
        List<MainApp.StopState> stops = new ArrayList<>();
        String sql = "SELECT stop_id, name, position_x, position_y, stop_type FROM stops WHERE save_game_id = ? ORDER BY stop_id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saveId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    stops.add(readStopState(resultSet, "stop_id", "name", "position_x", "position_y", "stop_type"));
                }
            }
        }
        return stops;
    }

    private List<MainApp.RouteState> loadRoutes(Connection connection, long saveId) throws SQLException {
        List<MainApp.RouteState> routes = new ArrayList<>();
        String routeSql = "SELECT route_id, name, circular FROM routes WHERE save_game_id = ? ORDER BY route_id";
        try (PreparedStatement routeStatement = connection.prepareStatement(routeSql)) {
            routeStatement.setLong(1, saveId);
            try (ResultSet routesResult = routeStatement.executeQuery()) {
                while (routesResult.next()) {
                    String routeId = routesResult.getString("route_id");
                    routes.add(new MainApp.RouteState(
                            routeId,
                            routesResult.getString("name"),
                            routesResult.getBoolean("circular"),
                            loadRouteStops(connection, saveId, routeId)));
                }
            }
        }
        return routes;
    }

    private List<MainApp.StopState> loadRouteStops(Connection connection, long saveId, String routeId) throws SQLException {
        List<MainApp.StopState> stops = new ArrayList<>();
        String sql = """
                SELECT stop_id, stop_name, position_x, position_y, stop_type
                FROM route_stops
                WHERE save_game_id = ? AND route_id = ?
                ORDER BY stop_order
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saveId);
            statement.setString(2, routeId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    stops.add(readStopState(resultSet, "stop_id", "stop_name", "position_x", "position_y", "stop_type"));
                }
            }
        }
        return stops;
    }

    private List<MainApp.GarageState> loadGarages(Connection connection, long saveId) throws SQLException {
        List<MainApp.GarageState> garages = new ArrayList<>();
        String sql = "SELECT garage_index, name, x, y, capacity FROM garages WHERE save_game_id = ? ORDER BY garage_index";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saveId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    int garageIndex = resultSet.getInt("garage_index");
                    garages.add(new MainApp.GarageState(
                            resultSet.getString("name"),
                            resultSet.getInt("x"),
                            resultSet.getInt("y"),
                            resultSet.getInt("capacity"),
                            loadVehicles(connection, saveId, garageIndex)));
                }
            }
        }
        return garages;
    }

    private List<MainApp.VehicleState> loadVehicles(Connection connection, long saveId, int garageIndex) throws SQLException {
        List<MainApp.VehicleState> vehicles = new ArrayList<>();
        String sql = """
                SELECT vehicle_id, vehicle_type, position_x, position_y, status, current_load, cargo_type,
                       assigned_route_id, vehicle_stop_index, dwell_time_remaining, route_direction,
                       home_garage_x, home_garage_y, returning_to_garage
                FROM vehicles
                WHERE save_game_id = ? AND garage_index = ?
                ORDER BY vehicle_id
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saveId);
            statement.setInt(2, garageIndex);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    vehicles.add(new MainApp.VehicleState(
                            resultSet.getString("vehicle_id"),
                            parseEnum(VehicleType.class, resultSet.getString("vehicle_type"), VehicleType.TRUCK),
                            resultSet.getDouble("position_x"),
                            resultSet.getDouble("position_y"),
                            parseEnum(VehicleStatus.class, resultSet.getString("status"), VehicleStatus.IDLE),
                            resultSet.getInt("current_load"),
                            parseNullableEnum(GoodsType.class, resultSet.getString("cargo_type")),
                            resultSet.getString("assigned_route_id"),
                            resultSet.getInt("vehicle_stop_index"),
                            resultSet.getDouble("dwell_time_remaining"),
                            resultSet.getInt("route_direction"),
                            resultSet.getDouble("home_garage_x"),
                            resultSet.getDouble("home_garage_y"),
                            resultSet.getBoolean("returning_to_garage")));
                }
            }
        }
        return vehicles;
    }

    private List<MainApp.CityState> loadCities(Connection connection, long saveId) throws SQLException {
        List<MainApp.CityState> cities = new ArrayList<>();
        String sql = "SELECT city_index, name, x, y, width, height FROM cities WHERE save_game_id = ? ORDER BY city_index";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saveId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    int cityIndex = resultSet.getInt("city_index");
                    CityDemandMaps demands = loadCityDemands(connection, saveId, cityIndex);
                    cities.add(new MainApp.CityState(
                            resultSet.getInt("x"),
                            resultSet.getInt("y"),
                            resultSet.getInt("width"),
                            resultSet.getInt("height"),
                            resultSet.getString("name"),
                            demands.demand(),
                            demands.maxDemand(),
                            demands.increaseRates()));
                }
            }
        }
        return cities;
    }

    private CityDemandMaps loadCityDemands(Connection connection, long saveId, int cityIndex) throws SQLException {
        Map<GoodsType, Integer> demand = new EnumMap<>(GoodsType.class);
        Map<GoodsType, Integer> maxDemand = new EnumMap<>(GoodsType.class);
        Map<GoodsType, Double> increaseRates = new EnumMap<>(GoodsType.class);
        String sql = "SELECT goods_type, demand, max_demand, increase_rate FROM city_demands WHERE save_game_id = ? AND city_index = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saveId);
            statement.setInt(2, cityIndex);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    GoodsType goodsType = parseEnum(GoodsType.class, resultSet.getString("goods_type"), GoodsType.PASSENGERS);
                    demand.put(goodsType, resultSet.getInt("demand"));
                    maxDemand.put(goodsType, resultSet.getInt("max_demand"));
                    increaseRates.put(goodsType, resultSet.getDouble("increase_rate"));
                }
            }
        }
        return new CityDemandMaps(Map.copyOf(demand), Map.copyOf(maxDemand), Map.copyOf(increaseRates));
    }

    private List<MainApp.FacilityState> loadFacilities(Connection connection, long saveId) throws SQLException {
        List<MainApp.FacilityState> facilities = new ArrayList<>();
        String sql = "SELECT facility_index, name, x, y, width, height FROM facilities WHERE save_game_id = ? ORDER BY facility_index";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saveId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    int facilityIndex = resultSet.getInt("facility_index");
                    FacilityGoodsMaps goods = loadFacilityGoods(connection, saveId, facilityIndex);
                    facilities.add(new MainApp.FacilityState(
                            resultSet.getInt("x"),
                            resultSet.getInt("y"),
                            resultSet.getInt("width"),
                            resultSet.getInt("height"),
                            resultSet.getString("name"),
                            goods.producedGoods(),
                            goods.consumedGoods(),
                            goods.storedGoods(),
                            goods.consumedInventory(),
                            goods.productionRates(),
                            goods.consumptionRates(),
                            goods.totalConsumed()));
                }
            }
        }
        return facilities;
    }

    private FacilityGoodsMaps loadFacilityGoods(Connection connection, long saveId, int facilityIndex) throws SQLException {
        Set<GoodsType> producedGoods = new HashSet<>();
        Set<GoodsType> consumedGoods = new HashSet<>();
        Map<GoodsType, Integer> storedGoods = new EnumMap<>(GoodsType.class);
        Map<GoodsType, Integer> consumedInventory = new EnumMap<>(GoodsType.class);
        Map<GoodsType, Double> productionRates = new EnumMap<>(GoodsType.class);
        Map<GoodsType, Double> consumptionRates = new EnumMap<>(GoodsType.class);
        Map<GoodsType, Integer> totalConsumed = new EnumMap<>(GoodsType.class);

        String sql = """
                SELECT goods_type, produced, consumed, stored_amount, consumed_inventory,
                       production_rate, consumption_rate, total_consumed
                FROM facility_goods
                WHERE save_game_id = ? AND facility_index = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saveId);
            statement.setInt(2, facilityIndex);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    GoodsType goodsType = parseEnum(GoodsType.class, resultSet.getString("goods_type"), GoodsType.PASSENGERS);
                    if (resultSet.getBoolean("produced")) {
                        producedGoods.add(goodsType);
                    }
                    if (resultSet.getBoolean("consumed")) {
                        consumedGoods.add(goodsType);
                    }
                    storedGoods.put(goodsType, resultSet.getInt("stored_amount"));
                    consumedInventory.put(goodsType, resultSet.getInt("consumed_inventory"));
                    productionRates.put(goodsType, resultSet.getDouble("production_rate"));
                    consumptionRates.put(goodsType, resultSet.getDouble("consumption_rate"));
                    totalConsumed.put(goodsType, resultSet.getInt("total_consumed"));
                }
            }
        }
        return new FacilityGoodsMaps(
                Set.copyOf(producedGoods),
                Set.copyOf(consumedGoods),
                Map.copyOf(storedGoods),
                Map.copyOf(consumedInventory),
                Map.copyOf(productionRates),
                Map.copyOf(consumptionRates),
                Map.copyOf(totalConsumed));
    }

    private double loadPlayerMoney(Connection connection, long saveId) throws SQLException, SaveGameException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT money FROM player_state WHERE save_game_id = ?")) {
            statement.setLong(1, saveId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getDouble("money");
                }
            }
        }
        throw new SaveGameException(SaveStatus.INVALID, "This save is missing player state.");
    }

    private boolean loadSimulationRunning(Connection connection, long saveId) throws SQLException, SaveGameException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT running FROM simulation_state WHERE save_game_id = ?")) {
            statement.setLong(1, saveId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getBoolean("running");
                }
            }
        }
        throw new SaveGameException(SaveStatus.INVALID, "This save is missing simulation state.");
    }

    private int loadSimulationSpeed(Connection connection, long saveId) throws SQLException, SaveGameException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT speed_multiplier FROM simulation_state WHERE save_game_id = ?")) {
            statement.setLong(1, saveId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt("speed_multiplier");
                }
            }
        }
        throw new SaveGameException(SaveStatus.INVALID, "This save is missing simulation state.");
    }

    private MainApp.StopState readStopState(
            ResultSet resultSet,
            String idColumn,
            String nameColumn,
            String xColumn,
            String yColumn,
            String typeColumn) throws SQLException {
        return new MainApp.StopState(
                resultSet.getString(idColumn),
                resultSet.getString(nameColumn),
                resultSet.getDouble(xColumn),
                resultSet.getDouble(yColumn),
                parseEnum(StopType.class, resultSet.getString(typeColumn), StopType.NEUTRAL));
    }

    private void setNullableString(PreparedStatement statement, int index, String value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }

    private String enumName(Enum<?> value) {
        return value != null ? value.name() : null;
    }

    private <E extends Enum<E>> E parseEnum(Class<E> enumType, String value, E fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return Enum.valueOf(enumType, value);
    }

    private <E extends Enum<E>> E parseNullableEnum(Class<E> enumType, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Enum.valueOf(enumType, value);
    }

    private Set<GoodsType> unionGoods(Map<GoodsType, ?> first, Map<GoodsType, ?> second, Map<GoodsType, ?> third) {
        Set<GoodsType> goods = new HashSet<>();
        if (first != null) {
            goods.addAll(first.keySet());
        }
        if (second != null) {
            goods.addAll(second.keySet());
        }
        if (third != null) {
            goods.addAll(third.keySet());
        }
        return goods;
    }

    private Set<GoodsType> facilityGoodsTypes(MainApp.FacilityState facility) {
        Set<GoodsType> goods = new HashSet<>();
        goods.addAll(facility.producedGoods());
        goods.addAll(facility.consumedGoods());
        goods.addAll(unionGoods(facility.storedGoods(), facility.consumedGoodsInventory(), facility.totalConsumedGoods()));
        goods.addAll(unionGoods(facility.productionRatePerSecond(), facility.consumptionRatePerSecond(), Map.of()));
        return goods;
    }

    private int intValue(Map<GoodsType, Integer> values, GoodsType goodsType) {
        return values != null ? values.getOrDefault(goodsType, 0) : 0;
    }

    private double doubleValue(Map<GoodsType, Double> values, GoodsType goodsType) {
        return values != null ? values.getOrDefault(goodsType, 0.0) : 0.0;
    }

    private long parseSaveId(String saveId) throws SaveGameException {
        try {
            return Long.parseLong(saveId);
        } catch (NumberFormatException e) {
            throw new SaveGameException(SaveStatus.INVALID, "Invalid save id: " + saveId);
        }
    }

    private Instant toInstant(Timestamp timestamp) {
        return timestamp != null ? timestamp.toInstant() : Instant.EPOCH;
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // Preserve the original failure.
        }
    }

    private SaveGameException databaseException(SQLException e) {
        return new SaveGameException(SaveStatus.UNREADABLE, CONNECTION_ERROR, e.getMessage(), e);
    }

    private List<String> schemaStatements() {
        return List.of(
                """
                CREATE TABLE IF NOT EXISTS save_games (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    save_name VARCHAR(120) NOT NULL UNIQUE,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    format_version INT NOT NULL,
                    map_width INT NOT NULL,
                    map_height INT NOT NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS player_state (
                    save_game_id BIGINT PRIMARY KEY,
                    money DOUBLE NOT NULL,
                    CONSTRAINT fk_player_save FOREIGN KEY (save_game_id) REFERENCES save_games(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS simulation_state (
                    save_game_id BIGINT PRIMARY KEY,
                    running BOOLEAN NOT NULL,
                    speed_multiplier INT NOT NULL,
                    CONSTRAINT fk_simulation_save FOREIGN KEY (save_game_id) REFERENCES save_games(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS map_tiles (
                    save_game_id BIGINT NOT NULL,
                    x INT NOT NULL,
                    y INT NOT NULL,
                    terrain_type VARCHAR(32) NOT NULL,
                    water_river BOOLEAN NOT NULL,
                    bridge_type VARCHAR(32),
                    bridge_span_length INT NOT NULL,
                    bridge_original_water_river BOOLEAN NOT NULL,
                    PRIMARY KEY (save_game_id, x, y),
                    CONSTRAINT fk_tile_save FOREIGN KEY (save_game_id) REFERENCES save_games(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS roads (
                    save_game_id BIGINT NOT NULL,
                    x INT NOT NULL,
                    y INT NOT NULL,
                    road_type VARCHAR(32) NOT NULL,
                    PRIMARY KEY (save_game_id, x, y),
                    CONSTRAINT fk_road_save FOREIGN KEY (save_game_id) REFERENCES save_games(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS cities (
                    save_game_id BIGINT NOT NULL,
                    city_index INT NOT NULL,
                    name VARCHAR(160) NOT NULL,
                    x INT NOT NULL,
                    y INT NOT NULL,
                    width INT NOT NULL,
                    height INT NOT NULL,
                    PRIMARY KEY (save_game_id, city_index),
                    CONSTRAINT fk_city_save FOREIGN KEY (save_game_id) REFERENCES save_games(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS city_demands (
                    save_game_id BIGINT NOT NULL,
                    city_index INT NOT NULL,
                    goods_type VARCHAR(40) NOT NULL,
                    demand INT NOT NULL,
                    max_demand INT NOT NULL,
                    increase_rate DOUBLE NOT NULL,
                    PRIMARY KEY (save_game_id, city_index, goods_type),
                    CONSTRAINT fk_city_demand_city FOREIGN KEY (save_game_id, city_index)
                        REFERENCES cities(save_game_id, city_index) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS facilities (
                    save_game_id BIGINT NOT NULL,
                    facility_index INT NOT NULL,
                    name VARCHAR(160) NOT NULL,
                    x INT NOT NULL,
                    y INT NOT NULL,
                    width INT NOT NULL,
                    height INT NOT NULL,
                    PRIMARY KEY (save_game_id, facility_index),
                    CONSTRAINT fk_facility_save FOREIGN KEY (save_game_id) REFERENCES save_games(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS facility_goods (
                    save_game_id BIGINT NOT NULL,
                    facility_index INT NOT NULL,
                    goods_type VARCHAR(40) NOT NULL,
                    produced BOOLEAN NOT NULL,
                    consumed BOOLEAN NOT NULL,
                    stored_amount INT NOT NULL,
                    consumed_inventory INT NOT NULL,
                    production_rate DOUBLE NOT NULL,
                    consumption_rate DOUBLE NOT NULL,
                    total_consumed INT NOT NULL,
                    PRIMARY KEY (save_game_id, facility_index, goods_type),
                    CONSTRAINT fk_facility_goods_facility FOREIGN KEY (save_game_id, facility_index)
                        REFERENCES facilities(save_game_id, facility_index) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS stops (
                    save_game_id BIGINT NOT NULL,
                    stop_id VARCHAR(120) NOT NULL,
                    name VARCHAR(160) NOT NULL,
                    position_x DOUBLE NOT NULL,
                    position_y DOUBLE NOT NULL,
                    stop_type VARCHAR(40) NOT NULL,
                    PRIMARY KEY (save_game_id, stop_id),
                    CONSTRAINT fk_stop_save FOREIGN KEY (save_game_id) REFERENCES save_games(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS garages (
                    save_game_id BIGINT NOT NULL,
                    garage_index INT NOT NULL,
                    name VARCHAR(160) NOT NULL,
                    x INT NOT NULL,
                    y INT NOT NULL,
                    capacity INT NOT NULL,
                    PRIMARY KEY (save_game_id, garage_index),
                    CONSTRAINT fk_garage_save FOREIGN KEY (save_game_id) REFERENCES save_games(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS routes (
                    save_game_id BIGINT NOT NULL,
                    route_id VARCHAR(120) NOT NULL,
                    name VARCHAR(160) NOT NULL,
                    circular BOOLEAN NOT NULL,
                    PRIMARY KEY (save_game_id, route_id),
                    CONSTRAINT fk_route_save FOREIGN KEY (save_game_id) REFERENCES save_games(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS route_stops (
                    save_game_id BIGINT NOT NULL,
                    route_id VARCHAR(120) NOT NULL,
                    stop_id VARCHAR(120) NOT NULL,
                    stop_order INT NOT NULL,
                    stop_name VARCHAR(160) NOT NULL,
                    position_x DOUBLE NOT NULL,
                    position_y DOUBLE NOT NULL,
                    stop_type VARCHAR(40) NOT NULL,
                    PRIMARY KEY (save_game_id, route_id, stop_order),
                    CONSTRAINT fk_route_stop_route FOREIGN KEY (save_game_id, route_id)
                        REFERENCES routes(save_game_id, route_id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """,
                """
                CREATE TABLE IF NOT EXISTS vehicles (
                    save_game_id BIGINT NOT NULL,
                    garage_index INT NOT NULL,
                    vehicle_id VARCHAR(120) NOT NULL,
                    vehicle_type VARCHAR(40) NOT NULL,
                    position_x DOUBLE NOT NULL,
                    position_y DOUBLE NOT NULL,
                    status VARCHAR(40) NOT NULL,
                    current_load INT NOT NULL,
                    cargo_type VARCHAR(40),
                    assigned_route_id VARCHAR(120),
                    vehicle_stop_index INT NOT NULL,
                    dwell_time_remaining DOUBLE NOT NULL,
                    route_direction INT NOT NULL,
                    home_garage_x DOUBLE NOT NULL,
                    home_garage_y DOUBLE NOT NULL,
                    returning_to_garage BOOLEAN NOT NULL,
                    PRIMARY KEY (save_game_id, vehicle_id),
                    CONSTRAINT fk_vehicle_garage FOREIGN KEY (save_game_id, garage_index)
                        REFERENCES garages(save_game_id, garage_index) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """
        );
    }

    @FunctionalInterface
    public interface ConnectionProvider {
        Connection getConnection() throws SQLException;
    }

    private record SaveMetadata(long id, int formatVersion, int width, int height) {
    }

    private record CityDemandMaps(
            Map<GoodsType, Integer> demand,
            Map<GoodsType, Integer> maxDemand,
            Map<GoodsType, Double> increaseRates) {
    }

    private record FacilityGoodsMaps(
            Set<GoodsType> producedGoods,
            Set<GoodsType> consumedGoods,
            Map<GoodsType, Integer> storedGoods,
            Map<GoodsType, Integer> consumedInventory,
            Map<GoodsType, Double> productionRates,
            Map<GoodsType, Double> consumptionRates,
            Map<GoodsType, Integer> totalConsumed) {
    }
}
