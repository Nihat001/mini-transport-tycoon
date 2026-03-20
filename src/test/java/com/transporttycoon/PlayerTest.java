package com.transporttycoon;

import com.transporttycoon.model.player.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class PlayerTest {

    @Test
    void addMoneyShouldIncreaseBalance() {
        Player player = new Player(100);
        player.addMoney(50);
        assertEquals(150, player.getMoney());
    }
}