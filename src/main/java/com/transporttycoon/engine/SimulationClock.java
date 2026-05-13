package com.transporttycoon.engine;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Tracks the in-game calendar date independently of the JavaFX UI.
 *
 * <h2>Time progression</h2>
 * <ul>
 *   <li>At 1x speed: 1 in-game day advances every {@value #REAL_SECONDS_PER_DAY_AT_1X} real seconds.</li>
 *   <li>At 2x speed: 1 in-game day advances every 2.5 real seconds.</li>
 *   <li>At 4x speed: 1 in-game day advances every 1.25 real seconds.</li>
 * </ul>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * SimulationClock clock = new SimulationClock();
 * SimulationClockUpdateResult result = clock.update(deltaSeconds, speedMultiplier);
 * if (result.yearChanged()) { ... }
 * }</pre>
 *
 * <p>This class is intentionally free of JavaFX dependencies so it can be unit-tested
 * without a running FX toolkit.</p>
 */
public class SimulationClock {

    /**
     * Real seconds required for one in-game day to pass at 1× simulation speed.
     * At 2× speed the effective value halves; at 4× it quarters.
     */
    public static final double REAL_SECONDS_PER_DAY_AT_1X = 5.0;

    /** Starting date for every new game. */
    private static final LocalDate START_DATE = LocalDate.of(1950, 1, 1);

    private static final DateTimeFormatter DISPLAY_FORMATTER =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private LocalDate currentDate;
    /** Fractional progress toward the next in-game day (0.0 inclusive – 1.0 exclusive). */
    private double dayProgress;

    /** Creates a new clock starting at 1 January 1950 with zero day-progress. */
    public SimulationClock() {
        this.currentDate = START_DATE;
        this.dayProgress = 0.0;
    }

    /**
     * Creates a clock restored to a specific point in time (e.g. from a save file).
     *
     * @param currentDate the date to restore to (must not be null)
     * @param dayProgress fractional progress within the current day [0.0, 1.0)
     */
    public SimulationClock(LocalDate currentDate, double dayProgress) {
        if (currentDate == null) {
            throw new IllegalArgumentException("currentDate must not be null");
        }
        this.currentDate = currentDate;
        this.dayProgress = Math.max(0.0, Math.min(dayProgress, 1.0 - Double.MIN_VALUE));
    }

    // -------------------------------------------------------------------------
    // Accessors
    // -------------------------------------------------------------------------

    /** @return the current in-game date */
    public LocalDate getCurrentDate() {
        return currentDate;
    }

    /**
     * @return fractional progress toward the next in-game day, in the range [0.0, 1.0).
     *         Useful for save/load to restore partial-day state.
     */
    public double getDayProgress() {
        return dayProgress;
    }

    /** Resets the clock back to 1 January 1950 with zero day-progress. */
    public void reset() {
        currentDate = START_DATE;
        dayProgress = 0.0;
    }

    // -------------------------------------------------------------------------
    // Update
    // -------------------------------------------------------------------------

    /**
     * Advances the clock by the given real elapsed seconds, scaled by the current speed multiplier.
     *
     * <p>This method intentionally takes <em>raw</em> real delta-seconds and the current speed
     * multiplier, rather than pre-scaled seconds, so the caller does not need to duplicate
     * speed scaling and the clock remains independently testable.
     * When the simulation is paused, pass {@code speedMultiplier = 0} (or simply do not call
     * this method) to stop date progression.</p>
     *
     * @param realDeltaSeconds raw real-time seconds elapsed since the last tick (≥ 0)
     * @param speedMultiplier  current simulation speed (0 = paused, 1 = normal, 2 = fast, 4 = very fast)
     * @return a {@link SimulationClockUpdateResult} describing which calendar boundaries were crossed
     */
    public SimulationClockUpdateResult update(double realDeltaSeconds, double speedMultiplier) {
        if (speedMultiplier <= 0.0 || realDeltaSeconds <= 0.0) {
            return SimulationClockUpdateResult.noChange();
        }

        // Accumulate fractional day progress.
        // dayProgressGained = realDeltaSeconds * speedMultiplier / REAL_SECONDS_PER_DAY_AT_1X
        dayProgress += (realDeltaSeconds * speedMultiplier) / REAL_SECONDS_PER_DAY_AT_1X;

        if (dayProgress < 1.0) {
            return SimulationClockUpdateResult.noChange();
        }

        // One or more whole days have elapsed.
        int wholeDays = (int) dayProgress;
        dayProgress -= wholeDays;   // keep the fractional remainder

        LocalDate oldDate = currentDate;
        currentDate = currentDate.plusDays(wholeDays); // java.time handles month/year rollover

        boolean monthChanged = currentDate.getMonthValue() != oldDate.getMonthValue()
                || currentDate.getYear() != oldDate.getYear();
        boolean yearChanged  = currentDate.getYear() != oldDate.getYear();

        return new SimulationClockUpdateResult(true, monthChanged, yearChanged);
    }

    // -------------------------------------------------------------------------
    // Display
    // -------------------------------------------------------------------------

    /**
     * Returns a human-readable date string suitable for the status bar.
     * Example: {@code "1 Jan 1950"}
     *
     * @return formatted date
     */
    public String getFormattedDate() {
        return currentDate.format(DISPLAY_FORMATTER);
    }
}
