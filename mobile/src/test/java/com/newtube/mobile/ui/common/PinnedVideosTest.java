package com.newtube.mobile.ui.common;

import static org.junit.Assert.*;
import android.app.Application;
import android.content.Context;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE, application = Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class PinnedVideosTest {
    @Test public void pinsPersistInOrderAndToggleWithoutDuplicates() {
        Context c = RuntimeEnvironment.getApplication();
        c.getSharedPreferences("orvi_pinned_videos", Context.MODE_PRIVATE).edit().clear().commit();
        Video first = Video.from("firstvideo1");
        first.title = "First";
        first.author = "Channel";
        Video second = Video.from("secondvideo");
        second.title = "Second";
        second.author = "Channel";
        assertTrue(PinnedVideos.toggle(c, first));
        assertTrue(PinnedVideos.toggle(c, second));
        List<Video> saved = PinnedVideos.videos(PinnedVideos.snapshot(c));
        assertEquals(2, saved.size());
        assertEquals(second.videoId, saved.get(0).videoId);
        assertEquals(first.videoId, saved.get(1).videoId);
        assertTrue(PinnedVideos.contains(c, first.videoId));
        assertFalse(PinnedVideos.toggle(c, first));
        assertFalse(PinnedVideos.contains(c, first.videoId));
        assertEquals(1, PinnedVideos.videos(PinnedVideos.snapshot(c)).size());
    }
}
