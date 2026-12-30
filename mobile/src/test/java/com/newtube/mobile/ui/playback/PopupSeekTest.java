package com.newtube.mobile.ui.playback;

import org.junit.Test;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class PopupSeekTest {
    @Test public void usesConfiguredJumpInBothDirections() {
        for (int step : new int[] {3000, 5000, 10000, 15000, 30000}) {
            assertEquals(60000L + step, PopupSeek.destination(60000, 180000, step, true));
            assertEquals(60000L - step, PopupSeek.destination(60000, 180000, step, false));
        }
    }

    @Test public void clampsAtVideoBoundariesWithoutOverflow() {
        assertEquals(0L, PopupSeek.destination(1000, 90000, 5000, false));
        assertEquals(90000L, PopupSeek.destination(89000, 90000, 10000, true));
        assertEquals(Long.MAX_VALUE, PopupSeek.destination(Long.MAX_VALUE - 2, Long.MAX_VALUE, 10000, true));
    }

    @Test public void invalidTimelineDoesNotJump() {
        assertEquals(4000L, PopupSeek.destination(4000, -1, 10000, true));
        assertEquals(4000L, PopupSeek.destination(4000, 90000, 0, false));
    }

    @Test public void selectsPiPControlsForEachAndroidSlotLimit() {
        assertArrayEquals(new int[] {PopupSeek.SLOT_AUDIO, PopupSeek.SLOT_PREV, PopupSeek.SLOT_SEEK_BACK,
                PopupSeek.SLOT_PLAY_PAUSE, PopupSeek.SLOT_SEEK_FORWARD, PopupSeek.SLOT_NEXT},
                PopupSeek.slots(6, true, false));
        assertArrayEquals(new int[] {PopupSeek.SLOT_PREV, PopupSeek.SLOT_SEEK_BACK,
                PopupSeek.SLOT_PLAY_PAUSE, PopupSeek.SLOT_SEEK_FORWARD, PopupSeek.SLOT_NEXT},
                PopupSeek.slots(5, true, false));
        assertArrayEquals(new int[] {PopupSeek.SLOT_AUDIO, PopupSeek.SLOT_SEEK_BACK,
                PopupSeek.SLOT_PLAY_PAUSE, PopupSeek.SLOT_SEEK_FORWARD, PopupSeek.SLOT_NEXT},
                PopupSeek.slots(5, true, true));
        assertArrayEquals(new int[] {PopupSeek.SLOT_AUDIO, PopupSeek.SLOT_SEEK_BACK,
                PopupSeek.SLOT_PLAY_PAUSE, PopupSeek.SLOT_SEEK_FORWARD},
                PopupSeek.slots(4, true, false));
        assertArrayEquals(new int[] {PopupSeek.SLOT_AUDIO, PopupSeek.SLOT_PREV, PopupSeek.SLOT_PLAY_PAUSE, PopupSeek.SLOT_NEXT},
                PopupSeek.slots(6, false, false));
        assertArrayEquals(new int[] {PopupSeek.SLOT_AUDIO, PopupSeek.SLOT_PREV, PopupSeek.SLOT_PLAY_PAUSE, PopupSeek.SLOT_NEXT},
                PopupSeek.slots(5, false, false));
        assertArrayEquals(new int[] {PopupSeek.SLOT_AUDIO, PopupSeek.SLOT_PREV, PopupSeek.SLOT_PLAY_PAUSE, PopupSeek.SLOT_NEXT},
                PopupSeek.slots(4, false, false));
        assertArrayEquals(new int[] {PopupSeek.SLOT_PREV, PopupSeek.SLOT_PLAY_PAUSE, PopupSeek.SLOT_NEXT},
                PopupSeek.slots(3, false, false));
        assertArrayEquals(new int[] {PopupSeek.SLOT_SEEK_BACK, PopupSeek.SLOT_AUDIO, PopupSeek.SLOT_SEEK_FORWARD},
                PopupSeek.slots(3, true, true));
    }
}
