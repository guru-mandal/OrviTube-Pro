package com.newtube.mobile.ui.playback;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Ensures Up next filters stay visible between their original spot and the list's end. */
public class PinnedChipsTest {
    @Test
    public void chipsStayInSightBetweenTheirPlaceAndTheListsEnd() {
        assertEquals(0, WatchLook.pinnedOffset(true, 300, 900, 4000));
        assertEquals(0, WatchLook.pinnedOffset(true, 900, 900, 4000));
        assertEquals(600, WatchLook.pinnedOffset(true, 1500, 900, 4000));
        assertEquals(4000, WatchLook.pinnedOffset(true, 6000, 900, 4000));
        assertEquals(0, WatchLook.pinnedOffset(true, 1500, 900, 0));
        assertEquals(0, WatchLook.pinnedOffset(false, 1500, 900, 4000));
        assertEquals(0f, WatchLook.docked(0, 100), 0.001f);
        assertEquals(1f, WatchLook.docked(100, 100), 0.001f);
        assertEquals(1f, WatchLook.docked(250, 100), 0.001f);
    }
}
