package com.newtube.mobile.ui.playback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class CommentGifPickerTest {
    @Test
    public void parsesRawIdAndTenorViewUrls() {
        assertEquals("11247946706619467090", CommentGifPicker.parseTenorId("11247946706619467090"));
        assertEquals("11247946706619467090",
                CommentGifPicker.parseTenorId("https://tenor.com/view/cat-funny-gif-11247946706619467090"));
        assertEquals("11247946706619467090",
                CommentGifPicker.parseTenorId("https://tenor.com/en-GB/view/cat-11247946706619467090?utm_source=x"));
        assertNull(CommentGifPicker.parseTenorId("https://giphy.com/gifs/abc-123"));
        assertNull(CommentGifPicker.parseTenorId("not-an-id"));
        assertNull(CommentGifPicker.parseTenorId(""));
        assertNull(CommentGifPicker.parseTenorId(null));
    }

    @Test
    public void parsesTenorV2ResultsAndFiltersBadEntries() throws Exception {
        String json = "{\"results\":["
                + "{\"id\":\"123456\",\"content_description\":\"Happy cat\",\"media_formats\":{\"tinygif\":{\"url\":\"https://media.tenor.com/a.gif\"}}},"
                + "{\"id\":\"bad\",\"media_formats\":{\"tinygif\":{\"url\":\"https://media.tenor.com/b.gif\"}}},"
                + "{\"id\":\"7890\",\"media_formats\":{\"gif\":{\"url\":\"http://insecure.example/c.gif\"}}}"
                + "]}";
        List<CommentGifPicker.Gif> gifs = CommentGifPicker.parseResults(json);
        assertEquals(1, gifs.size());
        assertEquals("123456", gifs.get(0).id);
        assertEquals("https://media.tenor.com/a.gif", gifs.get(0).previewUrl);
        assertEquals("Happy cat", gifs.get(0).title);
    }
}
