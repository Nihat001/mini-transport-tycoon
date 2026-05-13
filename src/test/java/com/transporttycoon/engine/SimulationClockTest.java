package com.transporttycoon.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SimulationClockTest {

    private SimulationClock clock;

    @BeforeEach
    void setUp() {
        clock = new SimulationClock();
    }

    // -------------------------------------------------------------------------
    // Initial state
    // -------------------------------------------------------------------------

    @Test
    void startsAt1950January1() {
        assertEquals(LocalDate.of(1950, 1, 1), clock.getCurrentDate());
    }

    @Test
    void initialDayProgressIsZero() {
        assertEquals(0.0, clock.getDayProgress(), 1e-10);
    }

    // -------------------------------------------------------------------------
    // Pause / speed-zero behaviour
    // -------------------------------------------------------------------------

    @Test
    void doesNotAdvanceWhenSpeedIsZero() {
        SimulationClockUpdateResult result = clock.update(5.0, 0.0);
        assertEquals(LocalDate.of(1950, 1, 1), clock.getCurrentDate());
        assertFalse(result.dayChanged());
        assertFalse(result.monthChanged());
        assertFalse(result.yearChanged());
    }

    @Test
    void doesNotAdvanceWhenDeltaIsZero() {
        SimulationClockUpdateResult result = clock.update(0.0, 1.0);
        assertEquals(LocalDate.of(1950, 1, 1), clock.getCurrentDate());
        assertFalse(result.dayChanged());
    }

    @Test
    void doesNotAdvanceWhenDeltaIsNegative() {
        SimulationClockUpdateResult result = clock.update(-1.0, 1.0);
        assertEquals(LocalDate.of(1950, 1, 1), clock.getCurrentDate());
        assertFalse(result.dayChanged());
    }

    // -------------------------------------------------------------------------
    // Normal-speed progression
    // -------------------------------------------------------------------------

    @Test
    void advancesOneDayAfterFiveSecondsAt1xSpeed() {
        SimulationClockUpdateResult result = clock.update(5.0, 1.0);
        assertEquals(LocalDate.of(1950, 1, 2), clock.getCurrentDate());
        assertTrue(result.dayChanged());
        assertFalse(result.monthChanged());
        assertFalse(result.yearChanged());
    }

    @Test
    void doesNotAdvanceDayBeforeFiveSecondsAt1xSpeed() {
        clock.update(4.9, 1.0);
        assertEquals(LocalDate.of(1950, 1, 1), clock.getCurrentDate());
    }

    // -------------------------------------------------------------------------
    // Speed multiplier variations
    // -------------------------------------------------------------------------

    @Test
    void advancesOneDayAfterTwoPointFiveSecondsAt2xSpeed() {
        SimulationClockUpdateResult result = clock.update(2.5, 2.0);
        assertEquals(LocalDate.of(1950, 1, 2), clock.getCurrentDate());
        assertTrue(result.dayChanged());
    }

    @Test
    void advancesOneDayAfterOnePointTwoFiveSecondsAt4xSpeed() {
        SimulationClockUpdateResult result = clock.update(1.25, 4.0);
        assertEquals(LocalDate.of(1950, 1, 2), clock.getCurrentDate());
        assertTrue(result.dayChanged());
    }

    // -------------------------------------------------------------------------
    // Multiple days from a large delta
    // -------------------------------------------------------------------------

    @Test
    void handlesMultipleDaysFromLargeDelta() {
        // 50 real seconds at 1x = 10 game days
        clock.update(50.0, 1.0);
        assertEquals(LocalDate.of(1950, 1, 11), clock.getCurrentDate());
    }

    @Test
    void handlesVeryLargeDeltaSpanningMonthsAndYears() {
        // 365 days at 1x = 365 × 5 = 1825 real seconds
        clock.update(1825.0, 1.0);
        assertEquals(LocalDate.of(1951, 1, 1), clock.getCurrentDate());
    }

    // -------------------------------------------------------------------------
    // Month-change detection
    // -------------------------------------------------------------------------

    @Test
    void detectsMonthChangeFromJanuaryToFebruary() {
        // Advance to 1950-01-31
        clock = new SimulationClock(LocalDate.of(1950, 1, 31), 0.0);
        // One full day at 1x
        SimulationClockUpdateResult result = clock.update(5.0, 1.0);
        assertEquals(LocalDate.of(1950, 2, 1), clock.getCurrentDate());
        assertTrue(result.dayChanged());
        assertTrue(result.monthChanged());
        assertFalse(result.yearChanged());
    }

    @Test
    void doesNotReportMonthChangedWhenWithinSameMonth() {
        SimulationClockUpdateResult result = clock.update(5.0, 1.0); // Jan 1 → Jan 2
        assertTrue(result.dayChanged());
        assertFalse(result.monthChanged());
    }

    // -------------------------------------------------------------------------
    // Year-change detection
    // -------------------------------------------------------------------------

    @Test
    void detectsYearChangeFromDecemberToJanuary() {
        clock = new SimulationClock(LocalDate.of(1950, 12, 31), 0.0);
        SimulationClockUpdateResult result = clock.update(5.0, 1.0);
        assertEquals(LocalDate.of(1951, 1, 1), clock.getCurrentDate());
        assertTrue(result.dayChanged());
        assertTrue(result.monthChanged());
        assertTrue(result.yearChanged());
    }

    @Test
    void doesNotReportYearChangedWhenWithinSameYear() {
        SimulationClockUpdateResult result = clock.update(5.0, 1.0); // Jan 1 → Jan 2
        assertFalse(result.yearChanged());
    }

    // -------------------------------------------------------------------------
    // Day-progress accumulation
    // -------------------------------------------------------------------------

    @Test
    void accumulatesPartialDayProgressAcrossMultipleTicks() {
        clock.update(2.5, 1.0); // 0.5 days
        clock.update(2.5, 1.0); // another 0.5 days → total 1.0 → day flips
        assertEquals(LocalDate.of(1950, 1, 2), clock.getCurrentDate());
    }

    @Test
    void dayProgressRemainsCorrectAfterDayFlip() {
        // 7.5 seconds at 1x = 1.5 days → 1 day advanced, 0.5 progress remaining
        clock.update(7.5, 1.0);
        assertEquals(LocalDate.of(1950, 1, 2), clock.getCurrentDate());
        assertEquals(0.5, clock.getDayProgress(), 1e-9);
    }

    // -------------------------------------------------------------------------
    // Reset
    // -------------------------------------------------------------------------

    @Test
    void resetRestoresStartDateAndClearsProgress() {
        clock.update(100.0, 1.0);
        clock.reset();
        assertEquals(LocalDate.of(1950, 1, 1), clock.getCurrentDate());
        assertEquals(0.0, clock.getDayProgress(), 1e-10);
    }

    // -------------------------------------------------------------------------
    // Formatted display
    // -------------------------------------------------------------------------

    @Test
    void formattedDateMatchesExpectedPattern() {
        String formatted = clock.getFormattedDate();
        assertEquals("1 Jan 1950", formatted);
    }

    @Test
    void formattedDateUpdatesAfterAdvancing() {
        clock.update(5.0, 1.0); // → Jan 2
        assertEquals("2 Jan 1950", clock.getFormattedDate());
    }

    // -------------------------------------------------------------------------
    // Restore constructor
    // -------------------------------------------------------------------------

    @Test
    void restoreConstructorPreservesDateAndProgress() {
        LocalDate savedDate = LocalDate.of(1952, 6, 15);
        double savedProgress = 0.75;
        SimulationClock restored = new SimulationClock(savedDate, savedProgress);
        assertEquals(savedDate, restored.getCurrentDate());
        assertEquals(savedProgress, restored.getDayProgress(), 1e-10);
    }

    // -------------------------------------------------------------------------
    // No-change result has correct values
    // -------------------------------------------------------------------------

    @Test
    void noChangeResultHasAllFalse() {
        SimulationClockUpdateResult noChange = SimulationClockUpdateResult.noChange();
        assertFalse(noChange.dayChanged());
        assertFalse(noChange.monthChanged());
        assertFalse(noChange.yearChanged());
        assertNotNull(noChange);
    }
}
