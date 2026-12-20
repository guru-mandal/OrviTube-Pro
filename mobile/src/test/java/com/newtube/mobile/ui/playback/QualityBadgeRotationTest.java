package com.newtube.mobile.ui.playback;

import org.junit.Test;
import static org.junit.Assert.*;

public class QualityBadgeRotationTest {
    @Test public void phoneAlternatesEveryFiveSeconds() {
        QualityBadgeRotation badge = new QualityBadgeRotation();
        assertTrue(badge.routeChanged(0, "Phone", false, 100));
        assertFalse(badge.showingDevice());
        assertFalse(badge.advance(5_099));
        assertTrue(badge.advance(5_100));
        assertTrue(badge.showingDevice());
        assertTrue(badge.advance(10_100));
        assertFalse(badge.showingDevice());
    }

    @Test public void connectionAndDisconnectionShowNewRouteImmediately() {
        QualityBadgeRotation badge = new QualityBadgeRotation();
        badge.routeChanged(0, "Phone", false, 0);
        assertTrue(badge.routeChanged(4, "Headset", true, 1_000));
        assertTrue(badge.showingDevice());
        assertFalse(badge.routeChanged(4, "Headset", true, 2_000));
        assertFalse(badge.advance(5_999));
        assertTrue(badge.advance(6_000));
        assertFalse(badge.showingDevice());
        assertTrue(badge.routeChanged(0, "Phone", false, 7_000));
        assertTrue(badge.showingDevice());
    }

    @Test public void reopeningResetsRotationAndRecognizesExistingExternalRoute() {
        QualityBadgeRotation badge = new QualityBadgeRotation();
        badge.routeChanged(0, "Phone", false, 0);
        badge.advance(5_000);
        badge.reset();
        assertFalse(badge.showingDevice());
        assertFalse(badge.advance(12_000));
        assertTrue(badge.routeChanged(3, "USB DAC", true, 12_000));
        assertTrue(badge.showingDevice());
    }
}
