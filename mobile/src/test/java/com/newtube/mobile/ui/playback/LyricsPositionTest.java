package com.newtube.mobile.ui.playback;

import static org.junit.Assert.assertEquals;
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
}
