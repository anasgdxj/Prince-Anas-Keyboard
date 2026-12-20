package com.anasgdxj.princekeyboard.ui;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Official release checker and Telegram shortcuts/update hub. */
public final class UpdateCenterUi {
    private static final String RELEASE_API = "https://api.github.com/repos/anasgdxj/Prince-Anas-Keyboard/releases/latest";
    private static final String RELEASES_PAGE = "https://github.com/anasgdxj/Prince-Anas-Keyboard/releases/latest";
    private static final String OFFICIAL_CHANNEL = "https://t.me/PrinceAnasApp_Official";
    private static final int GOLD = Color.rgb(245, 183, 66);
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private UpdateCenterUi() {}

    public static void show(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        String installed = installedVersion(activity);
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        int pad = dp(activity, 20);
        content.setPadding(pad, pad, pad, pad);
        TextView current = new TextView(activity);
        current.setText("الإصدار المثبّت: " + installed);
        current.setTextColor(Color.WHITE);
        current.setTextSize(15);
        current.setGravity(Gravity.CENTER);
        TextView status = new TextView(activity);
        status.setText("جارٍ فحص الإصدارات الرسمية...");
        status.setTextColor(Color.LTGRAY);
        status.setTextSize(13);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(activity, 12), 0, dp(activity, 8));
        ProgressBar progress = new ProgressBar(activity);
        content.addView(current, new LinearLayout.LayoutParams(-1, -2));
        content.addView(status, new LinearLayout.LayoutParams(-1, -2));
        content.addView(progress, new LinearLayout.LayoutParams(-2, -2));
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("التحديثات والاختصارات").setView(content)
                .setNegativeButton("إغلاق", null)
                .setNeutralButton("قناة تيليجرام", (d, which) -> open(activity, OFFICIAL_CHANNEL))
                .setPositiveButton("تنزيل / صفحة الإصدار", (d, which) -> open(activity, RELEASES_PAGE))
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(GOLD);
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(GOLD);
        });
        dialog.show();
        EXECUTOR.execute(() -> {
            Release release = fetchLatestRelease();
            MAIN.post(() -> {
                if (activity.isFinishing() || !dialog.isShowing()) return;
                progress.setVisibility(android.view.View.GONE);
                if (release == null) {
                    status.setText("لا توجد بيانات إصدار منشورة حالياً أو تعذّر الاتصال. تابع القناة أو افتح صفحة الإصدارات.");
                    return;
                }
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> open(activity, release.url));
                if (compareVersions(release.version, installed) > 0) {
                    status.setText("يتوفر إصدار أحدث: " + release.version + "\n" +
                            (release.notes.isEmpty() ? "تحسينات وإصلاحات." : release.notes) +
                            "\n\nاستخدم زر صفحة الإصدار لتنزيل APK الرسمي.");
                    status.setTextColor(GOLD);
                } else {
                    status.setText("أنت تستخدم أحدث إصدار منشور (" + release.version + ").\nتابع القناة للاختصارات والإعلانات.");
                }
            });
        });
    }

    private static Release fetchLatestRelease() {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(RELEASE_API).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(9000);
            connection.setReadTimeout(9000);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "Prince-Anas-Keyboard-Android");
            if (connection.getResponseCode() != 200) return null;
            try (InputStream stream = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"))) {
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
                JSONObject json = new JSONObject(body.toString());
                String version = json.optString("tag_name", "").replaceFirst("^[vV]", "").trim();
                if (version.isEmpty()) return null;
                String notes = json.optString("body", "").trim();
                if (notes.length() > 450) notes = notes.substring(0, 450) + "…";
                JSONArray assets = json.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject asset = assets.optJSONObject(i);
                        if (asset != null && asset.optString("name", "").toLowerCase().endsWith(".apk")) {
                            String apk = asset.optString("browser_download_url", "");
                            if (!apk.isEmpty()) return new Release(version, notes, apk);
                        }
                    }
                }
                return new Release(version, notes, json.optString("html_url", RELEASES_PAGE));
            }
        } catch (Exception ignored) {
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static String installedVersion(Activity activity) {
        try {
            PackageInfo info = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            return info.versionName == null ? "0.0.0" : info.versionName;
        } catch (Exception ignored) { return "0.0.0"; }
    }
    private static int compareVersions(String left, String right) {
        String[] a = left.split("[^0-9]+"), b = right.split("[^0-9]+");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            long av = i < a.length ? number(a[i]) : 0;
            long bv = i < b.length ? number(b[i]) : 0;
            if (av != bv) return av > bv ? 1 : -1;
        }
        return 0;
    }
    private static long number(String value) {
        try { return value.isEmpty() ? 0 : Long.parseLong(value); }
        catch (NumberFormatException ignored) { return 0; }
    }
    private static void open(Activity activity, String url) {
        try { activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception ignored) {
            new AlertDialog.Builder(activity).setMessage("تعذّر فتح الرابط: " + url)
                    .setPositiveButton("حسناً", null).show();
        }
    }
    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
    private static final class Release {
        final String version, notes, url;
        Release(String version, String notes, String url) {
            this.version = version; this.notes = notes; this.url = url;
        }
    }
}
