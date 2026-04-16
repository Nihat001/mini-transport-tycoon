package com.transporttycoon.engine;

import com.transporttycoon.model.player.Player;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BankruptcyUpdaterTest {

    @Test
    void constructorShouldRejectNullPlayer() {
        assertThrows(IllegalArgumentException.class, () -> new BankruptcyUpdater(null, null));
    }

    @Test
    void callbackShouldNotRunWhenPlayerIsNotBankrupt() {
        Player player = new Player(100);
        AtomicInteger callbackCount = new AtomicInteger();
        BankruptcyUpdater updater = new BankruptcyUpdater(player, callbackCount::incrementAndGet);

        updater.accept(1.0);

        assertEquals(0, callbackCount.get());
    }

    @Test
    void callbackShouldRunOnceWhenPlayerBecomesBankrupt() {
        Player player = new Player(1.0);
        AtomicInteger callbackCount = new AtomicInteger();
        BankruptcyUpdater updater = new BankruptcyUpdater(player, callbackCount::incrementAndGet);

        updater.accept(1.0);
        player.spendMoney(1.0);
        updater.accept(1.0);
        updater.accept(1.0);

        assertEquals(1, callbackCount.get());
    }

    @Test
    void callbackCanBeNullWhenUsingUpdaterOnlyForPolling() {
        Player player = new Player(0.0);
        BankruptcyUpdater updater = new BankruptcyUpdater(player, null);

        updater.accept(1.0);
        updater.accept(1.0);

        assertEquals(0.0, player.getMoney(), 1e-9);
    }
}
