package com.newtube.mobile.ui.channel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class ChannelFiltersTest {
    private static Video make(String id, float pct, String badge) {
        Video v = new Video();
        v.videoId = id;
        v.percentWatched = pct;
        v.badge = badge;
        return v;
    }

    @Test
    public void filtersWatchedAndUnwatchedAndMembers() {
        List<Video> items = Arrays.asList(
                make("a", 0f, ""),
                make("b", 92f, ""),
                make("c", 10f, "Members only"),
                make("d", 100f, "Members first")
        );

        assertEquals(4, ChannelFilters.apply(items, ChannelFilters.ALL, false).size());
        assertEquals(2, ChannelFilters.apply(items, ChannelFilters.ALL, true).size());
        assertEquals(2, ChannelFilters.apply(items, ChannelFilters.UNWATCHED, false).size());
        assertEquals(1, ChannelFilters.apply(items, ChannelFilters.UNWATCHED, true).size());
        assertEquals(2, ChannelFilters.apply(items, ChannelFilters.WATCHED, false).size());
        assertEquals(1, ChannelFilters.apply(items, ChannelFilters.WATCHED, true).size());
        assertTrue(ChannelFilters.isMembersOnly(items.get(2)));
        assertFalse(ChannelFilters.isMembersOnly(items.get(0)));
    }
}
