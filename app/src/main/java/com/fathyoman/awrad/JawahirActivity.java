package com.fathyoman.awrad;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.ByteArrayInputStream;

/** «الجواهر الخمس»: صفحة فتحي (assets/tools/jawahir.html) كما وصلت، تعمل دون إنترنت بخط التطبيق. */
public class JawahirActivity extends Activity {

    private android.view.View veil;
    private WebView web;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Data.init(this);
            Theme.init(this);
            build();
        } catch (Throwable e) {
            Data.saveCrash(e);
            setContentView(Ui.text(this, "تعذر فتح الجواهر الخمس", 18f, Ui.GOLD));
        }
    }

    private void build() {
        FrameLayout root = new FrameLayout(this);
        Theme.apply(root);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(column, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // no app title bar here (Fathy 46729574): the page has its own header; system back/gesture still works
        web = new WebView(this);
        WebDialogs.install(this, web);
        web.setBackgroundColor(Color.parseColor("#0f1a14"));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100); // the app pins the font scale; the page keeps its own sizes
        s.setAllowFileAccess(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                WebResourceResponse ov = WebContent.intercept(r);
                if (ov != null) {
                    return ov;
                }
                String u = r.getUrl().toString();
                if (u.startsWith("https://fonts.googleapis.com/css")) {
                    // offline: the page asks for Cairo/Amiri; serve both from the app's own font
                    String f = Data.themeString("font", "yyyy.ttf");
                    String css = "@font-face{font-family:'Cairo';src:url('file:///android_asset/fonts/" + f
                            + "');font-weight:100 900}@font-face{font-family:'Amiri';src:url('file:///android_asset/fonts/"
                            + f + "');font-weight:100 900}";
                    return new WebResourceResponse("text/css", "UTF-8", new ByteArrayInputStream(css.getBytes()));
                }
                if (u.startsWith("https://fonts.gstatic.com") || u.startsWith("http://") || u.startsWith("https://")) {
                    return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));
                }
                return null;
            }

            @Override
            public void onPageFinished(WebView v, String url) {
            Veil.hideOnDraw(v, veil);
                // shorter page header (about 30%): style only, the page text is untouched
                v.evaluateJavascript("(function(){var s=document.createElement('style');s.textContent="
                        + "'header{padding:.75rem 1rem!important;gap:.5rem!important}"
                        + ".logo-icon{width:40px!important;height:40px!important;font-size:1.3rem!important;border-radius:9px!important}"
                        + ".logo h1{font-size:1.35rem!important;line-height:1.2!important}"
                        + ".logo p{font-size:.75rem!important;line-height:1.2!important}"
                        + ".header-actions button{padding:.4rem .8rem!important;font-size:.85rem!important}';"
                        + "document.head.appendChild(s)})()", null);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                return !(u.startsWith("file:///android_asset/") || u.startsWith("about:") || u.startsWith("data:"));
            }
        });
        column.addView(web, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        android.widget.FrameLayout frame = new android.widget.FrameLayout(this);
        frame.addView(root, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
        veil = Veil.make(this, "الجواهر الخمس");
        frame.addView(veil, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(frame);
        web.loadUrl("file:///android_asset/tools/jawahir.html");
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
        }
        super.onDestroy();
    }
}
