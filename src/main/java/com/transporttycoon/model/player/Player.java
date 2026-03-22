package com.transporttycoon.model.player;

/**
 * Represents the human player and their current finances.
 */
public class Player {
    private double money;

    /**
     * Creates a player with the given starting money.
     *
     * @param money the initial balance
     * @throws IllegalArgumentException if the starting money is negative
     */
    public Player(double money) {
        if (money < 0) {
            throw new IllegalArgumentException("Money cannot be negative");
        }
        this.money = money;
    }

    /**
     * Returns the player's current money balance.
     *
     * @return the current money balance
     */
    public double getMoney() {
        return money;
    }

    /**
     * Removes money from the player's balance.
     *
     * @param amount the amount to spend
     * @throws IllegalArgumentException if the amount is negative or greater than the available balance
     */
    public void spendMoney(double amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        if (amount > money) {
            throw new IllegalArgumentException("Not enough money");
        }
        money -= amount;
    }

    /**
     * Adds money to the player's balance.
     *
     * @param amount the amount to add
     * @throws IllegalArgumentException if the amount is negative
     */
    public void addMoney(double amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        money += amount;
    }

    /**
     * Checks whether the player has no remaining money.
     *
     * @return {@code true} when the balance is zero or below, otherwise {@code false}
     */
    public boolean isBankrupt() {
        return money <= 0;
    }
}