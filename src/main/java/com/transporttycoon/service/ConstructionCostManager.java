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
        return canAffordRoad(player, 1.0);
    }

    public boolean canAffordRoad(Player player, double terrainCostModifier) {
        validatePlayer(player);
        return player.getMoney() >= calculateRoadConstructionCost(terrainCostModifier);
    }

    public boolean canAffordGarage(Player player) {
        return canAffordGarage(player, 1.0);
    }

    public boolean canAffordGarage(Player player, double terrainCostModifier) {
        validatePlayer(player);
        return player.getMoney() >= calculateGarageConstructionCost(terrainCostModifier);
    }

    public boolean chargeRoadConstruction(Player player) {
        return chargeRoadConstruction(player, 1.0);
    }

    public boolean chargeRoadConstruction(Player player, double terrainCostModifier) {
        validatePlayer(player);
        double actualCost = calculateRoadConstructionCost(terrainCostModifier);
        if (player.getMoney() < actualCost) {
            return false;
        }
        player.spendMoney(actualCost);
        return true;
    }

    public boolean chargeGarageConstruction(Player player) {
        return chargeGarageConstruction(player, 1.0);
    }

    public boolean chargeGarageConstruction(Player player, double terrainCostModifier) {
        validatePlayer(player);
        double actualCost = calculateGarageConstructionCost(terrainCostModifier);
        if (player.getMoney() < actualCost) {
            return false;
        }
        player.spendMoney(actualCost);
        return true;
    }

    public double calculateRoadConstructionCost(double terrainCostModifier) {
        validateTerrainModifier(terrainCostModifier);
        return roadConstructionCost * terrainCostModifier;
    }

    public double calculateGarageConstructionCost(double terrainCostModifier) {
        validateTerrainModifier(terrainCostModifier);
        return garageConstructionCost * terrainCostModifier;
    }

    private void validatePlayer(Player player) {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
    }

    private void validateTerrainModifier(double terrainCostModifier) {
        if (terrainCostModifier <= 0.0) {
            throw new IllegalArgumentException("Terrain cost modifier must be positive");
        }
    }
}