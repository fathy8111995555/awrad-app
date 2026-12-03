package com.fathyoman.awrad;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Shows the bundled "الطرق الصوفية" guide (with its images) full screen, offline. */
public class SufiGuideActivity extends Activity {

    private WebView w;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        w = new WebView(this);
        w.setBackgroundColor(Color.parseColor("#06201a"));
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setTextZoom(100);
        // fast first paint: text first, images right after the page is ready
        s.setLoadsImagesAutomatically(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        w.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return WebContent.intercept(r);
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                v.getSettings().setLoadsImagesAutomatically(true);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (u.startsWith("file:///android_asset/") || u.startsWith("about:")
                        || u.startsWith("data:") || u.startsWith("blob:")) {
                    return false;
                }
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, r.getUrl());
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Exception e) {
                    // no handler
                }
                return true;
            }
        });
        setContentView(w, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        String pg = getIntent().getStringExtra("p");
        w.loadUrl("file:///android_asset/" + ("maqamat".equals(pg) ? "maqamat" : "sufi") + "/index.html");
    }

    @Override
    public void onBackPressed() {
        // one Back press returns to the page's list, however many in-page jumps were made;
        // only an open image viewer (#lb...) is closed first
        String u = w == null ? null : w.getUrl();
        if (w != null && u != null && u.contains("#lb") && w.canGoBack()) {
            w.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (w != null) {
            w.destroy();
        }
        super.onDestroy();
    }
}
