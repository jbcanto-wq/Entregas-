package br.jbcanto.entregas;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> pick;
    private String backup;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            // Links externos abrem no navegador, nunca dentro do app.
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if ("https".equals(r.getUrl().getScheme())) open(new Intent(Intent.ACTION_VIEW, r.getUrl()));
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (pick != null) pick.onReceiveValue(null);
                pick = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                try { startActivityForResult(i, 1); }
                catch (ActivityNotFoundException e) { pick = null; return false; }
                return true;
            }
        });
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2);
        TrackJob.schedule(this);
    }

    @Override protected void onResume() {
        super.onResume();
        update(null);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == 3) { writeBackup(res, data); return; }
        if (req != 1 || pick == null) return;
        pick.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
        pick = null;
    }

    private void writeBackup(int res, Intent data) {
        String json = backup;
        backup = null;
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        boolean ok = false;
        if (json != null) {
            try (OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt")) {
                out.write(json.getBytes(StandardCharsets.UTF_8));
                ok = true;
            } catch (IOException | RuntimeException ignored) { }
        }
        Toast.makeText(this, ok ? "Backup salvo." : "Não consegui salvar o backup. Tente de novo.",
                Toast.LENGTH_LONG).show();
    }

    private void open(Intent i) {
        try { startActivity(i); } catch (ActivityNotFoundException ignored) { }
    }

    private void update(String id) {
        new Thread(() -> {
            String error = Tracker.refresh(getApplicationContext(), id);
            runOnUiThread(() -> web.evaluateJavascript(
                    "window.updated&&updated(" + JSONObject.quote(error) + ")", null));
        }).start();
    }

    private class Bridge {
        @JavascriptInterface public String items() { return Store.items(MainActivity.this).toString(); }
        @JavascriptInterface public String key() { return Store.key(MainActivity.this); }
        @JavascriptInterface public void setKey(String k) { Store.setKey(MainActivity.this, k); update(null); }
        @JavascriptInterface public void save(String json) {
            try { Store.merge(MainActivity.this, new JSONObject(json), true); }
            catch (JSONException ignored) { }
        }
        @JavascriptInterface public void remove(String id) { Store.remove(MainActivity.this, id); }
        @JavascriptInterface public void refresh(String id) { update(id.isEmpty() ? null : id); }
        @JavascriptInterface public void backup(String json) {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/json").putExtra(Intent.EXTRA_TITLE, "entregas-backup.json");
            runOnUiThread(() -> {
                backup = json;
                try { startActivityForResult(i, 3); }
                catch (ActivityNotFoundException e) { backup = null; share(json); }
            });
        }
        @JavascriptInterface public void share(String text) {
            Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
            runOnUiThread(() -> open(Intent.createChooser(i, "Compartilhar")));
        }
    }
}
