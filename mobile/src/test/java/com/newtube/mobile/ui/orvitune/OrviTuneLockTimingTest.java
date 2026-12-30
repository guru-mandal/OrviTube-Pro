package com.newtube.mobile.ui.orvitune;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OrviTuneLockTimingTest {
    private static final long[] TIMES = {5_000, 8_000, 20_000};
    private static final long[][] WORDS = {{5_000, 5_400, 0, 3}, {6_000, 7_000, 4, 8}};
    private static final long[] ENDS = {7_000, 10_000, -1};

    @Test
    public void findsTheSungLine() {
        assertEquals(-1, OrviTuneLockTiming.lineAt(TIMES, 4_999));
        assertEquals(0, OrviTuneLockTiming.lineAt(TIMES, 5_000));
        assertEquals(1, OrviTuneLockTiming.lineAt(TIMES, 19_999));
        assertEquals(2, OrviTuneLockTiming.lineAt(TIMES, 90_000));
        assertEquals(-1, OrviTuneLockTiming.lineAt(new long[0], 0));
    }

    @Test
    public void fillsAWord() {
        assertEquals(0f, OrviTuneLockTiming.fill(WORDS[1], 5_999), 0);
        assertEquals(0.5f, OrviTuneLockTiming.fill(WORDS[1], 6_500), 0.001f);
        assertEquals(1f, OrviTuneLockTiming.fill(WORDS[1], 7_000), 0);
        assertEquals(1f, OrviTuneLockTiming.fill(new long[]{10, 10, 0, 1}, 10), 0);
        assertEquals(7_000, OrviTuneLockTiming.endOf(WORDS));
        assertEquals(-1, OrviTuneLockTiming.endOf(null));
    }

    @Test
    public void findsBreaks() {
        assertEquals(0, OrviTuneLockTiming.breakStart(TIMES, ENDS, -1));
        assertEquals(-1, OrviTuneLockTiming.breakStart(new long[]{4_000}, new long[]{-1}, -1));
        assertEquals(-1, OrviTuneLockTiming.breakStart(TIMES, ENDS, 0));
        assertEquals(10_000, OrviTuneLockTiming.breakStart(TIMES, ENDS, 1));
        assertEquals(-1, OrviTuneLockTiming.breakStart(TIMES, ENDS, 2));
        assertFalse(OrviTuneLockTiming.inBreak(TIMES, ENDS, 1, 9_999));
        assertTrue(OrviTuneLockTiming.inBreak(TIMES, ENDS, 1, 10_000));
        assertEquals(1f, OrviTuneLockTiming.dotFill(0, 9_000, 4_500, 0), 0);
        assertEquals(0.5f, OrviTuneLockTiming.dotFill(0, 9_000, 4_500, 1), 0.001f);
        assertEquals(0f, OrviTuneLockTiming.dotFill(0, 9_000, 4_500, 2), 0);
    }

    @Test
    public void waitsForTheNextChange() {
        assertEquals(5_200, OrviTuneLockTiming.nextChange(TIMES, ENDS, WORDS, 0, 5_200));
        assertEquals(6_000, OrviTuneLockTiming.nextChange(TIMES, ENDS, WORDS, 0, 5_500));
        assertEquals(8_000, OrviTuneLockTiming.nextChange(TIMES, ENDS, WORDS, 0, 7_000));
        assertEquals(10_000, OrviTuneLockTiming.nextChange(TIMES, ENDS, null, 1, 9_000));
        assertEquals(12_000, OrviTuneLockTiming.nextChange(TIMES, ENDS, null, 1, 12_000));
        assertEquals(Long.MAX_VALUE, OrviTuneLockTiming.nextChange(TIMES, ENDS, null, 2, 21_000));
    }

    @Test
    public void clockNeverStepsBackForASmallError() {
        OrviTuneLockTiming.Clock clock = new OrviTuneLockTiming.Clock();
        assertTrue(clock.report(1_000, true, 0));
        assertEquals(1_250, clock.now(250));
        assertFalse(clock.report(1_150, true, 250));
        assertEquals(1_250, clock.now(250));
        assertTrue(clock.now(350) >= 1_250);
        assertTrue(clock.report(1_200, false, 350));
        assertTrue(clock.now(5_000) >= 1_250);
        assertTrue(clock.report(200, false, 5_000));
        assertEquals(200, clock.now(6_000));
    }

    @Test
    public void clockLearnsASlowedSong() {
        OrviTuneLockTiming.Clock clock = new OrviTuneLockTiming.Clock();
        for (int up = 0; up <= 20_000; up += 250) clock.report((long) (up * 0.8), true, up);
        assertEquals(16_100, clock.now(20_125), 15);
    }
}
