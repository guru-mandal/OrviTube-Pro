package com.newtube.mobile.ui.playback;

import org.junit.Test;
import static org.junit.Assert.*;

public class TuneRecoveryPolicyTest {
    @Test public void coverFirstAttemptAndOneDelayedRetry() {
        assertTrue(TuneRecoveryPolicy.coverAttempt(0, 0, 100));
        assertFalse(TuneRecoveryPolicy.coverAttempt(1, 0, 100));
        assertFalse(TuneRecoveryPolicy.coverAttempt(1, 200, 199));
        assertTrue(TuneRecoveryPolicy.coverAttempt(1, 200, 200));
        assertFalse(TuneRecoveryPolicy.coverAttempt(2, 200, 400));
    }

    @Test public void lyricsOnlyRetryMissingResultOnce() {
        assertFalse(TuneRecoveryPolicy.lyricsMiss(true, false, 0, 100));
        assertFalse(TuneRecoveryPolicy.lyricsMiss(true, false, 200, 199));
        assertTrue(TuneRecoveryPolicy.lyricsMiss(true, false, 200, 200));
        assertFalse(TuneRecoveryPolicy.lyricsMiss(false, false, 200, 300));
        assertFalse(TuneRecoveryPolicy.lyricsMiss(true, true, 200, 300));
    }
}
