package com.gauravmusic.app;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * True system-wide floating lyrics overlay (TYPE_APPLICATION_OVERLAY) that stays
 * visible over Home screen and other apps even when ZYVORA is minimized,
 * until the user explicitly taps the close (×) button.
 */
public class FloatingLyricsService extends Service {

    public static final String ACTION_SHOW = "com.gauravmusic.app.FLOAT_SHOW";
    public static final String ACTION_UPDATE = "com.gauravmusic.app.FLOAT_UPDATE";
    public static final String ACTION_HIDE = "com.gauravmusic.app.FLOAT_HIDE";

    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_ARTIST = "artist";
    public static final String EXTRA_CUR = "cur";
    public static final String EXTRA_NEXT = "next";
    public static final String EXTRA_PLAYING = "playing";

    private WindowManager wm;
    private View overlayView;
    private WindowManager.LayoutParams params;
    private TextView tvTitle, tvCur, tvNext, tvPlay;
    private static volatile boolean running = false;

    public static boolean isRunning() {
        return running;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    private void ensureOverlay() {
        if (overlayView != null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }

        int layoutType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        int widthPx = Math.min((int) (getResources().getDisplayMetrics().widthPixels * 0.88f), 920);
        params = new WindowManager.LayoutParams(
                widthPx,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        params.y = 220;

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#EB0E0A0B"));
        bg.setCornerRadius(36f);
        bg.setStroke(2, Color.parseColor("#88D90B0B"));
        card.setBackground(bg);
        card.setPadding(30, 22, 30, 22);

        // Header row (drag handle + title + close)
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        tvTitle = new TextView(this);
        tvTitle.setText("ZYVORA");
        tvTitle.setTextColor(Color.parseColor("#E51919"));
        tvTitle.setTextSize(12f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvTitle.setSingleLine(true);
        tvTitle.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        hdr.addView(tvTitle, tlp);

        TextView tvOpen = makeChip("↗", "#22F7ECCE", "#F7ECCE");
        tvOpen.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
        });
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(62, 62);
        olp.rightMargin = 12;
        hdr.addView(tvOpen, olp);

        TextView tvClose = makeChip("×", "#44D90B0B", "#FAF6EC");
        tvClose.setOnClickListener(v -> stopSelf());
        hdr.addView(tvClose, new LinearLayout.LayoutParams(62, 62));
        card.addView(hdr);

        // Current synced lyric line
        tvCur = new TextView(this);
        tvCur.setText("Play a song to view floating lyrics");
        tvCur.setTextColor(Color.parseColor("#F7ECCE"));
        tvCur.setTextSize(16.5f);
        tvCur.setTypeface(Typeface.DEFAULT_BOLD);
        tvCur.setGravity(Gravity.CENTER);
        tvCur.setPadding(8, 18, 8, 6);
        tvCur.setMaxLines(2);
        tvCur.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(tvCur);

        // Next lyric preview
        tvNext = new TextView(this);
        tvNext.setText("");
        tvNext.setTextColor(Color.parseColor("#77F7ECCE"));
        tvNext.setTextSize(12.5f);
        tvNext.setGravity(Gravity.CENTER);
        tvNext.setPadding(8, 0, 8, 14);
        tvNext.setSingleLine(true);
        tvNext.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(tvNext);

        // Controls row
        LinearLayout ctrls = new LinearLayout(this);
        ctrls.setOrientation(LinearLayout.HORIZONTAL);
        ctrls.setGravity(Gravity.CENTER);

        TextView tvPrev = makeChip("⏮", "#1CF7ECCE", "#FAF6EC");
        tvPrev.setOnClickListener(v -> MainActivity.dispatchMediaCommand("prev"));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(82, 64);
        clp.leftMargin = 12;
        clp.rightMargin = 12;
        ctrls.addView(tvPrev, clp);

        tvPlay = makeChip("▶", "#FFF7ECCE", "#060505");
        tvPlay.setOnClickListener(v -> MainActivity.dispatchMediaCommand("toggle"));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(98, 68);
        plp.leftMargin = 12;
        plp.rightMargin = 12;
        ctrls.addView(tvPlay, plp);

        TextView tvNextBtn = makeChip("⏭", "#1CF7ECCE", "#FAF6EC");
        tvNextBtn.setOnClickListener(v -> MainActivity.dispatchMediaCommand("next"));
        ctrls.addView(tvNextBtn, clp);
        card.addView(ctrls);

        // Smooth drag anywhere across phone screen
        card.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;
            @Override
            public boolean onTouch(View v, MotionEvent ev) {
                if (params == null) return false;
                switch (ev.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = ev.getRawX();
                        initialTouchY = ev.getRawY();
                        return false;
                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (ev.getRawX() - initialTouchX);
                        params.y = initialY + (int) (ev.getRawY() - initialTouchY);
                        try { wm.updateViewLayout(overlayView, params); } catch (Exception ignored) {}
                        return true;
                }
                return false;
            }
        });

        overlayView = card;
        try {
            wm.addView(overlayView, params);
            running = true;
        } catch (Exception e) {
            overlayView = null;
            running = false;
            stopSelf();
        }
    }

    private TextView makeChip(String text, String bgHex, String fgHex) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor(fgHex));
        tv.setTextSize(15f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor(bgHex));
        d.setCornerRadius(999f);
        tv.setBackground(d);
        return tv;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_HIDE.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        ensureOverlay();
        if (intent != null && overlayView != null) {
            String title = intent.getStringExtra(EXTRA_TITLE);
            String artist = intent.getStringExtra(EXTRA_ARTIST);
            String cur = intent.getStringExtra(EXTRA_CUR);
            String next = intent.getStringExtra(EXTRA_NEXT);
            boolean playing = intent.getBooleanExtra(EXTRA_PLAYING, false);
            if (tvTitle != null && title != null && !title.isEmpty()) {
                tvTitle.setText(title + (artist != null && !artist.isEmpty() ? " · " + artist : ""));
            }
            if (tvCur != null && cur != null && !cur.isEmpty()) tvCur.setText(cur);
            if (tvNext != null && next != null) tvNext.setText(next);
            if (tvPlay != null) tvPlay.setText(playing ? "❚❚" : "▶");
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (overlayView != null && wm != null) {
            try { wm.removeView(overlayView); } catch (Exception ignored) {}
            overlayView = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
