package com.transporttycoon.engine;

/**
 * Controls simulation speed by applying a validated multiplier to tick delta.
 */
public class SimulationSpeedController {
    private volatile int speedMultiplier = 1;

    /**
     * Sets the speed multiplier.
     *
     * @param speedMultiplier supported values are 1, 2, and 4
     */
    public void setSpeedMultiplier(int speedMultiplier) {
        if (speedMultiplier != 1 && speedMultiplier != 2 && speedMultiplier != 4) {
            throw new IllegalArgumentException("Speed multiplier must be 1, 2, or 4");
        }
        this.speedMultiplier = speedMultiplier;
    }

    /**
     * Returns the active speed multiplier.
     */
    public int getSpeedMultiplier() {
        return speedMultiplier;
    }

    /**
     * Scales a simulation delta based on the active speed multiplier.
     *
     * @param deltaSeconds raw delta in seconds
     * @return scaled delta in seconds
     */
    public double scaleDelta(double deltaSeconds) {
        return deltaSeconds * speedMultiplier;
    }
}