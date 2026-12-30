package com.newtube.mobile.ui.playback;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;
import android.text.TextUtils;

import androidx.annotation.Nullable;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;
import androidx.media3.common.ForwardingPlayer;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerNotificationManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.utils.ClickbaitRemover;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Lightweight foreground service that keeps audio playing when {@link MobilePlaybackActivity} is
 * backgrounded or the screen turns off, and drives the lock-screen / media notification.
 *
 * <p>It does NOT own a player - it reuses the single media3 {@link ExoPlayer} instance created by
 * {@link MobilePlaybackActivity} (handed over through {@link #attachPlayer}). Media3 has no
 * {@code MediaSessionConnector}, so this wires the live player to:
 * <ul>
 *   <li>a {@link MediaSessionCompat} synced by a small inline connector (transport callbacks
 *       routed to the player, prev/next to the reused {@link PlaybackPresenter} queue, playback
 *       state pushed on every player event), and</li>
 *   <li>a media3 {@link PlayerNotificationManager} whose notification listener promotes/demotes
 *       this service to/from the foreground so audio survives on API 34+. The player handed to it
 *       is wrapped in a {@link ForwardingPlayer} that always advertises prev/next and forwards
 *       them to the presenter's queue (our player only ever holds one MediaItem).</li>
 * </ul>
 *
 * <p>The service is bound + started by the Activity while it is in the foreground (the player is
 * created on a visible screen), so the FIRST {@code startForeground} is always reached from the
 * foreground. A RE-attach (engine restart while backgrounded, e.g. a network flap) must not forfeit
 * that grant: {@link #attachPlayer} suppresses the teardown that swapping players would otherwise
 * trigger, and {@code startForeground} is additionally guarded against
 * {@code ForegroundServiceStartNotAllowedException} (API 31+) - see the notification listener.
 * On real finish the Activity calls {@link #detachPlayer()} which clears the player (cancelling
 * the notification -> stopForeground) before the player itself is released.
 */
public class MobilePlaybackService extends Service {

    private static final String TAG = MobilePlaybackService.class.getSimpleName();

    public static final String CHANNEL_ID = "newtube_playback_channel";
    private static final int NOTIFICATION_ID = 41337;
    /** Cap the notification/lock-screen art at a sane size instead of decoding the full-res image. */
    // hqdefault is 480px wide; asking for 512 forced a much larger CDN rendition for a tiny icon.
    private static final int ART_SIZE_PX = 480;

    private static final long SESSION_ACTIONS = PlaybackStateCompat.ACTION_PLAY
            | PlaybackStateCompat.ACTION_PAUSE
            | PlaybackStateCompat.ACTION_PLAY_PAUSE
            | PlaybackStateCompat.ACTION_SEEK_TO
            | PlaybackStateCompat.ACTION_SKIP_TO_NEXT
            | PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS
            | PlaybackStateCompat.ACTION_STOP;

    private final IBinder mBinder = new LocalBinder();

    private PlayerNotificationManager mNotificationManager;
    private MediaSessionCompat mMediaSession;
    private PlaybackPresenter mPresenter;
    // Reused player instance (owned by the Activity).
    private ExoPlayer mPlayer;
    /** Plays while the app is closed from recents, with no screen and no {@link #mPresenter}. */
    @Nullable private ClosedPlayback mClosed;
    private Player mNotificationPlayer;
    private Player.Listener mSessionSyncListener;
    private boolean mIsForeground;
    private static final long DEMOTE_GRACE_MS = 10_000;
    private final android.os.Handler mDemoteHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable mDemote = () -> {
        // Keep the network alive while a stalled video is retrying recovery.
        if (recovering()) {
            this.mDemoteHandler.postDelayed(this.mDemote, DEMOTE_GRACE_MS);
            return;
        }
        // ORVITUBE(issue #398): 0, not DETACH: the paused notification stays tied to the service, so
        // Android removes it when the app is closed. A detached one outlived the killed process.
        cancelDemote();
        ServiceCompat.stopForeground(this, 0);
        mIsForeground = false;
        // Posts the one left up again, now with a time limit (expiring). Android keeps every media
        // notification from being cleared, so that limit is what takes it away.
        if (mNotificationManager != null) mNotificationManager.invalidate();
    };
    /** As long as Android itself keeps a paused media card in view. */
    static final long PAUSED_TIMEOUT_MS = 10 * 60_000;
    /** When the paused notification goes, or 0. A paused live stream posts it again every few seconds. */
    private long mPausedUntilMs;
    /** {@link #mDemote} is on its way. */
    private boolean mDemoting;
    /** How long a video that should be playing may be stuck before the service gives up on it. */
    static final long RECOVER_KEEP_MS = 10 * 60_000;
    /** Since when the player is stuck, failed retries included, or 0. */
    private long mStalledSinceMs;
    /** media3 drops its own while the player is IDLE, and with the CPU asleep no retry timer runs. */
    @Nullable private android.os.PowerManager.WakeLock mRecoverLock;
    /**
     * ORVITUBE(shorts swipe): a short's open fires a burst of player events, and each one rebuilt the
     * lock screen's session (state, metadata with its picture, the widgets: binder calls and a bitmap
     * parcel), once more when the picture came. ~30 ms of the main thread per swipe, mid-slide. Now
     * one sync per burst, this long after its first event.
     */
    private static final long SYNC_COALESCE_MS = 300;
    private boolean mSyncPosted;
    private final Runnable mSyncSession = () -> {
        mSyncPosted = false;
        syncSession();
    };
    private final Runnable mStatsTick = new Runnable() {
        @Override public void run() {
            if (mPlayer == null) return;
            recordJanuaryStats();
            if (mPlayer.isPlaying()) mDemoteHandler.postDelayed(this, 15000);
        }
    };

    private void recordJanuaryStats() {
        Video video = mPresenter != null ? mPresenter.getVideo() : null;
        com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers.VideoStateController state =
                mPresenter != null ? mPresenter.getController(
                    com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers.VideoStateController.class) : null;
        boolean allowed = video != null && state != null && !state.isPrivatePlayback() && !video.incognito
                && video.videoId != null && video.videoId.equals(mMediaVideoId);
        boolean playing = allowed && mPlayer != null && mPlayer.isPlaying();
        long positionMs = mPlayer != null ? mPlayer.getCurrentPosition() : 0;
        long durationMs = mPlayer != null ? mPlayer.getDuration() : 0;
        boolean music = allowed && com.newtube.mobile.ui.orvitune.OrviTune.isMusic(video);
        com.newtube.mobile.ui.common.PriorityFeatures.playback(this, allowed ? video : null, positionMs, playing);
        com.newtube.mobile.ui.common.JanuaryExtras.record(this, allowed ? video.videoId : null, playing, music);
        if (allowed && music) {
            com.newtube.mobile.ui.orvitune.OrviTuneStats.record(getApplicationContext(), video, positionMs, playing);
        } else if (allowed && !video.isLive && !video.belongsToShorts() && !video.isLocal() && !video.isRemote) {
            com.newtube.mobile.ui.common.LastSession.recordVideo(getApplicationContext(), video.videoId,
                    positionMs, durationMs, playing);
        }
    }

    /** What the session's metadata last said: unchanged, it is not sent again. */
    @Nullable private String mMetadataKey;
    @Nullable private String mMediaVideoId;
    /** ORVITUBE(issue #235): the last pause came from a media key and nothing has played since. */
    private boolean mKeyPaused;
    private long mPauseKeyAtMs = -10_000;
    /**
     * A new player is being attached over an old one: the old notification's cancel callback must
     * not stopForeground/stopSelf, or the new player's first ongoing notification would call
     * startForeground from the background (API 31+ crash).
     */
    private boolean mReattaching;
    /** ORVITUBE(issue #121): told of a play from outside the screen (see {@link #notifyPlayClicked}). */
    @Nullable private Runnable mOnExternalPlay;

    private final NotificationArtwork<Bitmap> mArtwork = new NotificationArtwork<>();
    // Held so it can be cleared from Glide on release (avoids the leaked SIZE_ORIGINAL target).
    private CustomTarget<Bitmap> mArtTarget;
    /** The notification's tap: the home screen widget opens the same screen. */
    @Nullable private PendingIntent mContentIntent;

    public class LocalBinder extends Binder {
        public MobilePlaybackService getService() {
            return MobilePlaybackService.this;
        }
    }

    /**
     * Context that forces {@link Context#RECEIVER_NOT_EXPORTED} on any 2-arg
     * {@code registerReceiver} call {@link PlayerNotificationManager} makes internally. media3
     * 1.4 is targetSdk-34 aware on its own, but the wrapper is proven on this codebase and
     * harmless, so it stays as belt-and-braces (see the legacy service for the full history).
     */
    private static class NotificationContextWrapper extends ContextWrapper {
        NotificationContextWrapper(Context base) {
            super(base);
        }

        @Override
        public Context getApplicationContext() {
            Context appContext = super.getApplicationContext();
            return appContext == getBaseContext() ? this : new NotificationContextWrapper(appContext);
        }

        @Override
        public Intent registerReceiver(@Nullable BroadcastReceiver receiver, IntentFilter filter) {
            return ContextCompat.registerReceiver(
                    getBaseContext(), receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
        }
    }

    /**
     * The single-MediaItem player can't advertise a queue, so prev/next would never show.
     * Advertise them unconditionally and forward to the shared suggestions queue.
     */
    private class QueueForwardingPlayer extends ForwardingPlayer {
        QueueForwardingPlayer(Player player) {
            super(player);
        }

        @Override
        public boolean isCommandAvailable(int command) {
            if (command == COMMAND_SEEK_TO_NEXT || command == COMMAND_SEEK_TO_PREVIOUS
                    || command == COMMAND_SEEK_TO_NEXT_MEDIA_ITEM || command == COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM) {
                return true;
            }
            return super.isCommandAvailable(command);
        }

        @Override
        public Commands getAvailableCommands() {
            return super.getAvailableCommands().buildUpon()
                    .addAll(COMMAND_SEEK_TO_NEXT, COMMAND_SEEK_TO_PREVIOUS,
                            COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .build();
        }

        @Override
        public void seekToNext() {
            skipToNext();
        }

        @Override
        public void seekToNextMediaItem() {
            skipToNext();
        }

        @Override
        public void seekToPrevious() {
            skipToPrevious();
        }

        @Override
        public void seekToPreviousMediaItem() {
            skipToPrevious();
        }

        @Override
        public void play() {
            super.play();
            notifyPlayClicked();
        }

        @Override
        public void pause() {
            com.newtube.mobile.player.Media3PlayerController.pause(getWrappedPlayer());
            notifyPauseClicked();
        }

        /**
         * media3's play action calls {@code prepare()} first when the player is IDLE, which after a
         * fatal error would replay the very media source that just died (stale signed URLs, and on
         * the offline path an immediate re-error). The app owns error recovery - {@link
         * #notifyPlayClicked} reaches ErrorFixerController, which remints the URLs and reloads - so
         * hand IDLE over to it instead. A non-IDLE prepare is a normal one and passes through.
         */
        @Override
        public void prepare() {
            if (getPlaybackState() == Player.STATE_IDLE && mPresenter != null) {
                notifyPlayClicked();
                return;
            }
            super.prepare();
        }
    }

    /**
     * Route a transport-control play into the presenter, not just the player. The player itself is
     * IDLE after a fatal error (a lost connection in a tunnel, a lift, the metro), so
     * {@code setPlayWhenReady(true)} is a no-op there and the notification's play button used to be
     * dead - the only recovery was opening the app and tapping the in-player button.
     * ErrorFixerController turns this into a manual retry; it is a no-op during healthy playback.
     */
    private void notifyPlayClicked() {
        restartStall();
        if (mClosed != null) {
            mClosed.play();
        }
        if (mPresenter != null) {
            Utils.post(() -> mPresenter.onPlayClicked());
        }
        Runnable onExternalPlay = mOnExternalPlay;
        if (onExternalPlay != null) {
            Utils.post(onExternalPlay);
        }
    }

    /** ORVITUBE(issue #121): the activity shows its controls on a headset, lock screen or notification play. */
    public void setOnExternalPlay(@Nullable Runnable onExternalPlay) {
        mOnExternalPlay = onExternalPlay;
    }

    private void notifyPauseClicked() {
        if (mPresenter != null) {
            Utils.post(() -> mPresenter.onPauseClicked());
        }
    }

    private void skipToNext() {
        if (mClosed != null) {
            mClosed.next();
        }
        if (mPresenter != null) {
            Utils.post(() -> mPresenter.onNextClicked());
        }
    }

    private void skipToPrevious() {
        if (mClosed != null) {
            mClosed.previous();
        }
        if (mPresenter != null) {
            Utils.post(() -> mPresenter.onPreviousClicked());
        }
    }

    /** ORVITUBE(profiles): each added profile has its own settings files. */
    @Override
    public android.content.SharedPreferences getSharedPreferences(String name, int mode) {
        return super.getSharedPreferences(com.liskovsoft.smartyoutubetv2.common.misc.ProfileSettings.file(name), mode);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return mBinder;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // The Activity keeps the service bound; nothing to do on plain start.
        return START_NOT_STICKY;
    }

    /**
     * Attach the reused player. Sets up the media session + notification. Safe to call once per
     * player instance; a second call re-attaches (used when the engine is restarted).
     */
    public void attachPlayer(ExoPlayer player, PlaybackPresenter presenter, PendingIntent contentIntent) {
        attach(player, presenter, null, contentIntent);
    }

    private void attach(ExoPlayer player, @Nullable PlaybackPresenter presenter, @Nullable ClosedPlayback closed,
                        PendingIntent contentIntent) {
        if (player == null) {
            return;
        }

        // Re-attach cleanly if something was already wired. mReattaching keeps the foreground
        // grant alive across the swap: setPlayer(null) inside releaseInternal synchronously fires
        // onNotificationCancelled, whose usual stopForeground+stopSelf would demote the service
        // right before the new player re-posts the (same-id) notification.
        mReattaching = true;
        try {
            releaseInternal(false);
        } finally {
            mReattaching = false;
        }

        mPresenter = presenter;
        mClosed = closed;
        mPlayer = player;
        mMediaVideoId = player.getCurrentTimeline().isEmpty() ? null : currentVideoId();
        mNotificationPlayer = new QueueForwardingPlayer(player);

        mMediaSession = new MediaSessionCompat(getApplicationContext(), getPackageName());
        mMetadataKey = null;
        mMediaSession.setCallback(new MediaSessionCompat.Callback() {
            /**
             * ORVITUBE(issue #235): some Bluetooth headsets keep their own idea of the play state
             * and send PAUSE, not a toggle, when their one button is pressed. Believing the video
             * still plays, they paused it, then sent PAUSE again to resume - a no-op. A PAUSE on a
             * video a media key paused now plays it. Only then: a car sending PAUSE as it
             * disconnects (the video already paused by the lost route) must not start the speaker.
             */
            @Override
            public boolean onMediaButtonEvent(Intent intent) {
                android.view.KeyEvent key = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                if (key != null && key.getAction() == android.view.KeyEvent.ACTION_DOWN
                        && key.getRepeatCount() == 0 && mPlayer != null) {
                    int code = key.getKeyCode();
                    boolean playing = mPlayer.getPlayWhenReady();
                    Log.d(TAG, "media-key %s playing=%s state=%s keyPaused=%s",
                            android.view.KeyEvent.keyCodeToString(code), playing,
                            mPlayer.getPlaybackState(), mKeyPaused);
                    if (code == android.view.KeyEvent.KEYCODE_MEDIA_PAUSE && !playing && mKeyPaused) {
                        onPlay();
                        return true;
                    }
                    if (playing && (code == android.view.KeyEvent.KEYCODE_MEDIA_PAUSE
                            || code == android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                            || code == android.view.KeyEvent.KEYCODE_HEADSETHOOK)) {
                        // The pause it leads to marks mKeyPaused (mSessionSyncListener). Not set
                        // here: a double press skips to the next video instead of pausing.
                        mPauseKeyAtMs = android.os.SystemClock.elapsedRealtime();
                    }
                }
                return super.onMediaButtonEvent(intent);
            }

            @Override
            public void onPlay() {
                if (mPlayer != null) {
                    mPlayer.setPlayWhenReady(true);
                }
                // Lock screen / headset / Android Auto reach the session, not the notification's
                // own player wrapper - both need the dead-state retry (see notifyPlayClicked).
                notifyPlayClicked();
            }

            @Override
            public void onPause() {
                if (mPlayer != null) {
                    com.newtube.mobile.player.Media3PlayerController.pause(mPlayer);
                }
                notifyPauseClicked();
            }

            @Override
            public void onSeekTo(long pos) {
                if (mPlayer != null) {
                    mPlayer.seekTo(pos);
                }
            }

            @Override
            public void onSkipToNext() {
                skipToNext();
            }

            @Override
            public void onSkipToPrevious() {
                skipToPrevious();
            }

            @Override
            public void onStop() {
                if (mPlayer != null) {
                    mPlayer.setPlayWhenReady(false);
                }
            }
        });
        // vivo's lock screen music card follows the app with a media button receiver (it showed
        // nothing for a session without one); the session activity is what tapping the card opens.
        mMediaSession.setMediaButtonReceiver(PendingIntent.getBroadcast(this, 0,
                new Intent(Intent.ACTION_MEDIA_BUTTON).setClass(this, MediaButtons.class),
                PendingIntent.FLAG_IMMUTABLE));
        if (contentIntent != null) {
            mMediaSession.setSessionActivity(contentIntent);
        }
        mMediaSession.setActive(true);
        mContentIntent = contentIntent;
        NowPlayingWidget.sSession = mMediaSession; // ORVITUBE(widget)
        sLive = this;

        // Media3 batches callbacks into one event set. Sync once for that set, rather than rebuilding
        // and sending identical metadata/album-art parcels for each callback during an open or seek.
        mSessionSyncListener = new Player.Listener() {
            @Override
            public void onTimelineChanged(androidx.media3.common.Timeline timeline, int reason) {
                if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
                    mMediaVideoId = timeline.isEmpty() ? null : currentVideoId();
                }
            }

            @Override
            public void onEvents(Player player, Player.Events events) {
                if (player.getPlaybackState() == Player.STATE_READY) {
                    mStalledSinceMs = 0;
                }
                if (events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED)) {
                    restartStall();
                    PlaybackPresenter presenter = mPresenter;
                    if (presenter != null && player.getPlayWhenReady()
                            && player.getPlaybackState() == Player.STATE_IDLE) {
                        Utils.post(presenter::onPlayClicked);
                    }
                    // Back after a dismissed one (onNotificationCancelled); otherwise already set, a no-op.
                    if (mPlayer != null && mPlayer.getPlayWhenReady() && mNotificationManager != null) {
                        mNotificationManager.setPlayer(mNotificationPlayer);
                    }
                    // A headset's single press lands after the double-press window (~300 ms).
                    mKeyPaused = !player.getPlayWhenReady()
                            && android.os.SystemClock.elapsedRealtime() - mPauseKeyAtMs < 1000;
                }
                if (events.containsAny(Player.EVENT_PLAYBACK_STATE_CHANGED,
                        Player.EVENT_PLAY_WHEN_READY_CHANGED, Player.EVENT_POSITION_DISCONTINUITY,
                        Player.EVENT_PLAYBACK_PARAMETERS_CHANGED, Player.EVENT_TIMELINE_CHANGED)) {
                    postSyncSession();
                }
            }
        };
        player.addListener(mSessionSyncListener);
        mMediaVideoId = initialMediaVideoId(player.getCurrentTimeline().isEmpty(), currentVideoId());
        syncSession();

        mNotificationManager = new PlayerNotificationManager.Builder(
                new NotificationContextWrapper(this), NOTIFICATION_ID, CHANNEL_ID)
                .setChannelNameResourceId(R.string.mobile_playback_channel_name)
                .setChannelDescriptionResourceId(R.string.mobile_playback_channel_desc)
                // Match the notification mark to the current Tube or Tune media.
                .setSmallIconResourceId(notificationIcon())
                .setMediaDescriptionAdapter(new PlayerNotificationManager.MediaDescriptionAdapter() {
                    @Override
                    public CharSequence getCurrentContentTitle(Player player) {
                        Video video = video();
                        return video != null ? Helpers.toString(video.getTitleFull()) : "";
                    }

                    @Nullable
                    @Override
                    public PendingIntent createCurrentContentIntent(Player player) {
                        // ORVITUBE(issue #432): while Discover's reel plays, this (paused) song's tap opens the reel
                        PendingIntent reel = com.newtube.mobile.ui.orvitune.OrviTuneDiscoverService.reelActivity();
                        return reel != null ? reel : contentIntent;
                    }

                    @Nullable
                    @Override
                    public CharSequence getCurrentContentText(Player player) {
                        Video video = video();
                        return video != null ? video.getAuthor() : null;
                    }

                    @Nullable
                    @Override
                    public Bitmap getCurrentLargeIcon(Player player, PlayerNotificationManager.BitmapCallback callback) {
                        return loadArt(callback);
                    }
                })
                .setNotificationListener(new PlayerNotificationManager.NotificationListener() {
                    @Override
                    public void onNotificationPosted(int notificationId, Notification notification, boolean ongoing) {
                        if (ongoing) {
                            cancelDemote();
                            mPausedUntilMs = 0;
                            // Promote to foreground so audio keeps playing when backgrounded / screen off.
                            try {
                                startForeground(notificationId, notification);
                                mIsForeground = true;
                            } catch (IllegalStateException e) {
                                // API 31+ ForegroundServiceStartNotAllowedException (an ISE subclass;
                                // catching the parent keeps this API-level agnostic): the foreground
                                // grant is gone and we're in the background. Continue un-promoted -
                                // the Activity binding keeps the service alive and playback + the
                                // notification still work; ensureForeground() re-promotes on the
                                // next Activity resume.
                                Log.e(TAG, "startForeground rejected, continuing un-promoted: " + e);
                                mIsForeground = false;
                            }
                        } else if (mIsForeground) {
                            // Paused: keep the notification but drop foreground state (dismissible), after a
                            // grace. ORVITUBE(issue #285): a song change stops the player for a moment, and a
                            // service promoted again from the background has no while-in-use grant, so
                            // Android 17 silenced the next song until the app was opened. A paused live
                            // stream posts again at every refresh: only a song change starts the grace over.
                            if (!mDemoting || mPlayer != null && mPlayer.getPlayWhenReady()) {
                                demoteLater();
                            }
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            long now = android.os.SystemClock.elapsedRealtime();
                            if (mPausedUntilMs == 0) mPausedUntilMs = now + PAUSED_TIMEOUT_MS;
                            getSystemService(android.app.NotificationManager.class).notify(notificationId,
                                    expiring(MobilePlaybackService.this, notification, mPausedUntilMs - now));
                        }
                    }

                    @Override
                    public void onNotificationCancelled(int notificationId, boolean dismissedByUser) {
                        if (mReattaching) {
                            // Old player detaching as part of attachPlayer()'s re-attach; the new
                            // player's notification replaces this one immediately. Keep the
                            // foreground grant and the service alive (see attachPlayer).
                            return;
                        }
                        if (!dismissedByUser && mPlayer != null && mPlayer.getPlayWhenReady()
                                && mPlayer.getPlaybackState() == Player.STATE_IDLE) {
                            // ORVITUBE(issue #285): a song change empties the player for a moment and media3
                            // cancels the notification. Dropping foreground here lost the while-in-use grant,
                            // the next song's startForeground was refused, and Android 17 silenced it. Keep
                            // the grant; the next song's notification arrives within the grace.
                            demoteLater();
                            return;
                        }
                        // Swiped away, or its time was up: a paused live stream's next refresh would post it
                        // again. mSessionSyncListener brings it back on play.
                        if (dismissedByUser && mNotificationManager != null && mPlayer != null
                                && !mPlayer.getPlayWhenReady()) {
                            mNotificationManager.setPlayer(null);
                        }
                        cancelDemote();
                        ServiceCompat.stopForeground(MobilePlaybackService.this, ServiceCompat.STOP_FOREGROUND_REMOVE);
                        mIsForeground = false;
                        stopSelf();
                    }
                })
                .build();

        mNotificationManager.setUseNextAction(true);
        mNotificationManager.setUsePreviousAction(true);
        mNotificationManager.setUsePlayPauseActions(true);
        mNotificationManager.setUseStopAction(false);
        // media3 1.5+ dropped the MediaSessionCompat.Token overload; unwrap the platform token
        // (MediaSessionCompat.Token.getToken() returns the framework MediaSession.Token).
        mNotificationManager.setMediaSessionToken(
                (android.media.session.MediaSession.Token) mMediaSession.getSessionToken().getToken());

        // Posts the notification now (if media already loaded) and on every subsequent player event.
        mNotificationManager.setPlayer(mNotificationPlayer);
    }

    /**
     * The paused notification, taken down by Android after a while: left up for good, a Motorola kept an
     * empty media card in its shade. Android's timeout, not a timer here: a paused app is frozen. Playing
     * again posts it anew, and the session stays for a headset's play.
     */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    static Notification expiring(Context context, Notification paused, long leftMs) {
        // 0 would mean no timeout at all.
        return Notification.Builder.recoverBuilder(context, paused).setTimeoutAfter(Math.max(1, leftMs)).build();
    }

    private void demoteLater() {
        cancelDemote();
        mDemoting = true;
        mDemoteHandler.postDelayed(mDemote, DEMOTE_GRACE_MS);
        if (mPlayer == null || !recovering(mPlayer.getPlayWhenReady(), mPlayer.getPlaybackState(), 0)) return;
        if (mStalledSinceMs == 0) mStalledSinceMs = android.os.SystemClock.elapsedRealtime();
        if (recovering()) holdRecoverLock();
    }

    private void cancelDemote() {
        mDemoting = false;
        mDemoteHandler.removeCallbacks(mDemote);
        if (mRecoverLock != null && mRecoverLock.isHeld()) mRecoverLock.release();
        mRecoverLock = null;
    }

    private boolean recovering() {
        return mPlayer != null && recovering(mPlayer.getPlayWhenReady(), mPlayer.getPlaybackState(),
                android.os.SystemClock.elapsedRealtime() - mStalledSinceMs);
    }

    /** Stopped by an error or a slow next video, not by the user (a pause) or the end of the video. */
    static boolean recovering(boolean playWhenReady, int playbackState, long stalledMs) {
        return playWhenReady && playbackState == Player.STATE_IDLE && stalledMs < RECOVER_KEEP_MS;
    }

    /** The user pressed play or pause on a stuck video: its time starts over. */
    private void restartStall() {
        if (mStalledSinceMs != 0) mStalledSinceMs = android.os.SystemClock.elapsedRealtime();
    }

    private void holdRecoverLock() {
        try {
            mRecoverLock = getSystemService(android.os.PowerManager.class).newWakeLock(
                    android.os.PowerManager.PARTIAL_WAKE_LOCK, "OrviTube:recover");
            mRecoverLock.setReferenceCounted(false);
            mRecoverLock.acquire(RECOVER_KEEP_MS);
        } catch (RuntimeException e) {
            Log.e(TAG, "recover wake lock unavailable: " + e);
        }
    }

    /** Detach + tear down media session and notification. Called before the player is released. */
    @Nullable private static MobilePlaybackService sLive;

    /** ORVITUBE(issue #432): the notification asks again where its tap goes (Discover's reel came or went). */
    public static void refreshNotification() {
        MobilePlaybackService service = sLive;
        if (service != null && service.mNotificationManager != null) service.mNotificationManager.invalidate();
    }

    public void detachPlayer() {
        releaseInternal(true);
    }

    /**
     * Foreground-recovery hook (called from the Activity's onResume): if a background
     * {@code startForeground} was rejected (see {@code onNotificationPosted}), re-post the current
     * notification now that the app is in the foreground - the promotion is retried and succeeds.
     */
    public void ensureForeground() {
        if (!mIsForeground && mNotificationManager != null) {
            mNotificationManager.invalidate();
        }
    }

    long positionMs() {
        return mPlayer != null ? mPlayer.getCurrentPosition() : 0L;
    }

    /** Continues playback without a screen after the app is swiped away from recents. */
    void playOn(Video video, java.util.List<Video> next, long positionMs,
                androidx.media3.common.PlaybackParameters speed, boolean incognito) {
        ClosedPlayback closed = new ClosedPlayback(getApplicationContext(), video, next, positionMs, speed, incognito);
        attach(closed.player, null, closed, closedTap());
    }

    /** Whether a song is currently playing in the background after the app was closed. */
    public static boolean closedPlays() {
        MobilePlaybackService service = sLive;
        return service != null && service.mClosed != null && service.mClosed.player.getPlayWhenReady();
    }

    /** Pauses background playback when the reopened app takes over. */
    public static void pauseClosed() {
        MobilePlaybackService service = sLive;
        if (service != null && service.mClosed != null) {
            service.mClosed.player.setPlayWhenReady(false);
            service.keepClosedPosition();
        }
    }

    /** Stops background playback when the user dismisses the resumed song. */
    public static void endClosed() {
        MobilePlaybackService service = sLive;
        if (service != null && service.mClosed != null) {
            service.releaseInternal(true);
            service.stopSelf();
        }
    }

    /** Saves current background playback position when queried on the main thread. */
    public static void saveClosed() {
        MobilePlaybackService service = sLive;
        if (service != null && android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            service.keepClosedPosition();
        }
    }

    private void keepClosedPosition() {
        ClosedPlayback closed = mClosed;
        Video video = closed != null ? closed.current() : null;
        if (closed == null || video == null || video.videoId == null) return;
        long pos = Math.max(0L, closed.player.getCurrentPosition());
        long dur = Math.max(0L, closed.player.getDuration());
        if (com.newtube.mobile.ui.orvitune.OrviTune.isMusic(video)) {
            com.newtube.mobile.ui.orvitune.OrviTune.saveResume(getApplicationContext(), video, pos, dur, false);
        }
    }

    private PendingIntent closedTap() {
        Intent intent = new Intent(this, MobilePlaybackActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getActivity(this, 0, intent, piFlags);
    }

    @Nullable
    private Video video() {
        return mClosed != null ? mClosed.current() : (mPresenter != null ? mPresenter.getVideo() : null);
    }

    private void releaseInternal(boolean removeNotification) {
        keepClosedPosition();
        mDemoteHandler.removeCallbacks(mStatsTick);
        recordJanuaryStats();
        com.newtube.mobile.ui.common.JanuaryExtras.record(this, null, false, false);
        if (mNotificationManager != null) {
            mNotificationManager.setPlayer(null); // triggers onNotificationCancelled -> stopForeground
            mNotificationManager = null;
        }
        if (mPlayer != null && mSessionSyncListener != null) {
            mPlayer.removeListener(mSessionSyncListener);
        }
        mSessionSyncListener = null;
        if (mMediaSession != null) {
            NowPlayingWidget.sSession = null; // ORVITUBE(widget)
            NowPlayingWidget.idle(getApplicationContext());
            com.newtube.mobile.ui.orvitune.OrviTuneWidget.idle(getApplicationContext()); // the last song, paused
            mMediaSession.setActive(false);
            mMediaSession.release();
            mMediaSession = null;
        }
        if (removeNotification && mIsForeground) {
            cancelDemote();
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
            mIsForeground = false;
        }
        // Invalidate callbacks before cancelling their requests.
        mArtwork.clear();
        // Release the Glide target so the loaded bitmap + its request can be collected.
        if (mArtTarget != null) {
            try {
                Glide.with(getApplicationContext()).clear(mArtTarget);
            } catch (Exception e) {
                // ignore
            }
            mArtTarget = null;
        }
        if (mClosed != null) {
            mClosed.release();
            mClosed = null;
        }
        mPresenter = null;
        mPlayer = null;
        mNotificationPlayer = null;
    }

    /**
     * ORVITUBE(issue #398): the app swiped away from Recents. Playing, the sound (and its notification)
     * goes on in the background; paused or stopped, nothing is left to control, so the notification goes.
     */
    @Override
    public void onTaskRemoved(Intent rootIntent) {
        Video video = video();
        boolean playOn = com.newtube.mobile.ui.orvitune.OrviTune.isMusic(video)
                && com.newtube.mobile.ui.orvitune.OrviTune.keepPlayingOnClose(this);
        if (mPlayer == null || !mPlayer.getPlayWhenReady() || !playOn
                || mPlayer.getPlaybackState() == Player.STATE_ENDED) {
            cancelDemote();
            releaseInternal(true);
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
            stopSelf();
        }
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        if (sLive == this) sLive = null;
        cancelDemote();
        mDemoteHandler.removeCallbacks(mSyncSession);
        mSyncPosted = false;
        releaseInternal(true);
        super.onDestroy();
    }

    private void postSyncSession() {
        if (!mSyncPosted) {
            mSyncPosted = true;
            mDemoteHandler.postDelayed(mSyncSession, SYNC_COALESCE_MS);
        }
    }

    /** Push the current player state + metadata into the (lock-screen) media session. */
    private int notificationIcon() {
        return com.newtube.mobile.ui.orvitune.OrviTune.isMusic(video())
                ? R.drawable.ic_notification_tune : R.drawable.ic_notification_play;
    }

    @Nullable private String currentVideoId() {
        Video video = video();
        return video != null ? video.videoId : null;
    }

    static String initialMediaVideoId(boolean emptyTimeline, @Nullable String videoId) {
        return emptyTimeline ? null : videoId;
    }

    static boolean holdsPrevious(@Nullable String mediaVideoId, @Nullable String videoId) {
        return mediaVideoId != null && !mediaVideoId.equals(videoId);
    }

    private boolean holdsPrevious() { return holdsPrevious(mMediaVideoId, currentVideoId()); }

    private void syncSession() {
        if (mMediaSession == null || mPlayer == null) {
            return;
        }

        if (mNotificationManager != null) {
            mNotificationManager.setSmallIcon(notificationIcon());
        }
        int sessionState;
        switch (mPlayer.getPlaybackState()) {
            case Player.STATE_BUFFERING:
                sessionState = PlaybackStateCompat.STATE_BUFFERING;
                break;
            case Player.STATE_READY:
                sessionState = mPlayer.getPlayWhenReady()
                        ? PlaybackStateCompat.STATE_PLAYING : PlaybackStateCompat.STATE_PAUSED;
                break;
            case Player.STATE_ENDED:
                sessionState = PlaybackStateCompat.STATE_STOPPED;
                break;
            case Player.STATE_IDLE:
            default:
                sessionState = PlaybackStateCompat.STATE_NONE;
                break;
        }

        mMediaSession.setPlaybackState(new PlaybackStateCompat.Builder()
                .setActions(SESSION_ACTIONS)
                .setState(sessionState, holdsPrevious() ? 0 : mPlayer.getCurrentPosition(), mPlayer.getPlaybackParameters().speed)
                .setBufferedPosition(holdsPrevious() ? 0 : mPlayer.getBufferedPosition())
                .build());
        String key = metadataKey();
        if (!key.equals(mMetadataKey)) {
            mMetadataKey = key;
            mMediaSession.setMetadata(buildMetadata());
        }
        syncWidget(sessionState == PlaybackStateCompat.STATE_PLAYING
                || sessionState == PlaybackStateCompat.STATE_BUFFERING && mPlayer.getPlayWhenReady());
    }

    /** Returns cached artwork only when still valid; clears stale recycled references so callers reload cleanly. */
    @Nullable
    private Bitmap usableArt(@Nullable String url) {
        Bitmap art = mArtwork.get(url);
        if (art != null && art.isRecycled()) {
            mArtwork.clear();
            return null;
        }
        return art;
    }

    /** ORVITUBE(widget): the home screen's Now playing follows the lock screen's. */
    private void syncWidget(boolean playing) {
        Video video = video();
        if (video == null) {
            com.newtube.mobile.ui.common.JanuaryExtras.record(this, null, false, false);
            return;
        }
        Bitmap art = usableArt(artworkUrl(video));
        NowPlayingWidget.show(getApplicationContext(), Helpers.toString(video.getTitleFull()), video.getAuthor(),
                art, playing, mContentIntent);
        com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers.VideoStateController state =
                mPresenter != null ? mPresenter.getController(
                        com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers.VideoStateController.class) : null;
        boolean publicMedia = state != null && !state.isPrivatePlayback() && !video.incognito
                && video.videoId != null && video.videoId.equals(mMediaVideoId);
        recordJanuaryStats();
        mDemoteHandler.removeCallbacks(mStatsTick);
        if (mPlayer.isPlaying()) mDemoteHandler.postDelayed(mStatsTick, 15000);
        // ORVITUNE(resume, widgets): a OrviTune song is kept with where it is, for after the app closes.
        if (com.newtube.mobile.ui.orvitune.OrviTune.isMusic(video)) {
            if (publicMedia) {
                com.newtube.mobile.ui.orvitune.OrviTune.saveResume(getApplicationContext(), video,
                        mPlayer.getCurrentPosition(), mPlayer.getDuration(), playing);
            }
            com.newtube.mobile.ui.orvitune.OrviTuneWidget.show(getApplicationContext(), Helpers.toString(video.getTitleFull()),
                    video.getAuthor(), art, playing, mContentIntent);
        } else {
            com.newtube.mobile.ui.orvitune.OrviTuneWidget.idle(getApplicationContext());
        }
    }

    private String metadataKey() {
        Video video = video();
        return video == null ? "" : video.videoId + '|' + video.getTitleFull() + '|' + video.getAuthor() + '|'
                + video.getSecondTitleFull() + '|' + video.getCardImageUrl() + '|'
                + System.identityHashCode(usableArt(artworkUrl(video))) + '|' + (mPlayer != null ? mPlayer.getDuration() : 0);
    }

    private MediaMetadataCompat buildMetadata() {
        Video video = video();
        if (video == null) {
            return null;
        }

        MediaMetadataCompat.Builder builder = new MediaMetadataCompat.Builder();
        builder.putString(MediaMetadataCompat.METADATA_KEY_TITLE, video.getTitleFull());
        builder.putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, video.getTitleFull());
        builder.putString(MediaMetadataCompat.METADATA_KEY_ARTIST, video.getAuthor());
        builder.putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE,
                Helpers.toString(video.getSecondTitleFull()));
        builder.putString(MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI, video.getCardImageUrl());
        Bitmap art = usableArt(artworkUrl(video));
        if (art != null) {
            builder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, art);
        }
        // Duration for the lock-screen / media-control scrubber. The player returns C.TIME_UNSET
        // (negative) until the timeline is known, so only publish a real positive duration.
        long durationMs = mPlayer != null && !holdsPrevious() ? mPlayer.getDuration() : 0;
        if (durationMs > 0) {
            builder.putLong(MediaMetadataCompat.METADATA_KEY_DURATION, durationMs);
        }
        return builder.build();
    }

    /** Load the current video thumbnail as the notification/lock-screen large icon (async, cached). */
    @Nullable
    private Bitmap loadArt(PlayerNotificationManager.BitmapCallback callback) {
        Video video = video();
        String url = artworkUrl(video);

        if (TextUtils.isEmpty(url)) {
            mArtwork.clear();
            if (mArtTarget != null) {
                Glide.with(getApplicationContext()).clear(mArtTarget);
                mArtTarget = null;
            }
            return null;
        }

        // Serve the cached bitmap synchronously for the same video.
        Bitmap art = usableArt(url);
        if (art != null) {
            return art;
        }

        // Each notification update supplies a new callback (older ones can be ignored by Media3).
        // Keep the latest callback while the same URL is loading instead of restarting its request.
        // ORVITUBE(issue #660): not callback.onBitmap. Media3 builds from that bitmap later, in a posted
        // message, and some phones crashed there on a recycled one ("Can't copy a recycled bitmap").
        // A rebuild asks getCurrentLargeIcon again, and art() checks the cover at that very moment.
        final long request = mArtwork.request(url, bitmap -> {
            if (mNotificationManager != null) mNotificationManager.invalidate();
        });
        if (request == 0) {
            return null;
        }

        // Cancel any in-flight art load before starting a new one (avoids leaking the target).
        if (mArtTarget != null) {
            Glide.with(getApplicationContext()).clear(mArtTarget);
            mArtTarget = null;
        }

        // Bounded target size + .override() so Glide decodes a downscaled bitmap, not SIZE_ORIGINAL.
        mArtTarget = new CustomTarget<Bitmap>(ART_SIZE_PX, ART_SIZE_PX) {
            @Override
            public void onResourceReady(Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                // ORVITUBE(issue #275): our own copy. Glide recycles `resource` once this target is
                // cleared (the next video's load), while the notification and session still hold it:
                // "Can't copy a recycled bitmap" in NotificationCompat.build, on every video.
                if (resource == null || resource.isRecycled()) {
                    mArtwork.fail(request);
                    return;
                }
                Bitmap own;
                try {
                    own = resource.copy(Bitmap.Config.ARGB_8888, false);
                } catch (IllegalStateException | OutOfMemoryError e) {
                    mArtwork.fail(request);
                    return;
                }
                if (own == null) {
                    mArtwork.fail(request);
                    return;
                }
                Video selectedVideo = video();
                if (mArtwork.complete(request, artworkUrl(selectedVideo), own)) {
                    // Artwork can arrive after the last player event. Publish it to the lock screen
                    // now, with the same video identity check used by the notification cache.
                    if (mMediaSession != null) {
                        postSyncSession();
                    }
                }
            }

            @Override
            public void onLoadFailed(@Nullable android.graphics.drawable.Drawable errorDrawable) {
                mArtwork.fail(request);
            }

            @Override
            public void onLoadCleared(@Nullable android.graphics.drawable.Drawable placeholder) {
                // no-op
            }
        };

        Glide.with(getApplicationContext())
                .asBitmap()
                .load(url)
                .override(ART_SIZE_PX, ART_SIZE_PX)
                // ORVITUBE: a hardware bitmap's copy below is a GPU readback, ~250 ms of the main thread.
                .disallowHardwareConfig()
                .into(mArtTarget);

        return null;
    }

    private static String artworkUrl(Video video) {
        return ClickbaitRemover.fitThumbnail(video != null ? video.getCardImageUrl() : null,
                ART_SIZE_PX);
    }

    /** Media keys sent to the session's receiver go to the live session; with none playing, nothing. */
    public static class MediaButtons extends android.content.BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            android.view.KeyEvent key = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
            MediaSessionCompat session = NowPlayingWidget.sSession;
            if (key != null && session != null) {
                session.getController().dispatchMediaButtonEvent(key);
            }
        }
    }
}
