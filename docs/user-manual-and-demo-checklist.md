# User Manual and Final Demo Checklist

## Short User Manual

### Starting the Game
- Run the JavaFX application.
- From the main menu, choose **Start Game** or **New Game**.

### Starting a New Game
- Select a map size when prompted.
- For normal play and demos, choose **Medium**.
- The game opens on the generated map with cities, facilities, forests, roads, water, and the minimap visible.

### Understanding the Main UI
- **Top bar:** money, date, simulation controls, and current status.
- **Left toolbar:** select, road, garage, stop, demolish, and bridge upgrade tools.
- **Map view:** main isometric play area.
- **Right panel:** selected object details, route/economy information, and minimap.

### Moving Around the Map
- Drag with the middle or secondary mouse button to pan.
- Use **W/A/S/D** or arrow keys to pan.
- Click the minimap to jump the viewport to another map area.

### Building Roads
- Select **Build Road**.
- Click a valid land tile.
- Roads cannot be built on occupied city, facility, garage, or stop tiles.
- Water requires bridge placement when valid.

### Building Bridges
- Select **Build Road** and click a valid river crossing tile.
- Bridges allow roads and vehicles to cross water.
- Use **Upgrade Bridge** on an existing bridge to upgrade it when affordable.

### Placing Stops
- Select **Build Stop**.
- Click a valid empty land tile near the route area, city, or facility.
- Stops are used as route pickup/drop-off points.

### Building Garages
- Select **Build Garage**.
- Click a valid empty land tile.
- Garages store vehicles and are opened by selecting/clicking the garage tile.

### Buying Vehicles
- Click a garage with **Select Tool**.
- Choose **New Vehicle**.
- Buy a truck or bus variant if you have enough money and garage capacity.

### Assigning a Route
- Open a garage.
- Click **Assign Route to Vehicle**.
- Select a vehicle.
- Add at least two stops.
- Assign the route after the game confirms the stops are connected by roads/bridges.

### Running the Simulation
- Use **Start Simulation** to begin.
- Use the speed buttons to switch between available simulation speeds.
- Pause before making complex build or route changes during a demo.

### Observing Vehicles and Economy
- Vehicles move along assigned routes when connected paths exist.
- Vehicles load/unload cargo or passengers at stops.
- Money, route economy, running costs, and delivery income update during simulation.

### Saving the Game
- Open **File > Save Game**.
- Enter a save name.
- Confirm overwrite if saving over an existing save.

### Loading a Saved Game
- Open **File > Load Game**.
- Select a save from the list.
- Click **Load**.
- Missing, invalid, or corrupted saves show a warning instead of crashing.

### Common Error and Status Messages
- Read the right-side status/error area when an action fails.
- Most messages explain what happened and what to fix, such as missing money, invalid terrain, occupied tiles, or unreachable routes.

## Final Demo Checklist

- [ ] Start the application.
- [ ] Choose **New Game**.
- [ ] Select **Medium** map size.
- [ ] Show the generated map, cities, facilities, forests, water, and minimap.
- [ ] Pan around the map using mouse drag or keyboard.
- [ ] Use the minimap to jump the viewport.
- [ ] Find a clear area near a city/facility pair.
- [ ] Build a short road from the garage area toward a stop/facility/city area.
- [ ] Build a bridge over water if needed.
- [ ] Place a stop near a city or facility.
- [ ] Build a garage on a valid empty land tile.
- [ ] Open the garage.
- [ ] Buy a vehicle.
- [ ] Assign a simple route with at least two connected stops.
- [ ] Start the simulation.
- [ ] Observe vehicle movement.
- [ ] Observe loading, delivery, and economy updates.
- [ ] Briefly show invalid action feedback, such as road on occupied tile or invalid stop placement.
- [ ] Save the game with a clear demo save name.
- [ ] Load the saved game.
- [ ] Confirm map, money, garage, vehicle, route, and simulation state restored.
- [ ] Show minimap/viewport navigation again.
- [ ] Finish with a stable running simulation.

## Known Safe Demo Path

- Use **Medium** map size unless Large has been tested immediately before the demo.
- Pause the simulation before building complex routes.
- Build simple, short roads first.
- Prefer nearby city/facility pairs.
- Avoid very long routes during the live presentation.
- Test save/load before the presentation.
- Keep one prepared save file ready.
- Avoid merging new code right before the demo unless CI passes.
- If a route fails, use the feedback message and fix the road/bridge connection before continuing.

## Troubleshooting / Invalid Actions

| Action attempted | Expected feedback | What user should fix |
|---|---|---|
| Road on water without bridge | Cannot build road here; river needs bridge connection or lake cannot be bridged | Build a valid bridge route or choose land |
| Road on occupied city/facility tile | Cannot build road here; tile is occupied | Choose an empty buildable tile |
| Stop too far from useful route/city/facility area | Cannot place stop here or route cannot use stop effectively | Place stop near connected road and target city/facility |
| Garage on invalid/occupied tile | Cannot place garage here | Choose an empty buildable land tile |
| Not enough money | Required and available money are shown | Wait for income, choose cheaper action, or load earlier save |
| Unreachable route | Route unreachable; check road or bridge connections | Connect stops with roads/bridges |
| Missing save file | Save file not found; it may have been deleted or moved | Pick another save or restore the missing file |
| Corrupted/invalid save file | Could not load save file; invalid or corrupted | Use another save or recreate the save |

## Final Presentation Notes

- **Map/generation/rendering:** explain generated terrain, cities, facilities, water, forests, isometric rendering, minimap, and sprites.
- **Economy/goods/routes:** explain vehicles, stops, route assignment, deliveries, income, costs, and facility/city demand.
- **UI/minimap/user feedback:** show tools, status panel, invalid action messages, route error feedback, and minimap navigation.
- **Save/load/tests/CI:** show named save/load flow, missing/corrupted save handling, test coverage, and CI as final stability support.
