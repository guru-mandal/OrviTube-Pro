package com.newtube.mobile.ui.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class ClipboardLinkPromptTest {
    @Test
    public void parsesYoutubeAndMusicLinks() {
        ClipboardLinkPrompt.Match watch = ClipboardLinkPrompt.parse("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=42s");
        assertNotNull(watch);
        assertEquals("dQw4w9WgXcQ", watch.videoId);
        assertFalse(watch.music);

        ClipboardLinkPrompt.Match music = ClipboardLinkPrompt.parse("Check https://music.youtube.com/watch?v=jNQXAC9IVRw");
        assertNotNull(music);
        assertEquals("jNQXAC9IVRw", music.videoId);
        assertTrue(music.music);

        ClipboardLinkPrompt.Match shortLink = ClipboardLinkPrompt.parse("https://youtu.be/9bZkp7q19f0?si=abc");
        assertNotNull(shortLink);
        assertEquals("9bZkp7q19f0", shortLink.videoId);

        ClipboardLinkPrompt.Match shorts = ClipboardLinkPrompt.parse("https://youtube.com/shorts/abcdefghijk");
        assertNotNull(shorts);
        assertEquals("abcdefghijk", shorts.videoId);

        assertNull(ClipboardLinkPrompt.parse("https://youtube.com/watch?v=dQw4w9WgXcQ123"));
        assertNull(ClipboardLinkPrompt.parse("https://example.com/watch?v=dQw4w9WgXcQ"));
        assertNull(ClipboardLinkPrompt.parse("plain text"));
        assertNull(ClipboardLinkPrompt.parse(""));
        assertNull(ClipboardLinkPrompt.parse(null));
    }

    @Test
    public void toggleDefaultsOnAndCanDisable() {
        android.content.Context context = org.robolectric.RuntimeEnvironment.getApplication();
        assertTrue(ClipboardLinkPrompt.isEnabled(context));
        ClipboardLinkPrompt.setEnabled(context, false);
        assertFalse(ClipboardLinkPrompt.isEnabled(context));
        ClipboardLinkPrompt.setEnabled(context, true);
        assertTrue(ClipboardLinkPrompt.isEnabled(context));
    }
}
