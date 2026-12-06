# Paprika Transit

Build a road network on a procedurally generated isometric map. Buses carry passengers between cities, trucks move goods, and each delivery earns money to pay for construction, vehicles, and maintenance.

Paprika Transit is a JavaFX desktop game built as a **Software Technology team project** in the Computer Science BSc program at Eötvös Loránd University (ELTE).

## Run the game

Use JDK 17 or newer and Maven 3.8 or newer on a desktop with a graphical display. Maven downloads the JavaFX dependencies.

```bash
git clone https://github.com/Nihat001/mini-transport-tycoon.git
cd mini-transport-tycoon
mvn clean javafx:run
```

## Build your first route

1. Choose **New Game** and a **Medium** map. Select nearby cities or facilities to inspect their demand and supply.
2. Place two stops and connect them by road. Use **Build Road** at a valid water crossing to add a bridge.
3. Build a garage, open it with **Select Tool**, and buy a bus for passengers or a truck for goods.
4. Choose **Assign Route to Vehicle**, add the connected stops, then start the simulation. Watch the route’s income alongside its running costs.

Pan with **W/A/S/D** or the arrow keys. Click the minimap to jump across the network. Use **File → Save Game** to save your map, routes, vehicles, and finances for another session.

[Full controls, save/load instructions, and troubleshooting](docs/user-manual-and-demo-checklist.md)

## Inside the simulation

| Component | Responsibility |
| --- | --- |
| [Engine](src/main/java/com/transporttycoon/engine) | Finds paths across roads and bridges, advances vehicles and updates demand, delivery income, and maintenance. |
| [Model](src/main/java/com/transporttycoon/model) | Represents terrain, transport infrastructure, vehicles, stops, routes, and player finances. |
| [Services](src/main/java/com/transporttycoon/service) | Generate maps, calculate costs, and capture and restore saved games. |
| [JavaFX interface](src/main/java/com/transporttycoon/ui) | Renders the isometric map and minimap and provides the garage, route assignment, and economy dialogs. |

## Build and test

Run `mvn test` for the default JUnit 5 suite. Maven excludes tests tagged `integration` from that run and writes the JaCoCo coverage report to `target/site/jacoco/index.html`. Use `mvn clean package` to build the project without opening the game.

[Test sources](src/test/java) · [Maven configuration](pom.xml) · [Course GitLab CI configuration](.gitlab-ci.yml)
