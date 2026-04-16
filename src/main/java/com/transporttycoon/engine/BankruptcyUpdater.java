package com.transporttycoon.engine;

import com.transporttycoon.model.player.Player;

import java.util.function.DoubleConsumer;

/**
 * Monitors the player's finances and triggers game-over once bankruptcy occurs.
 */
public class BankruptcyUpdater implements DoubleConsumer {
    private final Player player;
    private final Runnable onBankruptcy;
    private boolean handled;

    /**
     * Creates a bankruptcy updater.
     *
     * @param player player to monitor
     * @param onBankruptcy callback invoked once when player becomes bankrupt
     */
    public BankruptcyUpdater(Player player, Runnable onBankruptcy) {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
        this.player = player;
        this.onBankruptcy = onBankruptcy;
        this.handled = false;
    }

    /**
     * Checks bankruptcy state on each simulation update.
     *
     * @param deltaSeconds elapsed simulation time in seconds (not used directly)
     */
    @Override
    public void accept(double deltaSeconds) {
        if (handled) {
            return;
        }
        if (!player.isBankrupt()) {
            return;
        }

        handled = true;
        if (onBankruptcy != null) {
            onBankruptcy.run();
        }
    }
}
