package com.newtube.mobile.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class AltStreamFallbackTest {
    @Test
    public void normalizesAndValidatesUrls() {
        assertEquals("https://inv.example.org", AltStreamFallback.normalizeBaseUrl(" https://inv.example.org/// "));
        assertEquals("http://localhost:8080", AltStreamFallback.normalizeBaseUrl("http://localhost:8080/"));
        assertEquals("", AltStreamFallback.normalizeBaseUrl("inv.example.org"));
        assertEquals("", AltStreamFallback.normalizeBaseUrl("   "));
    }

    @Test
    public void buildsInvidiousAndPipedEndpoints() {
        assertEquals("https://inv.example.org/api/v1/videos/abc123",
                AltStreamFallback.buildApiUrl("https://inv.example.org/", AltStreamFallback.TYPE_INVIDIOUS, "abc123"));
        assertEquals("https://piped.example.org/streams/abc123",
                AltStreamFallback.buildApiUrl("https://piped.example.org", AltStreamFallback.TYPE_PIPED, "abc123"));
        assertNull(AltStreamFallback.buildApiUrl("invalid", AltStreamFallback.TYPE_INVIDIOUS, "abc123"));
    }

    @Test
    public void extractsInvidiousAndPipedStreamUrls() {
        String invJson = "{\"formatStreams\":[{\"url\":\"https://cdn/360.mp4\"},{\"url\":\"https://cdn/720.mp4\"}]}";
        assertEquals("https://cdn/720.mp4",
                AltStreamFallback.extractStreamUrl(invJson, AltStreamFallback.TYPE_INVIDIOUS));

        String pipedHls = "{\"hls\":\"https://piped/master.m3u8\"}";
        assertEquals("https://piped/master.m3u8",
                AltStreamFallback.extractStreamUrl(pipedHls, AltStreamFallback.TYPE_PIPED));

        String pipedMuxed = "{\"videoStreams\":[{\"videoOnly\":true,\"url\":\"https://bad\"},{\"videoOnly\":false,\"url\":\"https://good/mp4\"}]}";
        assertEquals("https://good/mp4",
                AltStreamFallback.extractStreamUrl(pipedMuxed, AltStreamFallback.TYPE_PIPED));
    }
}
