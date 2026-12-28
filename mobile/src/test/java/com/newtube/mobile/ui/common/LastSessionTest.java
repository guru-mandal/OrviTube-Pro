package com.newtube.mobile.ui.common;

import static org.junit.Assert.*;
import android.app.Application;
import android.content.Context;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE, application = Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class LastSessionTest {
    @Test public void restoreIsOptInAndOnlyClaimsOnce() {
        Context c = RuntimeEnvironment.getApplication();
        LastSession.setEnabled(c, false);
        LastSession.saveTube(c, 42);
        assertFalse(c.getSharedPreferences("orvi_last_session", 0).contains("tube"));
        LastSession.setEnabled(c, true);
        LastSession.saveTube(c, 42);
        LastSession.saveTune(c, 2);
        LastSession.armLauncher();
        LastSession.saveTube(c, 0);
        LastSession.Snapshot s = LastSession.claim(c);
        assertNotNull(s);
        assertTrue(s.tune);
        assertEquals(2, s.tab);
        assertNull(LastSession.claim(c));
        LastSession.clear(c);
        assertTrue(LastSession.enabled(c));
        assertFalse(c.getSharedPreferences("orvi_last_session", 0).contains("tune"));
    }
    @Test public void searchAndShortsNeverRestore() {
        assertFalse(LastSession.validTab(-1, 9, 10));
        assertFalse(LastSession.validTab(9, 9, 10));
        assertFalse(LastSession.validTab(10, 9, 10));
        assertTrue(LastSession.validTab(2, 9, 10));
    }
}
