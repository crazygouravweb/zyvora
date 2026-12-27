package com.gauravmusic.app;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import org.json.JSONArray;
import android.provider.Settings;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

public class MainActivity extends Activity {

    private static final String APP_URL = "https://zyvora.crazygouravdata.workers.dev/?app=1";
    private static final String APP_HOST = "zyvora.crazygouravdata.workers.dev";
    private static final int FILE_CHOOSER_REQUEST = 1001;
    private static final int NOTIF_PERM_REQUEST = 2001;
    private static final int AUDIO_PERM_REQUEST = 3001;
    private PermissionRequest pendingMicRequest = null;

    private static WeakReference<MainActivity> instanceRef = new WeakReference<>(null);

    private FrameLayout rootLayout;
    private BackgroundWebView webView;
    private LinearLayout splashOverlay;
    private LinearLayout offlineOverlay;
    private View customVideoView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private ValueCallback<Uri[]> filePathCallback;
    private long lastBackPress = 0L;
    private boolean firstPageLoaded = false;

    public static void dispatchMediaCommand(String cmd) {
        MainActivity act = instanceRef.get();
        if (act == null || act.webView == null) return;
        act.runOnUiThread(() -> {
            if ("stop".equals(cmd)) {
                act.webView.setKeepPlaybackAlive(false);
            }
            act.webView.evaluateJavascript(
                    "if(window.__gmNativeCmd){window.__gmNativeCmd('" + cmd + "');}",
                    null
            );
        });
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        instanceRef = new WeakReference<>(this);
        // Schedule persistent background Admin notification checks even when app is closed!
        NotifJobService.schedule(this);

        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#060505"));
        window.setNavigationBarColor(Color.parseColor("#060505"));

        // Brand the Recents task card cleanly like a native app
        try {
            Bitmap taskIcon = BitmapFactory.decodeResource(getResources(), R.mipmap.ic_launcher);
            if (Build.VERSION.SDK_INT >= 28) {
                setTaskDescription(new ActivityManager.TaskDescription("ZYVORA", R.mipmap.ic_launcher, Color.parseColor("#060505")));
            } else if (Build.VERSION.SDK_INT >= 21) {
                setTaskDescription(new ActivityManager.TaskDescription("ZYVORA", taskIcon, Color.parseColor("#060505")));
            }
        } catch (Exception ignored) {
        }

        // Request notification permission on Android 13+ so lock-screen media controls & admin alerts show up
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIF_PERM_REQUEST);
            }
        }

        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.parseColor("#060505"));

        webView = new BackgroundWebView(this);
        webView.setBackgroundColor(Color.parseColor("#060505"));
        setupWebView();
        rootLayout.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        offlineOverlay = buildOfflineOverlay();
        offlineOverlay.setVisibility(View.GONE);
        rootLayout.addView(offlineOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        splashOverlay = buildSplashOverlay();
        rootLayout.addView(splashOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        setContentView(rootLayout);

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
            splashOverlay.setVisibility(View.GONE);
            firstPageLoaded = true;
        } else {
            webView.loadUrl(APP_URL);
        }
        handleNotifIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotifIntent(intent);
    }

    private void handleNotifIntent(Intent intent) {
        if (intent == null) return;
        String q = intent.getStringExtra("notif_song_query");
        if (q != null && !q.trim().isEmpty() && webView != null) {
            String safe = q.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ");
            webView.postDelayed(() -> webView.evaluateJavascript(
                    "if(window.__gmOpenQuery)window.__gmOpenQuery('" + safe + "');", null
            ), 800);
        }
    }

    private LinearLayout buildSplashOverlay() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.parseColor("#060505"));
        box.setPadding(64, 64, 64, 64);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.splash_logo);
        logo.setScaleX(0.76f);
        logo.setScaleY(0.76f);
        logo.setAlpha(0f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(250, 250);
        lp.bottomMargin = 40;
        box.addView(logo, lp);
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(520).setInterpolator(new DecelerateInterpolator()).start();

        TextView title = new TextView(this);
        title.setText("ZYVORA");
        title.setTextColor(Color.parseColor("#F7ECCE"));
        title.setTextSize(28f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(0.03f);
        title.setGravity(Gravity.CENTER);
        title.setAlpha(0f);
        box.addView(title);
        title.animate().alpha(1f).setStartDelay(120).setDuration(420).start();

        TextView tag = new TextView(this);
        tag.setText("STUDIO · 8D AUDIO");
        tag.setTextColor(Color.parseColor("#E51919"));
        tag.setTextSize(11f);
        tag.setLetterSpacing(0.22f);
        tag.setPadding(0, 12, 0, 56);
        tag.setGravity(Gravity.CENTER);
        tag.setAlpha(0f);
        box.addView(tag);
        tag.animate().alpha(1f).setStartDelay(220).setDuration(420).start();

        ProgressBar pb = new ProgressBar(this);
        pb.setIndeterminate(true);
        box.addView(pb, new LinearLayout.LayoutParams(64, 64));

        return box;
    }

    private void setupWebView() {
        // Native app polish: zero browser overscroll glow, zero scrollbars, zero zoom, zero long-press text menu
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);
        webView.setLongClickable(false);
        webView.setHapticFeedbackEnabled(true);
        webView.setOnLongClickListener(v -> true);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setTextZoom(100);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(false);

        // Clean mobile UA + explicit app identifier so the website hides Admin & API Console immediately
        String ua = settings.getUserAgentString();
        if (ua != null) {
            ua = ua.replace("; wv", "").replace("Version/4.0 ", "");
            settings.setUserAgentString(ua + " ZYVORAApp/13.0");
        }

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        webView.addJavascriptInterface(new AppBridge(), "GauravMusicApp");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (uri == null) return false;
                String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
                String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase();

                // Block Admin Panel / API console routes inside the native app
                String path = uri.getPath() == null ? "" : uri.getPath().toLowerCase();
                if ((host.equals(APP_HOST) || host.equals("gourav-music.crazygouravdata.workers.dev")) && (path.startsWith("/admin") || path.startsWith("/api-console"))) {
                    view.loadUrl(APP_URL);
                    return true;
                }

                // Keep website & YouTube player embeds inside app
                if ((host.equals(APP_HOST) || host.equals("gourav-music.crazygouravdata.workers.dev"))
                        || host.endsWith(".youtube.com")
                        || host.endsWith(".youtube-nocookie.com")
                        || host.endsWith(".googlevideo.com")
                        || host.endsWith(".ytimg.com")
                        || host.endsWith(".dzcdn.net")
                        || host.endsWith(".googleusercontent.com")) {
                    return false;
                }

                // Open Telegram (t.me / tg://) & external links natively
                if (scheme.equals("tg") || scheme.equals("mailto") || scheme.equals("tel")
                        || host.equals("t.me") || host.endsWith(".telegram.me") || host.endsWith(".telegram.org")
                        || scheme.equals("https") || scheme.equals("http")) {
                    openExternalUrl(uri);
                    return true;
                }
                return false;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                offlineOverlay.setVisibility(View.GONE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                CookieManager.getInstance().flush();
                // Extra guarantee: enforce app-mode class on documentElement even if cached
                view.evaluateJavascript(
                        "document.documentElement.classList.add('is-android-app');if(window.__applyAppMode)window.__applyAppMode();",
                        null
                );
                if (!firstPageLoaded) {
                    firstPageLoaded = true;
                    splashOverlay.animate().alpha(0f).scaleX(1.06f).scaleY(1.06f).setDuration(380).setInterpolator(new DecelerateInterpolator()).withEndAction(() -> splashOverlay.setVisibility(View.GONE)).start();
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request.isForMainFrame()) {
                    splashOverlay.setVisibility(View.GONE);
                    offlineOverlay.setVisibility(View.VISIBLE);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customVideoView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customVideoView = view;
                customViewCallback = callback;
                webView.setVisibility(View.GONE);
                rootLayout.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));
            }

            @Override
            public void onHideCustomView() {
                if (customVideoView == null) return;
                rootLayout.removeView(customVideoView);
                customVideoView = null;
                webView.setVisibility(View.VISIBLE);
                if (customViewCallback != null) {
                    customViewCallback.onCustomViewHidden();
                    customViewCallback = null;
                }
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (filePathCallback != null) filePathCallback.onReceiveValue(null);
                filePathCallback = callback;
                try {
                    startActivityForResult(params.createIntent(), FILE_CHOOSER_REQUEST);
                } catch (ActivityNotFoundException e) {
                    filePathCallback = null;
                    Toast.makeText(MainActivity.this, "No file picker found", Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;
            }

            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        for (String r : request.getResources()) {
                            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(r)) {
                                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                    request.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
                                } else {
                                    pendingMicRequest = request;
                                    requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, AUDIO_PERM_REQUEST);
                                }
                                return;
                            }
                        }
                    }
                    request.deny();
                });
            }
        });
    }

    private LinearLayout buildOfflineOverlay() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.parseColor("#060505"));
        box.setPadding(64, 64, 64, 64);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.splash_logo);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(176, 176);
        lp.bottomMargin = 32;
        box.addView(logo, lp);

        TextView title = new TextView(this);
        title.setText("You're Offline");
        title.setTextColor(Color.parseColor("#F7ECCE"));
        title.setTextSize(24f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Internet connection needed to stream music.\nTap retry once you are back online.");
        sub.setTextColor(Color.parseColor("#B4A89C"));
        sub.setTextSize(14f);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 20, 0, 44);
        box.addView(sub);

        Button retry = new Button(this);
        retry.setText("Retry Connection");
        retry.setAllCaps(false);
        retry.setTextSize(15f);
        retry.setTypeface(Typeface.DEFAULT_BOLD);
        retry.setTextColor(Color.parseColor("#FAF6EC"));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(Color.parseColor("#D90B0B"));
        pillBg.setCornerRadius(999f);
        retry.setBackground(pillBg);
        retry.setPadding(64, 24, 64, 24);
        retry.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            offlineOverlay.setVisibility(View.GONE);
            webView.loadUrl(APP_URL);
        });
        box.addView(retry);
        return box;
    }

    private void openExternalUrl(Uri uri) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No app available to open link", Toast.LENGTH_SHORT).show();
        }
    }

    private void startOrUpdateService(String title, String artist, boolean playing) {
        startOrUpdateService(title, artist, playing, "");
    }

    private void startOrUpdateService(String title, String artist, boolean playing, String artUrl) {
        try {
            Intent svc = new Intent(this, MusicService.class);
            svc.putExtra(MusicService.EXTRA_TITLE, title);
            svc.putExtra(MusicService.EXTRA_ARTIST, artist);
            svc.putExtra(MusicService.EXTRA_PLAYING, playing);
            if (artUrl != null && !artUrl.isEmpty()) {
                svc.putExtra(MusicService.EXTRA_ART_URL, artUrl);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(svc);
            } else {
                startService(svc);
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == AUDIO_PERM_REQUEST && pendingMicRequest != null) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                pendingMicRequest.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
            } else {
                pendingMicRequest.deny();
                Toast.makeText(this, "Microphone permission needed to recognize music", Toast.LENGTH_SHORT).show();
            }
            pendingMicRequest = null;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQUEST) {
            if (filePathCallback == null) return;
            Uri[] results = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (customVideoView != null) {
            webView.getWebChromeClient().onHideCustomView();
            return;
        }
        // Let the SPA handle modals, Now Playing stage, Album/Playlist views & tab history like a real native app!
        if (webView != null) {
            webView.evaluateJavascript("window.__gmHandleBack ? window.__gmHandleBack() : false", value -> {
                if ("true".equals(value)) {
                    // Handled inside app (closed modal / stage / popped screen back toward Home)
                    return;
                }
                if (webView.canGoBack()) {
                    webView.goBack();
                    return;
                }
                // At root Home: NEVER kill the app! Move cleanly to background/Recents just like Spotify / WhatsApp!
                try {
                    moveTaskToBack(true);
                } catch (Exception ignored) {
                }
            });
            return;
        }
        try {
            moveTaskToBack(true);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onPause() {
        // Persist exact playback position before user leaves or swipes app from Recents
        if (webView != null) {
            try {
                webView.evaluateJavascript("if(window.__gmSaveStateNow)window.__gmSaveStateNow(true);", null);
            } catch (Exception ignored) {
            }
        }
        // DO NOT call webView.onPause() or webView.pauseTimers() so music continues on Home press & screen lock!
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.resumeTimers();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    protected void onDestroy() {
        // Only destroy & stop service when app is explicitly destroyed while paused
        if (!webView.isKeepPlaybackAlive()) {
            stopService(new Intent(this, MusicService.class));
        }
        if (instanceRef.get() == this) {
            instanceRef.clear();
        }
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }

    private String cachedDeviceId = null;

    private synchronized String computeDeviceId() {
        if (cachedDeviceId != null && !cachedDeviceId.isEmpty()) {
            return cachedDeviceId;
        }
        try {
            String androidId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
            if (androidId != null && !androidId.trim().isEmpty()) {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] hash = md.digest((androidId.trim() + ":gouravmusic").getBytes(StandardCharsets.UTF_8));
                StringBuilder hex = new StringBuilder("and_");
                for (int i = 0; i < 12 && i < hash.length; i++) {
                    String h = Integer.toHexString(0xff & hash[i]);
                    if (h.length() == 1) hex.append('0');
                    hex.append(h);
                }
                cachedDeviceId = hex.toString();
                return cachedDeviceId;
            }
        } catch (Exception ignored) {
        }
        // Fallback: persistent random device ID stored in SharedPreferences
        SharedPreferences prefs = getSharedPreferences("gourav_music_prefs", MODE_PRIVATE);
        String saved = prefs.getString("device_id", null);
        if (saved == null || saved.isEmpty()) {
            saved = "and_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
            prefs.edit().putString("device_id", saved).apply();
        }
        cachedDeviceId = saved;
        return cachedDeviceId;
    }

    private class AppBridge {
        @JavascriptInterface
        public boolean isApp() {
            return true;
        }

        @JavascriptInterface
        public String getPlatform() {
            return "android";
        }

        @JavascriptInterface
        public String getVersion() {
            return "12.0.0";
        }

        @JavascriptInterface
        public void scheduleBackgroundNotifications() {
            NotifJobService.schedule(MainActivity.this);
        }

        // ---- Native Haptic Feedback & Clean Minimize ----
        @JavascriptInterface
        public void haptic(String type) {
            runOnUiThread(() -> {
                if (rootLayout == null) return;
                int code = HapticFeedbackConstants.VIRTUAL_KEY;
                if ("light".equals(type) || "tick".equals(type)) {
                    code = Build.VERSION.SDK_INT >= 21 ? HapticFeedbackConstants.CLOCK_TICK : HapticFeedbackConstants.VIRTUAL_KEY;
                } else if ("heavy".equals(type) || "confirm".equals(type)) {
                    code = HapticFeedbackConstants.LONG_PRESS;
                }
                try {
                    rootLayout.performHapticFeedback(code, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
                } catch (Exception ignored) {
                }
            });
        }

        @JavascriptInterface
        public void minimizeApp() {
            runOnUiThread(() -> {
                try {
                    moveTaskToBack(true);
                } catch (Exception ignored) {
                }
            });
        }

        // ---- Permanent Native Playback State (last played song & exact paused timestamp!) ----
        @JavascriptInterface
        public void savePlaybackState(String stateJson) {
            if (stateJson == null) return;
            getSharedPreferences("gourav_music_prefs", MODE_PRIVATE).edit()
                    .putString("playback_state", stateJson)
                    .apply();
        }

        @JavascriptInterface
        public String getPlaybackState() {
            return getSharedPreferences("gourav_music_prefs", MODE_PRIVATE).getString("playback_state", "");
        }

        @JavascriptInterface
        public void clearPlaybackState() {
            getSharedPreferences("gourav_music_prefs", MODE_PRIVATE).edit()
                    .remove("playback_state")
                    .apply();
        }

        // ---- Permanent Native Auth Storage (survives swiping app from Recents!) ----
        @JavascriptInterface
        public void saveAuth(String token, String userJson) {
            getSharedPreferences("gourav_music_prefs", MODE_PRIVATE).edit()
                    .putString("auth_token", token == null ? "" : token)
                    .putString("auth_user", userJson == null ? "" : userJson)
                    .apply();
        }

        @JavascriptInterface
        public String getAuthToken() {
            return getSharedPreferences("gourav_music_prefs", MODE_PRIVATE).getString("auth_token", "");
        }

        @JavascriptInterface
        public String getAuthUser() {
            return getSharedPreferences("gourav_music_prefs", MODE_PRIVATE).getString("auth_user", "");
        }

        @JavascriptInterface
        public void clearAuth() {
            getSharedPreferences("gourav_music_prefs", MODE_PRIVATE).edit()
                    .remove("auth_token")
                    .remove("auth_user")
                    .apply();
        }

        // ---- Native System-Wide Floating Lyrics Overlay (shows over ALL apps & Home!) ----
        @JavascriptInterface
        public boolean hasOverlayPermission() {
            return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(MainActivity.this);
        }

        @JavascriptInterface
        public void requestOverlayPermission() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(MainActivity.this)) {
                    try {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + getPackageName()));
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        Toast.makeText(MainActivity.this, "Enable 'Display over other apps' for Floating Lyrics", Toast.LENGTH_LONG).show();
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Open App Settings → Display over other apps", Toast.LENGTH_LONG).show();
                    }
                }
            });
        }

        @JavascriptInterface
        public boolean showFloatingLyrics(String title, String artist, String cur, String next, boolean playing) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(MainActivity.this)) {
                requestOverlayPermission();
                return false;
            }
            try {
                Intent i = new Intent(MainActivity.this, FloatingLyricsService.class);
                i.setAction(FloatingLyricsService.ACTION_SHOW);
                i.putExtra(FloatingLyricsService.EXTRA_TITLE, title);
                i.putExtra(FloatingLyricsService.EXTRA_ARTIST, artist);
                i.putExtra(FloatingLyricsService.EXTRA_CUR, cur);
                i.putExtra(FloatingLyricsService.EXTRA_NEXT, next);
                i.putExtra(FloatingLyricsService.EXTRA_PLAYING, playing);
                startService(i);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public void updateFloatingLyrics(String title, String artist, String cur, String next, boolean playing) {
            if (!FloatingLyricsService.isRunning()) return;
            try {
                Intent i = new Intent(MainActivity.this, FloatingLyricsService.class);
                i.setAction(FloatingLyricsService.ACTION_UPDATE);
                i.putExtra(FloatingLyricsService.EXTRA_TITLE, title);
                i.putExtra(FloatingLyricsService.EXTRA_ARTIST, artist);
                i.putExtra(FloatingLyricsService.EXTRA_CUR, cur);
                i.putExtra(FloatingLyricsService.EXTRA_NEXT, next);
                i.putExtra(FloatingLyricsService.EXTRA_PLAYING, playing);
                startService(i);
            } catch (Exception ignored) {
            }
        }

        @JavascriptInterface
        public void hideFloatingLyrics() {
            try {
                stopService(new Intent(MainActivity.this, FloatingLyricsService.class));
            } catch (Exception ignored) {
            }
        }

        @JavascriptInterface
        public boolean isFloatingLyricsOpen() {
            return FloatingLyricsService.isRunning();
        }

        private Equalizer eqInstance = null;
        private BassBoost bassInstance = null;
        private String lastEqStatus = "Initializing DSP…";

        @JavascriptInterface
        public String getEqualizerStatus() {
            return lastEqStatus;
        }

        @JavascriptInterface
        public boolean setEqualizer(String gainsJson) {
            boolean eqOk = false;
            boolean bassOk = false;
            try {
                JSONArray arr = new JSONArray(gainsJson);
                try {
                    if (eqInstance == null) {
                        eqInstance = new Equalizer(1000, 0);
                    }
                    short bands = eqInstance.getNumberOfBands();
                    short[] range = eqInstance.getBandLevelRange();
                    short minLvl = range[0];
                    short maxLvl = range[1];
                    for (short b = 0; b < bands; b++) {
                        int idx = Math.min(arr.length() - 1, (int) Math.floor((b * (double) arr.length()) / Math.max(1, bands)));
                        double db = arr.optDouble(idx, 0.0);
                        double clamped = Math.max(-12.0, Math.min(12.0, db));
                        int mb = (int) Math.round(clamped * 100.0);
                        mb = Math.max(minLvl, Math.min(maxLvl, mb));
                        eqInstance.setBandLevel(b, (short) mb);
                    }
                    eqInstance.setEnabled(true);
                    eqOk = true;
                } catch (Exception ignored) {
                    eqInstance = null;
                }
                try {
                    if (bassInstance == null) {
                        bassInstance = new BassBoost(1000, 0);
                    }
                    double subDb = arr.optDouble(0, 0.0);
                    short strength = (short) Math.max(0, Math.min(1000, Math.round(((subDb + 0.0) / 12.0) * 1000.0)));
                    bassInstance.setStrength(strength);
                    bassInstance.setEnabled(strength > 0);
                    bassOk = true;
                } catch (Exception ignored) {
                    bassInstance = null;
                }
                if (eqOk && bassOk) lastEqStatus = "Android Hardware EQ + BassBoost Active";
                else if (eqOk) lastEqStatus = "Android Hardware EQ Active";
                else if (bassOk) lastEqStatus = "Android BassBoost Active";
                else lastEqStatus = "Device ROM restricts global EQ (use Tone Demo / Direct Stream)";
                return eqOk || bassOk;
            } catch (Exception e) {
                lastEqStatus = "EQ unavailable on this device";
                return false;
            }
        }

        @JavascriptInterface
        public void showNotification(int id, String title, String message, String songQuery) {
            runOnUiThread(() -> MusicService.showAdminAlert(MainActivity.this, id, title, message, songQuery));
        }

        @JavascriptInterface
        public void shareText(String title, String text) {
            if (text == null || text.isEmpty()) return;
            runOnUiThread(() -> {
                try {
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType("text/plain");
                    send.putExtra(Intent.EXTRA_SUBJECT, title == null ? "ZYVORA" : title);
                    send.putExtra(Intent.EXTRA_TEXT, text);
                    startActivity(Intent.createChooser(send, "Share Song"));
                } catch (Exception ignored) {
                }
            });
        }

        @JavascriptInterface
        public String getDeviceId() {
            return computeDeviceId();
        }

        @JavascriptInterface
        public String getAppIcon() {
            return "default";
        }

        @JavascriptInterface
        public boolean setAppIcon(String style) {
            return true;
        }

        @JavascriptInterface
        public void updateNowPlaying(String title, String artist, boolean playing) {
            updateNowPlaying(title, artist, playing, "");
        }

        @JavascriptInterface
        public void updateNowPlaying(String title, String artist, boolean playing, String artUrl) {
            runOnUiThread(() -> {
                webView.setKeepPlaybackAlive(playing);
                startOrUpdateService(title, artist, playing, artUrl == null ? "" : artUrl);
            });
        }

        @JavascriptInterface
        public void stopBackgroundService() {
            runOnUiThread(() -> {
                webView.setKeepPlaybackAlive(false);
                stopService(new Intent(MainActivity.this, MusicService.class));
            });
        }

        @JavascriptInterface
        public void openExternal(String url) {
            if (url != null && !url.isEmpty()) {
                runOnUiThread(() -> openExternalUrl(Uri.parse(url)));
            }
        }

        @JavascriptInterface
        public void reload() {
            runOnUiThread(() -> webView.reload());
        }

        @JavascriptInterface
        public void showToast(String message) {
            if (message != null) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show());
            }
        }
    }
}
