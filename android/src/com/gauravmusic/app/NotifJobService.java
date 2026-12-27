package com.gauravmusic.app;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Periodic background JobService that checks for new Admin notifications
 * even when the user has completely closed ZYVORA or rebooted the phone.
 */
public class NotifJobService extends JobService {

    public static final int JOB_ID = 9421;
    private static final String NOTIF_API = "https://zyvora.crazygouravdata.workers.dev/api/notifications/latest?since=";

    public static void schedule(Context ctx) {
        try {
            JobScheduler js = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null) return;
            ComponentName cn = new ComponentName(ctx, NotifJobService.class);
            JobInfo.Builder b = new JobInfo.Builder(JOB_ID, cn)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                b.setPeriodic(15L * 60L * 1000L, 5L * 60L * 1000L);
            } else {
                b.setPeriodic(15L * 60L * 1000L);
            }
            js.schedule(b.build());
        } catch (Exception ignored) {
        }
    }

    public static void fetchAndNotify(Context ctx) {
        HttpURLConnection conn = null;
        try {
            SharedPreferences prefs = ctx.getSharedPreferences("gourav_music_prefs", Context.MODE_PRIVATE);
            int lastId = prefs.getInt("last_notif_id", 0);
            URL url = new URL(NOTIF_API + lastId);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestMethod("GET");
            if (conn.getResponseCode() != 200) return;

            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();

            JSONObject obj = new JSONObject(sb.toString());
            JSONArray items = obj.optJSONArray("items");
            if (items == null || items.length() == 0) return;

            int maxId = lastId;
            boolean firstSeed = (lastId == 0 && !prefs.contains("notif_seeded"));
            for (int i = 0; i < items.length(); i++) {
                JSONObject n = items.getJSONObject(i);
                int nid = n.optInt("id", 0);
                if (nid > maxId) maxId = nid;
                if (!firstSeed && nid > lastId) {
                    MusicService.showAdminAlert(
                            ctx,
                            nid,
                            n.optString("title"),
                            n.optString("message"),
                            n.optString("songQuery")
                    );
                }
            }
            prefs.edit().putInt("last_notif_id", maxId).putBoolean("notif_seeded", true).apply();
        } catch (Exception ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        new Thread(() -> {
            try {
                fetchAndNotify(getApplicationContext());
            } finally {
                jobFinished(params, false);
            }
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
