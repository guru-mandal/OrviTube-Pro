package com.newtube.mobile.player;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class QualityBadgeStyleTest {
    @Test
    public void keepsNumericLabelsInResolutionMode() {
        assertEquals("1080p", QualityBadgeStyle.format("1080p", QualityBadgeStyle.STYLE_RESOLUTION));
        assertEquals("1080p60", QualityBadgeStyle.format("1080p60", QualityBadgeStyle.STYLE_RESOLUTION));
        assertEquals("2160p60 HDR", QualityBadgeStyle.format("2160p60 HDR", QualityBadgeStyle.STYLE_RESOLUTION));
    }

    @Test
    public void convertsToShortBadgesInFhdMode() {
        assertEquals("8K", QualityBadgeStyle.format("4320p", QualityBadgeStyle.STYLE_SHORT_BADGE));
        assertEquals("4K", QualityBadgeStyle.format("2160p", QualityBadgeStyle.STYLE_SHORT_BADGE));
        assertEquals("4K60 HDR", QualityBadgeStyle.format("2160p60 HDR", QualityBadgeStyle.STYLE_SHORT_BADGE));
        assertEquals("QHD", QualityBadgeStyle.format("1440p", QualityBadgeStyle.STYLE_SHORT_BADGE));
        assertEquals("FHD", QualityBadgeStyle.format("1080p", QualityBadgeStyle.STYLE_SHORT_BADGE));
        assertEquals("FHD60", QualityBadgeStyle.format("1080p60", QualityBadgeStyle.STYLE_SHORT_BADGE));
        assertEquals("HD", QualityBadgeStyle.format("720p", QualityBadgeStyle.STYLE_SHORT_BADGE));
        assertEquals("SD", QualityBadgeStyle.format("480p", QualityBadgeStyle.STYLE_SHORT_BADGE));
        assertEquals("360p", QualityBadgeStyle.format("360p", QualityBadgeStyle.STYLE_SHORT_BADGE));
        assertEquals("240p", QualityBadgeStyle.format("240p", QualityBadgeStyle.STYLE_SHORT_BADGE));
        assertEquals("144p", QualityBadgeStyle.format("144p", QualityBadgeStyle.STYLE_SHORT_BADGE));
    }
}
