package com.newtube.mobile.ui.orvitune;

import static org.junit.Assert.assertEquals;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class OrviTuneStatsTest {
    @Test
    public void safeDeltaRejectsSeeksAndPausedTicks() {
        assertEquals(0L, OrviTuneStats.safeDelta(1000, 11000, 10000, false));
        assertEquals(0L, OrviTuneStats.safeDelta(10000, 5000, 5000, true));
        assertEquals(0L, OrviTuneStats.safeDelta(1000, 90000, 5000, true)); // seek jump
        assertEquals(10000L, OrviTuneStats.safeDelta(1000, 11000, 10000, true));
        assertEquals(30000L, OrviTuneStats.safeDelta(0, 40000, 40000, true)); // capped
    }

    @Test
    public void formatsDurationsAndRanksTopEntries() throws Exception {
        assertEquals("0m", OrviTuneStats.formatDuration(0));
        assertEquals("< 1m", OrviTuneStats.formatDuration(45000));
        assertEquals("12m", OrviTuneStats.formatDuration(12 * 60_000L));
        assertEquals("2h", OrviTuneStats.formatDuration(120 * 60_000L));
        assertEquals("2h 15m", OrviTuneStats.formatDuration(135 * 60_000L));

        JSONObject map = new JSONObject()
                .put("a", new JSONObject().put("t", "Low").put("a", "X").put("n", 2).put("ms", 1000))
                .put("b", new JSONObject().put("t", "Top").put("a", "Y").put("n", 5).put("ms", 9000));
        List<OrviTuneStats.Entry> top = OrviTuneStats.topEntries(map, true, 1);
        assertEquals(1, top.size());
        assertEquals("Top", top.get(0).label);
        assertEquals("Y", top.get(0).subtitle);
    }
}
