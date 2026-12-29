package com.newtube.mobile.ui.orvitune;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OrviTuneMusicLockTest {
    @Test
    public void clampsProgressAndAppliesSlideUnlockThreshold() {
        assertEquals(0f, OrviTuneMusicLock.clampProgress(-0.5f), 0.0001f);
        assertEquals(0.5f, OrviTuneMusicLock.clampProgress(0.5f), 0.0001f);
        assertEquals(1f, OrviTuneMusicLock.clampProgress(1.8f), 0.0001f);
        assertFalse(OrviTuneMusicLock.reachedUnlock(0.0f));
        assertFalse(OrviTuneMusicLock.reachedUnlock(0.77f));
        assertTrue(OrviTuneMusicLock.reachedUnlock(0.78f));
        assertTrue(OrviTuneMusicLock.reachedUnlock(1.0f));
        for (int i = 0; i < 10; i++) {
            float[] offset = OrviTuneMusicLock.driftOffsetDp(i);
            assertTrue(Math.abs(offset[0]) <= 3f && Math.abs(offset[1]) <= 3f);
        }
    }
}
