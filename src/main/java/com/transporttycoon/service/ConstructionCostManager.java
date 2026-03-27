package com.transporttycoon.service;

import com.transporttycoon.model.player.Player;

/**
 * Handles configurable construction costs and budget checks.
 */
public class ConstructionCostManager {
    public static final double DEFAULT_ROAD_COST = 100.0;
    public static final double DEFAULT_GARAGE_COST = 1000.0;

    private double roadConstructionCost;
    private double garageConstructionCost;

    /**
     * Creates a manager with default construction costs.
     */
    public ConstructionCostManager() {
        this(DEFAULT_ROAD_COST, DEFAULT_GARAGE_COST);
    }

    /**
     * Creates a manager with custom construction costs.
     *
     * @param roadConstructionCost road build cost
     * @param garageConstructionCost garage build cost
     */
    public ConstructionCostManager(double roadConstructionCost, double garageConstructionCost) {
        setRoadConstructionCost(roadConstructionCost);
        setGarageConstructionCost(garageConstructionCost);
    }

    public double getRoadConstructionCost() {
        return roadConstructionCost;
    }

    public void setRoadConstructionCost(double roadConstructionCost) {
        if (roadConstructionCost < 0) {
            throw new IllegalArgumentException("Road construction cost cannot be negative");
        }
        this.roadConstructionCost = roadConstructionCost;
    }

    public double getGarageConstructionCost() {
        return garageConstructionCost;
    }

    public void setGarageConstructionCost(double garageConstructionCost) {
        if (garageConstructionCost < 0) {
            throw new IllegalArgumentException("Garage construction cost cannot be negative");
        }
        this.garageConstructionCost = garageConstructionCost;
    }

    public boolean canAffordRoad(Player player) {
        validatePlayer(player);
        return player.getMoney() >= roadConstructionCost;
    }

    public boolean canAffordGarage(Player player) {
        validatePlayer(player);
        return player.getMoney() >= garageConstructionCost;
    }

    public boolean chargeRoadConstruction(Player player) {
        validatePlayer(player);
        if (!canAffordRoad(player)) {
            return false;
        }
        player.spendMoney(roadConstructionCost);
        return true;
    }

    public boolean chargeGarageConstruction(Player player) {
        validatePlayer(player);
        if (!canAffordGarage(player)) {
            return false;
        }
        player.spendMoney(garageConstructionCost);
        return true;
    }

    private void validatePlayer(Player player) {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
    }
}