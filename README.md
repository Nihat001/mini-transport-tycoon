# Mini Transport Tycoon / Transport Tycoon 2026

Mini Transport Tycoon is a JavaFX tile-based transport and economy simulation game.
The player builds a road transport network between cities and industrial facilities,
places stops and garages, buys vehicles, assigns routes, transports goods and
passengers, and manages company money.

## Implemented Milestone 3 Features

- Generated tile map with terrain and placed objects.
- Map size options: 64x64, 128x128, 256x256, and 512x512.
- Cities and industrial facilities with multi-tile footprints.
- Terrain types: plain, forest, and water.
- Road building with construction costs and placement restrictions.
- River bridge building through the road tool with three bridge types (Wood, Stone, Steel).
- Garages for buying and storing vehicles.
- Stops for route pickup and delivery points.
- Vehicles: truck and bus with multiple variants.
- Route assignment from garage UI, including circular routes.
- Continuous vehicle movement along road paths.
- Goods and passenger loading, unloading, and delivery rewards.
- Economy updates for money, construction costs, delivery income, and vehicle maintenance costs.
- Bankruptcy/game-over handling when the player's money reaches zero.
- Minimap with map overview, viewport indicator, vehicles, roads, and important locations.
- 2.5D/isometric-style map rendering with tile, city, facility, road, stop, garage, and vehicle visuals.
- In-memory save/load during the current application session.
- JUnit tests and a GitLab CI pipeline that runs Maven tests.

## Implemented Milestone 4 Features

- Vehicle variants with different speeds, capacities, and costs
- Bridge types with different costs, speeds, and maximum distances
- Steel production chain for economic depth

## Bridge Types (M4-110)

Three bridge types are available, each with different characteristics:

| Bridge Type | Base Cost | Actual Cost | Speed | Max Distance |
|-------------|-----------|-------------|-------|--------------|
| Wooden      | 150 coins | 300 coins   | 0.9x  | 3 tiles      |
| Stone       | 200 coins | 400 coins   | 1.0x  | 5 tiles      |
| Steel       | 300 coins | 600 coins   | 1.1x  | 10 tiles     |

**Note:** Actual cost = Base cost × 2.0 (bridge engineering multiplier)

- **Wooden Bridges**: Budget option, slower crossing, limited range. Good for short crossings with tight budgets.
- **Stone Bridges**: Balanced option, normal speed, medium range. Reliable choice for most situations.
- **Steel Bridges**: Premium option, fastest crossing, longest range. Best for critical routes requiring speed.

Construction costs are increased due to the complexity of bridge engineering. Speed modifiers affect vehicle crossing time. Maximum distance represents how far the bridge type can span (currently informational for future pathfinding optimization).

## Current Known Limitations

- Save/load is currently in-memory only and does not survive restarting the application.
- Corrupted disk save handling is planned for Milestone 4, together with real disk persistence.
- Full persistence restore tests are planned for Milestone 4.
- Some gameplay balancing, UI polish, and final demo stabilization remain for Milestone 4.

## Requirements

- Java 17 or newer.
- Maven.
- JavaFX dependencies are handled by Maven through `pom.xml`.

## How to Run

```bash
mvn clean javafx:run
```

## How to Run Tests

```bash
mvn test
```

The GitLab CI pipeline is configured in `.gitlab-ci.yml` and runs Maven tests automatically.

## Coverage Report

Run tests with coverage:

```bash
mvn test
```

Open the local JaCoCo HTML report at `target/site/jacoco/index.html`.

In GitLab, check the pipeline job artifacts for the generated JaCoCo report.

## Route Economy Details

The Object Info panel includes a `Route Economy Details` button. It opens a table
showing route revenue, arrival running costs, deliveries, and net profit.
Route profit is calculated from delivery revenue minus distance-based running
costs charged when vehicles arrive at route stops.

## Basic Controls / Gameplay Flow

1. Start the application.
2. Choose **New Game** from the main menu.
3. Select a map size.
4. Inspect the generated map, cities, industrial facilities, terrain, and water.
5. Use the toolbar to build roads and valid bridges.
6. Place garages and stops.
7. Click a garage with the Select tool, then buy a truck or bus.
8. Assign a route to the vehicle from the garage UI.
9. Start the simulation and choose a speed.
10. Observe vehicle movement, loading/unloading, delivery income, costs, and money changes.
11. Use the minimap to inspect the world and jump around the map.
12. Try save/load from the menu during the same app session.

## Project Structure

- `src/main/java/com/transporttycoon/model` - domain model classes for maps, tiles, roads, routes, stops, vehicles, garages, players, goods, cities, and facilities.
- `src/main/java/com/transporttycoon/engine` - simulation systems such as movement, speed control, economy updates, demand updates, delivery reward connection, pathfinding, and bankruptcy checks.
- `src/main/java/com/transporttycoon/service` - supporting services for map generation, stop placement, construction costs, and delivery income calculation.
- `src/main/java/com/transporttycoon/ui` - JavaFX UI components including the main menu, map view, minimap, garage panel, save/load dialogs, route assignment, object info panel, and sprite loading.
- `src/main/resources/assets` - image assets for tiles, roads, buildings, stops, and vehicles.
- `src/test/java/com/transporttycoon` - JUnit tests for model, engine, service, and selected UI helper behavior.

## Milestone 3 Summary

Milestone 3 focused on bringing the prototype close to a playable transport
simulation. The main work integrated generated maps, cities and facilities,
roads and bridges, garages, stops, route assignment, continuous movement,
delivery logic, economy updates, minimap navigation, 2.5D rendering, and
expanded automated tests.

## Milestone 4 Planned Work

- Real disk persistence for save/load.
- Invalid or corrupted save file handling.
- Persistence round-trip tests for map, economy, vehicles, routes, stops, and moving vehicle state.
- Coverage reporting, with a focus on model coverage.
- Final user documentation and demo guide.
- Clean-code refactoring where it reduces risk and improves maintainability.
- JavaDoc/API documentation pass for public and protected APIs.
- Final demo stabilization and manual testing checklist.
