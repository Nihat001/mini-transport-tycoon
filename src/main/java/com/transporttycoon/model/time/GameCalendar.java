package com.transporttycoon.model.time;

/**
 * Tracks in-game date starting from January 1, 1950.
 *
 * <p>Time ratio: 1 game year = {@value #SECONDS_PER_GAME_YEAR} real seconds at 1x simulation speed.
 * The multiplier (1x/2x/4x) is already applied to the {@code deltaSeconds} passed in from the
 * simulation engine, so this class just accumulates the scaled value.</p>
 */
public class GameCalendar {

    /** Number of real seconds (at 1x speed) equal to one full game year. */
    public static final double SECONDS_PER_GAME_YEAR = 60.0;

    /** Days per month (index 1-12; index 0 unused). */
    private static final int[] DAYS_IN_MONTH = {0, 31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};

    private static final double SECONDS_PER_GAME_DAY = SECONDS_PER_GAME_YEAR / 365.0;

    private int year;
    private int month;
    private int day;
    private double accumulatedSeconds;

    /** Creates a new calendar starting at 01.01.1950. */
    public GameCalendar() {
        this(1950, 1, 1);
    }

    /**
     * Creates a calendar restored to a specific date (e.g. from a save file).
     *
     * @param year  the game year
     * @param month the game month (1–12)
     * @param day   the game day (1–28/30/31)
     */
    public GameCalendar(int year, int month, int day) {
        this.year  = year;
        this.month = Math.max(1, Math.min(12, month));
        this.day   = Math.max(1, Math.min(DAYS_IN_MONTH[this.month], day));
        this.accumulatedSeconds = 0.0;
    }

    /**
     * Advances the calendar by the given number of (already-speed-scaled) real seconds.
     *
     * @param deltaSeconds scaled simulation seconds to advance by
     */
    public void advance(double deltaSeconds) {
        accumulatedSeconds += deltaSeconds;
        while (accumulatedSeconds >= SECONDS_PER_GAME_DAY) {
            accumulatedSeconds -= SECONDS_PER_GAME_DAY;
            day++;
            if (day > DAYS_IN_MONTH[month]) {
                day = 1;
                month++;
                if (month > 12) {
                    month = 1;
                    year++;
                }
            }
        }
    }

    /** @return the current game year */
    public int getYear()  { return year; }

    /** @return the current game month (1–12) */
    public int getMonth() { return month; }

    /** @return the current game day (1–28/30/31) */
    public int getDay()   { return day; }

    /** @return formatted date string in {@code MM.dd.yyyy} format, e.g. {@code "01.01.1950"} */
    @Override
    public String toString() {
        return String.format("%02d.%02d.%04d", month, day, year);
    }
}
