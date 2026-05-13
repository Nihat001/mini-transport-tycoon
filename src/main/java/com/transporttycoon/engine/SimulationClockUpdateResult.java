package com.transporttycoon.engine;

/**
 * Result returned by {@link SimulationClock#update} describing calendar
 * boundary crossings that occurred during that tick.
 *
 * <p>All booleans are cumulative: {@code monthChanged} implies {@code dayChanged};
 * {@code yearChanged} implies both {@code dayChanged} and {@code monthChanged}.</p>
 */
public record SimulationClockUpdateResult(
        boolean dayChanged,
        boolean monthChanged,
        boolean yearChanged) {

    /** Singleton representing a tick where no calendar boundary was crossed. */
    private static final SimulationClockUpdateResult NO_CHANGE =
            new SimulationClockUpdateResult(false, false, false);

    /** Returns a result where no calendar boundary was crossed. */
    public static SimulationClockUpdateResult noChange() {
        return NO_CHANGE;
    }
}
