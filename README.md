# Mini Transport Tycoon

Mini Transport Tycoon is a Java/JavaFX transport management game inspired by classic Transport Tycoon-style gameplay. The player builds a road transport network between generated cities and industrial facilities, buys vehicles, assigns routes, transports goods and passengers, earns income, manages costs, and tries to avoid bankruptcy.

The game uses a tile-based 2.5D/isometric map with roads, bridges, stops, garages, vehicles, a minimap, save/load support, simulation speed controls, and user-facing feedback for invalid actions.

## Main Features

- New game flow with map size selection.
- Procedural map generation with plains, forests, rivers/lakes, cities, and industrial facilities.
- City and facility demand/supply gameplay for passengers and goods.
- Road building with terrain and occupancy validation.
- Bridge building and upgrades with three bridge types: wood, stone, and steel.
- Stop placement for pickup and delivery points.
- Garage placement and garage UI for vehicle management.
- Truck and bus purchase with vehicle variants.
- Route assignment from garage UI, including circular routes.
- Continuous vehicle movement along connected road/bridge paths.
- Passenger and goods delivery with income, construction costs, running costs, maintenance, and bankruptcy handling.
- Pause, normal speed, fast speed, and very fast simulation controls.
- Minimap with viewport navigation.
- Named save/load with selectable save files.
- Clear feedback for invalid actions such as blocked placement, insufficient money, missing saves, corrupted saves, and unreachable routes.
- JUnit tests, JaCoCo coverage, and GitLab CI build/test jobs.

## Requirements

- JDK 17 or newer.
- Maven 3.8+.
- Git, if cloning from the repository.
- JavaFX dependencies are managed by Maven through `pom.xml`.

The CI image uses Maven 3.9.9 with Eclipse Temurin 21, while the project source/target level is Java 17.

## How to Run

From the project root:

```bash
mvn clean javafx:run
```

To compile/package without launching the JavaFX app:

```bash
mvn clean package
```

## How to Run Tests

```bash
mvn test
```

The project uses JUnit 5 and JaCoCo. After running tests, the local coverage report is generated at:

```text
target/site/jacoco/index.html
```

## Controls and How to Play

- Start from the main menu and choose **New Game**.
- Select a map size. **Medium** is recommended for demos.
- Pan the map with middle/secondary mouse drag, **W/A/S/D**, or arrow keys.
- Click the minimap to jump the viewport.
- Use the left toolbar to choose **Select Tool**, **Build Road**, **Build Garage**, **Build Stop**, **Demolish**, or **Upgrade Bridge**.
- Click map tiles to build roads, bridges, stops, or garages depending on the selected tool.
- Use **Select Tool** to inspect tiles, cities, facilities, garages, and vehicles.
- Click a garage to open the garage UI.
- Buy a vehicle from the garage.
- Assign a route to a vehicle by adding at least two connected stops.
- Use the top simulation controls to start, pause, or change speed.
- Use **File > Save Game** and **File > Load Game** for persistence.

## Basic Gameplay Flow

1. Start a new game.
2. Choose a map size.
3. Inspect nearby cities, facilities, water, and terrain.
4. Build roads and bridges to connect useful locations.
5. Place stops near cities or facilities.
6. Build a garage on a valid empty land tile.
7. Buy a truck or bus.
8. Assign a route with connected stops.
9. Start the simulation.
10. Watch vehicles move, load/unload, and generate income.
11. Monitor money, route economy, costs, and bankruptcy risk.
12. Save or load the game as needed.

## Save and Load

Open **File > Save Game** to create a named save. Open **File > Load Game** to choose an existing save from the visible list.

Save files are stored as `.ttsave` files under:

```text
~/.mini-transport-tycoon/saves/
```

The save system stores the map, terrain, roads, bridges, cities, facilities, stops, garages, vehicles, routes, player money, simulation speed, and running state. Missing, unreadable, corrupted, invalid, or incompatible saves are shown as warnings/errors instead of crashing the game.

## Project Structure

```text
src/main/java/com/transporttycoon/
  MainApp.java        JavaFX application entry point and main UI wiring
  engine/             Simulation, movement, pathfinding, economy, demand, bankruptcy
  model/              Domain model: map, tiles, roads, vehicles, facilities, routes, saves
  service/            Application services: map generation, persistence, costs, income
  ui/                 JavaFX views, dialogs, panels, minimap, map renderer, sprite loading

src/main/resources/assets/
  Image assets for terrain, roads, bridges, buildings, stops, vehicles, and facilities

src/test/java/
  JUnit tests for model, engine, service, and selected UI helper behavior

docs/
  User manual and final demo checklist
```

See also: [User Manual and Final Demo Checklist](docs/user-manual-and-demo-checklist.md).

## Testing and CI

The GitLab CI pipeline is defined in `.gitlab-ci.yml` and has two stages:

- `maven-build`: runs `mvn -B clean compile`.
- `maven-test`: runs `mvn -B test`, publishes JUnit reports, and stores the JaCoCo report artifact.

Local test command:

```bash
mvn test
```

## Known Limitations

- Some visual assets are simplified and optimized for readability rather than production art polish.
- Very large maps may be heavier on weaker laptops.
- Save/load supports the current saved game state model, but future gameplay extensions may require save format updates.
- Advanced Transport Tycoon mechanics are simplified for the course project scope.
- For live demos, use a tested map size and keep a prepared save file ready.

## Final Demo Instructions

- [ ] Start the application.
- [ ] Choose **New Game**.
- [ ] Select **Medium** map size.
- [ ] Show the generated world: terrain, cities, facilities, forests, water, roads, and minimap.
- [ ] Pan around the map and click the minimap.
- [ ] Build a short road network.
- [ ] Build a bridge over water if useful.
- [ ] Place a stop near a city or facility.
- [ ] Build a garage.
- [ ] Buy a vehicle.
- [ ] Assign a simple connected route.
- [ ] Start the simulation.
- [ ] Observe vehicle movement, loading/delivery, and economy changes.
- [ ] Briefly show invalid action feedback, such as road on an occupied tile or invalid stop placement.
- [ ] Save the game.
- [ ] Load the saved game.
- [ ] Confirm the game state is restored.
- [ ] Finish with a stable running simulation.


