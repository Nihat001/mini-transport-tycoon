package com.transporttycoon.model.player;

public class Player {
    private double money;

    public Player(double money) {
        this.money = money;
    }

    public double getMoney() {
        return money;
    }

    public void spendMoney(double amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        if (amount > money) {
            throw new IllegalArgumentException("Not enough money");
        }
        money -= amount;
    }

    public void addMoney(double amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        money += amount;
    }

    public boolean isBankrupt() {
        return money < 0;
    }
}