package com.newtube.mobile.ui.playback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class LyricsPositionTest {
    @Test public void handlesSeekingAndRepeatedTimestamps() {
        long[] times = {1_000, 2_000, 2_000, 5_000};
        assertEquals(-1, Lyrics.lineAt(new long[0], 3_000));
        assertEquals(-1, Lyrics.lineAt(times, 999));
        assertEquals(0, Lyrics.lineAt(times, 1_000));
        assertEquals(2, Lyrics.lineAt(times, 2_000));
        assertEquals(2, Lyrics.lineAt(times, 4_999));
        assertEquals(3, Lyrics.lineAt(times, 5_000));
        assertEquals(0, Lyrics.lineAt(times, 1_500));
    }
    @Test public void rejectsInvalidOrPlainTiming() {
        assertFalse(Lyrics.usableTiming(null));
        assertFalse(Lyrics.usableTiming(new long[] {0, 0, 0}));
        assertTrue(Lyrics.usableTiming(new long[] {0, 2_000, 5_000}));
    }

    @Test public void parsesIndentedAndBomStampedLines() {
        Lyrics lyrics = Lyrics.parseLrc("\uFEFF [00:01.00] First\n  [00:04.50] Second", "", "", "test");
        assertEquals(2, lyrics.lines.size());
        assertEquals(1, Lyrics.lineAt(lyrics.times, 4_500));
    }
}
