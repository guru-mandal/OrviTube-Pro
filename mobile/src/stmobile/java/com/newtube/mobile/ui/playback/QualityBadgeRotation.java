package com.newtube.mobile.ui.playback;

/** Five-second alternation policy; the visible player supplies monotonic time. */
final class QualityBadgeRotation {
    private static final long PERIOD_MS = 5_000;
    private boolean initialized;
    private int routeId;
    private String routeName;
    private boolean external;
    private boolean showingDevice;
    private long changedAt;

    void reset() { initialized = false; showingDevice = false; }

    boolean routeChanged(int id, String name, boolean isExternal, long now) {
        if (initialized && routeId == id && java.util.Objects.equals(routeName, name)
                && external == isExternal) return false;
        boolean previouslyInitialized = initialized;
        initialized = true;
        routeId = id;
        routeName = name;
        external = isExternal;
        showingDevice = previouslyInitialized || isExternal;
        changedAt = now;
        return true;
    }

    boolean advance(long now) {
        if (!initialized || now - changedAt < PERIOD_MS) return false;
        showingDevice = !showingDevice;
        changedAt = now;
        return true;
    }

    boolean showingDevice() { return showingDevice; }
}
