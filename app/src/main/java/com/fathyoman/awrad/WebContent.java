package com.fathyoman.awrad;

import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;

import java.io.File;
import java.io.FileInputStream;

/** 1.388: applied content packs (files/content) override shipped web assets. Any
 *  file:///android_asset/<path> request is served from the content update first,
 *  so a small content-only update changes what pages show without a new APK. */
public final class WebContent {
    private WebContent() {
    }

    /** Call from shouldInterceptRequest; null means "let WebView load the asset". */
    public static WebResourceResponse intercept(WebResourceRequest r) {
        try {
            android.net.Uri u = r == null ? null : r.getUrl();
            String s = u == null ? "" : u.toString();
            final String pfx = "file:///android_asset/";
            if (!s.startsWith(pfx)) {
                return null;
            }
            String path = android.net.Uri.decode(s.substring(pfx.length()));
            int q = path.indexOf('?');
            if (q >= 0) {
                path = path.substring(0, q);
            }
            int h = path.indexOf('#');
            if (h >= 0) {
                path = path.substring(0, h);
            }
            File f = Data.contentFile(path);
            if (f == null) {
                return null;
            }
            android.util.Log.i("AWC", "override " + path);
            return new WebResourceResponse(mime(path), "UTF-8", new FileInputStream(f));
        } catch (Throwable t) {
            return null;
        }
    }

    private static String mime(String p) {
        String l = p.toLowerCase(java.util.Locale.US);
        if (l.endsWith(".html") || l.endsWith(".htm")) {
            return "text/html";
        }
        if (l.endsWith(".js")) {
            return "application/javascript";
        }
        if (l.endsWith(".css")) {
            return "text/css";
        }
        if (l.endsWith(".json")) {
            return "application/json";
        }
        if (l.endsWith(".png")) {
            return "image/png";
        }
        if (l.endsWith(".webp")) {
            return "image/webp";
        }
        if (l.endsWith(".jpg") || l.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (l.endsWith(".gif")) {
            return "image/gif";
        }
        if (l.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (l.endsWith(".ttf") || l.endsWith(".otf")) {
            return "font/ttf";
        }
        if (l.endsWith(".txt")) {
            return "text/plain";
        }
        return "application/octet-stream";
    }
}
