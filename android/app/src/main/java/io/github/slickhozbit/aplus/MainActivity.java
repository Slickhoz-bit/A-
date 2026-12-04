package io.github.slickhozbit.aplus;

import android.app.Activity;
import android.app.AlertDialog;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.webkit.JavascriptInterface;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Shows the study site in a full-screen WebView.
 *
 * Study content updates come from the site itself: the page checks version.json and offers
 * "Update now". The app shell checks GitHub Releases on launch and offers a newer APK.
 * If the site can't be reached or returns an error, a bundled copy of the page is shown instead.
 */
public class MainActivity extends Activity {

    private static final String SITE = "https://slickhoz-bit.github.io/A-/";
    private static final String BUNDLED = "file:///android_asset/www/index.html";
    private static final String LATEST_RELEASE =
            "https://api.github.com/repos/Slickhoz-bit/A-/releases/latest";

    private WebView web;
    private boolean usingBundled = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                String url = u.toString();
                if (url.toLowerCase().startsWith(SITE.toLowerCase()) || url.startsWith("file:///android_asset/")) return false;
                openExternal(u);
                return true;
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError err) {
                // No connection, DNS failure and similar.
                if (req.isForMainFrame()) useBundledCopy(view);
            }

            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest req, WebResourceResponse res) {
                // The site answered with an error page, such as 404 while GitHub Pages is off.
                if (req.isForMainFrame() && res.getStatusCode() >= 400) useBundledCopy(view);
            }
        });

        web.addJavascriptInterface(new Bridge(), "AplusApp");

        if (state != null) web.restoreState(state);
        else web.loadUrl(SITE);

        checkForAppUpdate();
    }

    private void useBundledCopy(WebView view) {
        if (usingBundled) return;
        usingBundled = true;
        view.stopLoading();
        view.loadUrl(BUNDLED);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (web != null) web.saveState(out);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    /** Methods the study page can call as window.AplusApp. Only this app's own pages are loaded. */
    private class Bridge {
        @JavascriptInterface
        public boolean setReminder(int hour, int minute) {
            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) return false;
            Reminders.save(MainActivity.this, hour, minute);
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                runOnUiThread(() -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7));
            }
            return true;
        }

        @JavascriptInterface
        public void cancelReminder() {
            Reminders.cancel(MainActivity.this);
        }

        @JavascriptInterface
        public String getReminder() {
            return Reminders.describe(MainActivity.this);
        }

        @JavascriptInterface
        public void markStudied(String day) {
            if (day != null && day.matches("\\d{4}-\\d{2}-\\d{2}")) Reminders.prefs(MainActivity.this).edit().putString("studied", day).apply();
        }

        @JavascriptInterface
        public void shareText(String text) {
            if (text == null) return;
            runOnUiThread(() -> {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_SUBJECT, "A+ Study Bench backup " + Reminders.today());
                send.putExtra(Intent.EXTRA_TEXT, text);
                try {
                    startActivity(Intent.createChooser(send, "Save or send your backup"));
                } catch (Exception ignored) {
                }
            });
        }
    }

    private void openExternal(Uri u) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (Exception ignored) {
        }
    }

    private String installedVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "0.0.0";
        }
    }

    static int part(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    static boolean isNewer(String a, String b) {
        String[] x = a.split("\\.");
        String[] y = b.split("\\.");
        for (int i = 0; i < 3; i++) {
            int p = i < x.length ? part(x[i]) : 0;
            int q = i < y.length ? part(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    private void checkForAppUpdate() {
        new Thread(() -> {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(LATEST_RELEASE).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                if (c.getResponseCode() != 200) return;

                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line).append('\n');
                }
                JSONObject rel = new JSONObject(sb.toString());
                String tag = rel.optString("tag_name", "").replaceFirst("^v", "");
                if (tag.isEmpty() || !isNewer(tag, installedVersion())) return;

                String apk = null;
                JSONArray assets = rel.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.getJSONObject(i);
                        if (a.optString("name").endsWith(".apk")) {
                            apk = a.optString("browser_download_url");
                            break;
                        }
                    }
                }
                final String link = apk != null ? apk : rel.optString("html_url");
                final String notes = rel.optString("body", "").trim();
                runOnUiThread(() -> showUpdate(tag, notes, link));
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.disconnect();
            }
        }).start();
    }

    private void showUpdate(String version, String notes, String link) {
        if (isFinishing() || link == null || link.isEmpty()) return;
        String shortNotes = notes.length() > 400 ? notes.substring(0, 400) + "…" : notes;
        String msg = "Version " + version + " of the app is ready."
                + (shortNotes.isEmpty() ? "" : "\n\n" + shortNotes)
                + "\n\nTap Download, then open the file to install it. Your progress is kept.";
        new AlertDialog.Builder(this)
                .setTitle("App update available")
                .setMessage(msg)
                .setPositiveButton("Download", (d, w) -> openExternal(Uri.parse(link)))
                .setNegativeButton("Later", null)
                .show();
    }
}
