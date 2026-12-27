package com.gauravmusic.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Foreground Media Service with real MediaSession + Notification.MediaStyle
 * (lock-screen/shade Prev, Play/Pause, Next, Close + album art + Bluetooth controls),
 * wake/Wi-Fi locks, AND live Admin notification polling while active.
 */
public class MusicService extends Service {

    public static final String CHANNEL_ID = "gourav_music_playback";
    public static final String ALERT_CHANNEL_ID = "gourav_music_alerts";
    public static final int NOTIF_ID = 4201;

    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_ARTIST = "artist";
    public static final String EXTRA_PLAYING = "playing";
    public static final String EXTRA_ART_URL = "art_url";

    private PowerManager.WakeLock wakeLock;
    private WifiManager.WifiLock wifiLock;
    private MediaSession mediaSession;
    private Handler pollHandler;
    private Runnable pollTask;
    private volatile boolean polling = false;

    private String curTitle = "ZYVORA";
    private String curArtist = "Playing in background";
    private String curArtUrl = "";
    private Bitmap curArtBitmap = null;
    private boolean curPlaying = false;

    @Override
    public void onCreate() {
        super.onCreate();
        createChannels();
        initMediaSession();
        acquireLocks();
        NotifJobService.schedule(this);
        startNotificationPoller();
    }

    private void initMediaSession() {
        try {
            mediaSession = new MediaSession(this, "ZYVORASession");
            mediaSession.setCallback(new MediaSession.Callback() {
                @Override
                public void onPlay() {
                    MainActivity.dispatchMediaCommand("toggle");
                }

                @Override
                public void onPause() {
                    MainActivity.dispatchMediaCommand("toggle");
                }

                @Override
                public void onSkipToNext() {
                    MainActivity.dispatchMediaCommand("next");
                }

                @Override
                public void onSkipToPrevious() {
                    MainActivity.dispatchMediaCommand("prev");
                }

                @Override
                public void onStop() {
                    MainActivity.dispatchMediaCommand("stop");
                    stopSelf();
                }
            });
            mediaSession.setActive(true);
        } catch (Exception ignored) {
        }
    }

