package com.transporttycoon;

import com.transporttycoon.model.player.Player;
import com.transporttycoon.model.vehicle.VehicleType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class PlayerTest {

    @Test
    void addMoneyShouldIncreaseBalance() {
        Player player = new Player(100);
        player.addMoney(50);
        assertEquals(150, player.getMoney());
    }

    @Test
    void spendMoneyShouldDecreaseBalance() {
        Player player = new Player(100);
        player.spendMoney(30);

        assertEquals(70, player.getMoney());
    }

    @Test
    void vehiclePurchaseCostShouldBeDeductedFromBalance() {
        Player player = new Player(1000);
        player.spendMoney(VehicleType.TRUCK.getPurchaseCost());

        assertEquals(500, player.getMoney());
    }

    @Test
    void playerShouldRejectNegativeStartingMoney() {
        assertThrows(IllegalArgumentException.class, () -> new Player(-1));
    }

    @Test
    void playerShouldRejectNegativeTransactions() {
        Player player = new Player(100);

        assertThrows(IllegalArgumentException.class, () -> player.addMoney(-1));
        assertThrows(IllegalArgumentException.class, () -> player.spendMoney(-1));
    }

    @Test
    void playerShouldNotBeBankruptWhenBalanceIsPositive() {
        Player player = new Player(100);

        assertFalse(player.isBankrupt());
    }

    @Test
    void playerShouldBeBankruptWhenBalanceIsZero() {
        Player player = new Player(1);
        player.spendMoney(1);

        assertTrue(player.isBankrupt());
    }
}
