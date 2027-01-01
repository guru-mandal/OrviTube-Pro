package com.newtube.mobile.ui.playback;

import static org.junit.Assert.assertEquals;

import com.newtube.mobile.player.PlaybackDataSaver;

import org.junit.Test;

public class PlayerEnhancementsTest {
    @Test
    public void rewindThresholdsMatchExpectedRanges() {
        assertEquals(0L, RewindOnResume.rewindMsForPause(0L));
        assertEquals(0L, RewindOnResume.rewindMsForPause(59_000L));
        assertEquals(2_000L, RewindOnResume.rewindMsForPause(60_000L));
        assertEquals(4_000L, RewindOnResume.rewindMsForPause(3 * 60_000L));
        assertEquals(5_000L, RewindOnResume.rewindMsForPause(10 * 60_000L));
    }

    @Test
    public void targetPositionClampsToZero() {
        assertEquals(0L, RewindOnResume.targetPositionMs(1_500L, 10 * 60_000L));
        assertEquals(16_000L, RewindOnResume.targetPositionMs(20_000L, 4 * 60_000L));
    }

    @Test
    public void shareUrlAddsStartTimeOnlyWhenRequested() {
        assertEquals("https://youtu.be/abc123", ShareVideoSheet.buildUrl("abc123", 120, false));
        assertEquals("https://youtu.be/abc123?t=120", ShareVideoSheet.buildUrl("abc123", 120, true));
        assertEquals("https://youtu.be/abc123", ShareVideoSheet.buildUrl("abc123", 0, true));
    }

    @Test
    public void cap30FpsLimitsAutoFrameRate() {
        PlaybackDataSaver.sCap30Fps = false;
        assertEquals(Integer.MAX_VALUE, PlaybackDataSaver.maxFrameRateForAuto(0f));
        assertEquals(61, PlaybackDataSaver.maxFrameRateForAuto(60f));

        PlaybackDataSaver.sCap30Fps = true;
        assertEquals(31, PlaybackDataSaver.maxFrameRateForAuto(0f));
        assertEquals(31, PlaybackDataSaver.maxFrameRateForAuto(60f));
        assertEquals(25, PlaybackDataSaver.maxFrameRateForAuto(24f));
        PlaybackDataSaver.sCap30Fps = false;
    }
}