    private void updateMediaSession() {
        if (mediaSession == null) return;
        try {
            Bitmap art = curArtBitmap != null
                    ? curArtBitmap
                    : BitmapFactory.decodeResource(getResources(), R.mipmap.ic_launcher);
            MediaMetadata.Builder mb = new MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, curTitle)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, curArtist)
                    .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art);
            mediaSession.setMetadata(mb.build());

            long actions = PlaybackState.ACTION_PLAY
                    | PlaybackState.ACTION_PAUSE
                    | PlaybackState.ACTION_PLAY_PAUSE
                    | PlaybackState.ACTION_SKIP_TO_NEXT
                    | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                    | PlaybackState.ACTION_STOP;
            PlaybackState state = new PlaybackState.Builder()
                    .setActions(actions)
                    .setState(curPlaying ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                            PlaybackState.PLAYBACK_POSITION_UNKNOWN,
                            curPlaying ? 1.0f : 0f)
                    .build();
            mediaSession.setPlaybackState(state);
        } catch (Exception ignored) {
        }
    }

    private void createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            NotificationChannel mediaCh = new NotificationChannel(
                    CHANNEL_ID,
                    "ZYVORA Playback",
                    NotificationManager.IMPORTANCE_LOW
            );
            mediaCh.setDescription("Media player controls in notification shade & lock screen");
            mediaCh.setShowBadge(false);
            mediaCh.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(mediaCh);

            NotificationChannel alertCh = new NotificationChannel(
                    ALERT_CHANNEL_ID,
                    "ZYVORA Announcements",
                    NotificationManager.IMPORTANCE_HIGH
            );
            alertCh.setDescription("Notifications sent by ZYVORA Admin");
            alertCh.setShowBadge(true);
            alertCh.enableVibration(true);
            alertCh.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(alertCh);
        }
    }

    public static void showAdminAlert(Context ctx, int id, String title, String message, String songQuery) {
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = nm.getNotificationChannel(ALERT_CHANNEL_ID);
                if (ch == null) {
                    ch = new NotificationChannel(ALERT_CHANNEL_ID, "ZYVORA Announcements", NotificationManager.IMPORTANCE_HIGH);
                    ch.enableVibration(true);
                    ch.setShowBadge(true);
                    ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
                    nm.createNotificationChannel(ch);
                }
            }
            Intent openApp = new Intent(ctx, MainActivity.class);
            openApp.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            if (songQuery != null && !songQuery.isEmpty()) {
                openApp.putExtra("notif_song_query", songQuery);
            }
            PendingIntent pi = PendingIntent.getActivity(
                    ctx, 7000 + Math.abs(id % 1000), openApp,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            Bitmap largeIcon = BitmapFactory.decodeResource(ctx.getResources(), R.mipmap.ic_launcher);
            Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? new Notification.Builder(ctx, ALERT_CHANNEL_ID)
                    : new Notification.Builder(ctx);
            b.setSmallIcon(R.drawable.ic_stat_music)
                    .setLargeIcon(largeIcon)
                    .setContentTitle(title == null || title.isEmpty() ? "ZYVORA" : title)
                    .setContentText(message == null ? "" : message)
                    .setStyle(new Notification.BigTextStyle().bigText(message == null ? "" : message))
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .setColor(0xFFD90B0B)
                    .setDefaults(Notification.DEFAULT_ALL)
                    .setVisibility(Notification.VISIBILITY_PUBLIC);
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                b.setPriority(Notification.PRIORITY_HIGH);
            }
            nm.notify(8000 + Math.abs(id % 1000), b.build());
        } catch (Exception ignored) {
        }
    }

    private void startNotificationPoller() {
        pollHandler = new Handler(Looper.getMainLooper());
        polling = true;
        pollTask = new Runnable() {
            @Override
            public void run() {
                if (!polling) return;
                new Thread(() -> NotifJobService.fetchAndNotify(getApplicationContext())).start();
                pollHandler.postDelayed(this, 25000L);
            }
        };
        pollHandler.postDelayed(pollTask, 4000L);
    }

    private void fetchArtworkAsync(String artUrl) {
        if (artUrl == null || artUrl.isEmpty() || !artUrl.startsWith("http")) return;
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(artUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setDoInput(true);
                conn.connect();
                if (conn.getResponseCode() != 200) return;
                InputStream is = conn.getInputStream();
                Bitmap bmp = BitmapFactory.decodeStream(is);
                is.close();
                if (bmp != null && artUrl.equals(curArtUrl)) {
                    curArtBitmap = bmp;
                    new Handler(Looper.getMainLooper()).post(this::refreshNotification);
                }
            } catch (Exception ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void acquireLocks() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm != null && wakeLock == null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ZYVORA::AudioWakeLock");
                wakeLock.setReferenceCounted(false);
                wakeLock.acquire();
            }
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null && wifiLock == null) {
                int mode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                        ? WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                        : WifiManager.WIFI_MODE_FULL_HIGH_PERF;
                wifiLock = wm.createWifiLock(mode, "ZYVORA::AudioWifiLock");
                wifiLock.setReferenceCounted(false);
                wifiLock.acquire();
            }
        } catch (Exception ignored) {
        }
    }

    private void releaseLocks() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
            if (wifiLock != null && wifiLock.isHeld()) wifiLock.release();
        } catch (Exception ignored) {
        }
        wakeLock = null;
        wifiLock = null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            if (intent.hasExtra(EXTRA_TITLE)) {
                String t = intent.getStringExtra(EXTRA_TITLE);
                if (t != null && !t.isEmpty()) curTitle = t;
            }
            if (intent.hasExtra(EXTRA_ARTIST)) {
                String a = intent.getStringExtra(EXTRA_ARTIST);
                if (a != null && !a.isEmpty()) curArtist = a;
            }
            curPlaying = intent.getBooleanExtra(EXTRA_PLAYING, curPlaying);
            if (intent.hasExtra(EXTRA_ART_URL)) {
                String au = intent.getStringExtra(EXTRA_ART_URL);
                if (au != null && !au.equals(curArtUrl)) {
                    curArtUrl = au;
                    curArtBitmap = null;
                    fetchArtworkAsync(au);
                }
            }
        }
        updateMediaSession();
        Notification notif = buildNotification();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIF_ID, notif);
        }
        if (curPlaying) acquireLocks();
        return START_STICKY;
    }

    private void refreshNotification() {
        try {
            updateMediaSession();
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NOTIF_ID, buildNotification());
        } catch (Exception ignored) {
        }
    }

    private PendingIntent actionIntent(String action, int reqCode) {
        Intent i = new Intent(this, MediaActionReceiver.class);
        i.setAction(action);
        return PendingIntent.getBroadcast(this, reqCode, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private Notification buildNotification() {
        Intent openApp = new Intent(this, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentPi = PendingIntent.getActivity(this, 0, openApp, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Bitmap largeIcon = curArtBitmap != null
                ? curArtBitmap
                : BitmapFactory.decodeResource(getResources(), R.mipmap.ic_launcher);

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        Notification.MediaStyle style = new Notification.MediaStyle()
                .setShowActionsInCompactView(0, 1, 2);
        if (mediaSession != null) {
            style.setMediaSession(mediaSession.getSessionToken());
        }

        builder.setSmallIcon(R.drawable.ic_stat_music)
                .setLargeIcon(largeIcon)
                .setContentTitle(curTitle == null || curTitle.isEmpty() ? "ZYVORA" : curTitle)
                .setContentText(curArtist == null || curArtist.isEmpty() ? "Playing in background" : curArtist)
                .setContentIntent(contentPi)
                .setOngoing(curPlaying)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setColor(0xFFD90B0B)
                .setCategory(Notification.CATEGORY_TRANSPORT)
                .setStyle(style)
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_media_previous, "Previous",
                        actionIntent(MediaActionReceiver.ACTION_PREV, 1)).build())
                .addAction(new Notification.Action.Builder(
                        curPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                        curPlaying ? "Pause" : "Play",
                        actionIntent(MediaActionReceiver.ACTION_TOGGLE, 2)).build())
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_media_next, "Next",
                        actionIntent(MediaActionReceiver.ACTION_NEXT, 3)).build())
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_menu_close_clear_cancel, "Close",
                        actionIntent(MediaActionReceiver.ACTION_STOP, 4)).build());

        return builder.build();
    }

    @Override
    public void onDestroy() {
        polling = false;
        if (pollHandler != null && pollTask != null) pollHandler.removeCallbacks(pollTask);
        if (mediaSession != null) {
            try {
                mediaSession.setActive(false);
                mediaSession.release();
            } catch (Exception ignored) {
            }
            mediaSession = null;
        }
        releaseLocks();
        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
