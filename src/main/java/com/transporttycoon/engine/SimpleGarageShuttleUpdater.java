package com.transporttycoon.engine;

import com.transporttycoon.model.Garage;
import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.vehicle.Vehicle;
import com.transporttycoon.model.vehicle.VehicleStatus;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/**
 * Minimal Milestone 2 vehicle movement updater.
 *
 * <p>This updater moves vehicles back and forth between two garages when they
 * are connected by a straight road line (same row or same column).</p>
 */
public class SimpleGarageShuttleUpdater implements DoubleConsumer {

    private final Supplier<List<Garage>> garageSupplier;
    private final GameMap gameMap;
    private final Map<String, MotionState> vehicleStates = new HashMap<>();

    /**
     * Creates a simple shuttle updater.
     *
     * @param garageSupplier supplier for current garages
     * @param gameMap game map used for road checks
     */
    public SimpleGarageShuttleUpdater(Supplier<List<Garage>> garageSupplier, GameMap gameMap) {
        if (garageSupplier == null) {
            throw new IllegalArgumentException("Garage supplier cannot be null");
        }
        if (gameMap == null) {
            throw new IllegalArgumentException("GameMap cannot be null");
        }
        this.garageSupplier = garageSupplier;
        this.gameMap = gameMap;
    }

    @Override
    public void accept(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }

        List<Garage> garages = garageSupplier.get();
        if (garages == null || garages.size() < 2) {
            return;
        }

        Garage from = garages.get(0);
        Garage to = garages.get(1);
        if (!isStraightRoadConnected(from, to)) {
            return;
        }

        double distance = Math.hypot(to.getX() - from.getX(), to.getY() - from.getY());
        if (distance == 0.0) {
            return;
        }

        Set<String> activeVehicleIds = new HashSet<>();
        updateVehiclesAtGarage(from, from, to, distance, deltaSeconds, activeVehicleIds);
        updateVehiclesAtGarage(to, from, to, distance, deltaSeconds, activeVehicleIds);

        vehicleStates.keySet().removeIf(id -> !activeVehicleIds.contains(id));
    }

    private void updateVehiclesAtGarage(
            Garage garage,
            Garage from,
            Garage to,
            double distance,
            double deltaSeconds,
            Set<String> activeVehicleIds
    ) {
        for (Vehicle vehicle : garage.getStoredVehicles()) {
            if (vehicle == null) {
                continue;
            }

            activeVehicleIds.add(vehicle.getId());
            MotionState state = vehicleStates.computeIfAbsent(vehicle.getId(), id -> createInitialState(vehicle, from, to));

            double deltaProgress = (vehicle.getSpeed() * deltaSeconds / distance) * state.direction;
            state.progress += deltaProgress;

            if (state.progress > 1.0) {
                state.progress = 2.0 - state.progress;
                state.direction = -1;
            } else if (state.progress < 0.0) {
                state.progress = -state.progress;
                state.direction = 1;
            }

            double nextX = lerp(from.getX(), to.getX(), state.progress);
            double nextY = lerp(from.getY(), to.getY(), state.progress);

            vehicle.setPosition(nextX, nextY);
            vehicle.setStatus(VehicleStatus.MOVING);
        }
    }

    private MotionState createInitialState(Vehicle vehicle, Garage from, Garage to) {
        double distanceToFrom = Math.hypot(vehicle.getPositionX() - from.getX(), vehicle.getPositionY() - from.getY());
        double distanceToTo = Math.hypot(vehicle.getPositionX() - to.getX(), vehicle.getPositionY() - to.getY());

        if (distanceToTo < distanceToFrom) {
            return new MotionState(1.0, -1);
        }
        return new MotionState(0.0, 1);
    }

    private boolean isStraightRoadConnected(Garage a, Garage b) {
        if (a.getX() == b.getX()) {
            int x = a.getX();
            int startY = Math.min(a.getY(), b.getY());
            int endY = Math.max(a.getY(), b.getY());
            for (int y = startY + 1; y < endY; y++) {
                if (!gameMap.hasRoad(x, y)) {
                    return false;
                }
            }
            return true;
        }

        if (a.getY() == b.getY()) {
            int y = a.getY();
            int startX = Math.min(a.getX(), b.getX());
            int endX = Math.max(a.getX(), b.getX());
            for (int x = startX + 1; x < endX; x++) {
                if (!gameMap.hasRoad(x, y)) {
                    return false;
                }
            }
            return true;
        }

        return false;
    }

    private double lerp(double start, double end, double t) {
        return start + (end - start) * t;
    }

    private static final class MotionState {
        private double progress;
        private int direction;

        private MotionState(double progress, int direction) {
            this.progress = progress;
            this.direction = direction;
        }
    }
}