package com.transporttycoon.service;

import com.transporttycoon.model.player.Player;

/**
 * Handles configurable construction costs and budget checks.
 *
 * <p>This service centralizes cost calculation for common build actions and
 * provides charge methods that validate affordability before mutating the
 * player's money balance.</p>
 */
public class ConstructionCostManager {
    public static final double DEFAULT_ROAD_COST = 100.0;
    public static final double DEFAULT_GARAGE_COST = 1000.0;
    public static final double DEFAULT_STOP_COST = 500.0;

    private double roadConstructionCost;
    private double garageConstructionCost;
    private double stopConstructionCost;

    /**
     * Creates a manager with default construction costs.
     */
    public ConstructionCostManager() {
        this(DEFAULT_ROAD_COST, DEFAULT_GARAGE_COST, DEFAULT_STOP_COST);
    }

    /**
     * Creates a manager with custom construction costs.
     *
     * @param roadConstructionCost road build cost
     * @param garageConstructionCost garage build cost
     * @param stopConstructionCost stop build cost
     */
    public ConstructionCostManager(double roadConstructionCost, double garageConstructionCost, double stopConstructionCost) {
        setRoadConstructionCost(roadConstructionCost);
        setGarageConstructionCost(garageConstructionCost);
        setStopConstructionCost(stopConstructionCost);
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

    public double getStopConstructionCost() {
        return stopConstructionCost;
    }

    public void setStopConstructionCost(double stopConstructionCost) {
        if (stopConstructionCost < 0) {
            throw new IllegalArgumentException("Stop construction cost cannot be negative");
        }
        this.stopConstructionCost = stopConstructionCost;
    }

    /**
     * Checks whether the player can afford one road tile at the base terrain cost.
     *
     * @param player player whose balance is checked
     * @return {@code true} if the player has enough money
     */
    public boolean canAffordRoad(Player player) {
        return canAffordRoad(player, 1.0);
    }

    /**
     * Checks whether the player can afford one road tile with a terrain modifier.
     *
     * @param player player whose balance is checked
     * @param terrainCostModifier positive terrain multiplier applied to the base road cost
     * @return {@code true} if the player has enough money
     * @throws IllegalArgumentException if player is {@code null} or modifier is not positive
     */
    public boolean canAffordRoad(Player player, double terrainCostModifier) {
        validatePlayer(player);
        return player.getMoney() >= calculateRoadConstructionCost(terrainCostModifier);
    }

    /**
     * Checks whether the player can afford a garage at the base terrain cost.
     *
     * @param player player whose balance is checked
     * @return {@code true} if the player has enough money
     */
    public boolean canAffordGarage(Player player) {
        return canAffordGarage(player, 1.0);
    }

    /**
     * Checks whether the player can afford a garage with a terrain modifier.
     *
     * @param player player whose balance is checked
     * @param terrainCostModifier positive terrain multiplier applied to the base garage cost
     * @return {@code true} if the player has enough money
     * @throws IllegalArgumentException if player is {@code null} or modifier is not positive
     */
    public boolean canAffordGarage(Player player, double terrainCostModifier) {
        validatePlayer(player);
        return player.getMoney() >= calculateGarageConstructionCost(terrainCostModifier);
    }

    /**
     * Charges the player for one road tile at the base terrain cost.
     *
     * @param player player to charge
     * @return {@code true} if money was deducted, {@code false} if funds were insufficient
     */
    public boolean chargeRoadConstruction(Player player) {
        return chargeRoadConstruction(player, 1.0);
    }

    /**
     * Charges the player for one road tile with a terrain modifier.
     *
     * <p>No money is deducted when the player cannot afford the calculated cost.</p>
     *
     * @param player player to charge
     * @param terrainCostModifier positive terrain multiplier applied to the base road cost
     * @return {@code true} if money was deducted, {@code false} if funds were insufficient
     * @throws IllegalArgumentException if player is {@code null} or modifier is not positive
     */
    public boolean chargeRoadConstruction(Player player, double terrainCostModifier) {
        validatePlayer(player);
        double actualCost = calculateRoadConstructionCost(terrainCostModifier);
        if (player.getMoney() < actualCost) {
            return false;
        }
        player.spendMoney(actualCost);
        return true;
    }

    /**
     * Charges the player for a garage at the base terrain cost.
     *
     * @param player player to charge
     * @return {@code true} if money was deducted, {@code false} if funds were insufficient
     */
    public boolean chargeGarageConstruction(Player player) {
        return chargeGarageConstruction(player, 1.0);
    }

    /**
     * Charges the player for a garage with a terrain modifier.
     *
     * <p>No money is deducted when the player cannot afford the calculated cost.</p>
     *
     * @param player player to charge
     * @param terrainCostModifier positive terrain multiplier applied to the base garage cost
     * @return {@code true} if money was deducted, {@code false} if funds were insufficient
     * @throws IllegalArgumentException if player is {@code null} or modifier is not positive
     */
    public boolean chargeGarageConstruction(Player player, double terrainCostModifier) {
        validatePlayer(player);
        double actualCost = calculateGarageConstructionCost(terrainCostModifier);
        if (player.getMoney() < actualCost) {
            return false;
        }
        player.spendMoney(actualCost);
        return true;
    }

    /**
     * Checks whether the player can afford a stop at the base terrain cost.
     *
     * @param player player whose balance is checked
     * @return {@code true} if the player has enough money
     */
    public boolean canAffordStop(Player player) {
        return canAffordStop(player, 1.0);
    }

    /**
     * Checks whether the player can afford a stop with a terrain modifier.
     *
     * @param player player whose balance is checked
     * @param terrainCostModifier positive terrain multiplier applied to the base stop cost
     * @return {@code true} if the player has enough money
     * @throws IllegalArgumentException if player is {@code null} or modifier is not positive
     */
    public boolean canAffordStop(Player player, double terrainCostModifier) {
        validatePlayer(player);
        return player.getMoney() >= calculateStopConstructionCost(terrainCostModifier);
    }

    /**
     * Charges the player for a stop at the base terrain cost.
     *
     * @param player player to charge
     * @return {@code true} if money was deducted, {@code false} if funds were insufficient
     */
    public boolean chargeStopConstruction(Player player) {
        return chargeStopConstruction(player, 1.0);
    }

    /**
     * Charges the player for a stop with a terrain modifier.
     *
     * <p>No money is deducted when the player cannot afford the calculated cost.</p>
     *
     * @param player player to charge
     * @param terrainCostModifier positive terrain multiplier applied to the base stop cost
     * @return {@code true} if money was deducted, {@code false} if funds were insufficient
     * @throws IllegalArgumentException if player is {@code null} or modifier is not positive
     */
    public boolean chargeStopConstruction(Player player, double terrainCostModifier) {
        validatePlayer(player);
        double actualCost = calculateStopConstructionCost(terrainCostModifier);
        if (player.getMoney() < actualCost) {
            return false;
        }
        player.spendMoney(actualCost);
        return true;
    }

    /**
     * Calculates the cost of building a road with the supplied terrain multiplier.
     *
     * @param terrainCostModifier positive terrain multiplier
     * @return calculated road construction cost
     * @throws IllegalArgumentException if modifier is not positive
     */
    public double calculateRoadConstructionCost(double terrainCostModifier) {
        validateTerrainModifier(terrainCostModifier);
        return roadConstructionCost * terrainCostModifier;
    }

    /**
     * Calculates the cost of building a garage with the supplied terrain multiplier.
     *
     * @param terrainCostModifier positive terrain multiplier
     * @return calculated garage construction cost
     * @throws IllegalArgumentException if modifier is not positive
     */
    public double calculateGarageConstructionCost(double terrainCostModifier) {
        validateTerrainModifier(terrainCostModifier);
        return garageConstructionCost * terrainCostModifier;
    }

    /**
     * Calculates the cost of building a stop with the supplied terrain multiplier.
     *
     * @param terrainCostModifier positive terrain multiplier
     * @return calculated stop construction cost
     * @throws IllegalArgumentException if modifier is not positive
     */
    public double calculateStopConstructionCost(double terrainCostModifier) {
        validateTerrainModifier(terrainCostModifier);
        return stopConstructionCost * terrainCostModifier;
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
