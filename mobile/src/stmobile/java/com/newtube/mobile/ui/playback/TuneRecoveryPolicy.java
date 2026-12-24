package com.newtube.mobile.ui.playback;

/** Bounded retries for optional cover and lyrics loads, independent of playback. */
final class TuneRecoveryPolicy {
    static final long COVER_RETRY_MS = 6000L;
    static final long LYRICS_RETRY_MS = 8000L;

    private TuneRecoveryPolicy() {}

    static boolean coverAttempt(int attempts, long retryAt, long now) {
        return attempts == 0 || attempts == 1 && retryAt > 0 && now >= retryAt;
    }

    static boolean lyricsMiss(boolean missing, boolean retried, long retryAt, long now) {
        return missing && !retried && retryAt > 0 && now >= retryAt;
    }
}
