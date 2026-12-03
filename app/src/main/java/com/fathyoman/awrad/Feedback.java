package com.fathyoman.awrad;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Bug reports and suggestions (Fathy 46330795). Readers can only SEND: the app carries just the
 * public address of a write-only relay (a Google Apps Script web app). Reading, marking and
 * deleting go through the same relay and need the admin's GitHub token, which the relay checks
 * against GitHub on every call and never stores. No secret is shipped in the app.
 */
public final class Feedback {
    static final String RELAY = "https://script.google.com/macros/s/AKfycbziJ9wrTtYTV5VlZ42v-NmWVp4loPGTlW5-0l5mi5Y_Ip-kVCFblM7a172e9lQCBkt9fA/exec";

    public interface Done {
        void done(boolean ok, String err, JSONArray items);
    }

    private Feedback() {
    }

    private static String device(Context c) {
        SharedPreferences p = c.getSharedPreferences("awrad", Context.MODE_PRIVATE);
        String d = p.getString("fbDev", "");
        if (d.length() == 0) {
            d = Long.toHexString(new java.util.Random().nextLong()) + Long.toHexString(System.nanoTime());
            p.edit().putString("fbDev", d).apply();
        }
        return d;
    }

    /** Client side cooldown, a courtesy on top of the relay's own limits. */
    public static boolean coolingDown(Context c) {
        long last = c.getSharedPreferences("awrad", Context.MODE_PRIVATE).getLong("fbLast", 0);
        return System.currentTimeMillis() - last < 30000;
    }

    public static void send(final Activity a, final String text, final String page, final Done cb) {
        final Context c = a.getApplicationContext();
        final String ver = Update.currentVersionName(a);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = "";
                boolean ok = false;
                try {
                    JSONObject b = new JSONObject();
                    b.put("a", "submit");
                    b.put("t", text);
                    b.put("v", ver);
                    b.put("p", page == null ? "" : page);
                    b.put("d", device(c));
                    JSONObject r = post(b);
                    ok = r.optBoolean("ok");
                    err = r.optString("err");
                    if (ok) {
                        c.getSharedPreferences("awrad", Context.MODE_PRIVATE).edit()
                                .putLong("fbLast", System.currentTimeMillis()).apply();
                    }
                } catch (Throwable e) {
                    err = "net";
                }
                final boolean fo = ok;
                final String fe = err;
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        cb.done(fo, fe, null);
                    }
                });
            }
        }).start();
    }

    /** Admin: list / read / del. */
    public static void admin(final Activity a, final String act, final String id, final boolean flag, final Done cb) {
        final Context c = a.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = "";
                boolean ok = false;
                JSONArray items = null;
                try {
                    String tok = Update.token(c);
                    if (tok.length() == 0) {
                        err = "notoken";
                    } else {
                        JSONObject b = new JSONObject();
                        b.put("a", act);
                        b.put("k", tok);
                        if (id != null) {
                            b.put("id", id);
                        }
                        b.put("r", flag);
                        JSONObject r = post(b);
                        ok = r.optBoolean("ok");
                        err = r.optString("err");
                        items = r.optJSONArray("items");
                    }
                } catch (Throwable e) {
                    err = "net";
                }
                final boolean fo = ok;
                final String fe = err;
                final JSONArray fi = items;
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        cb.done(fo, fe, fi);
                    }
                });
            }
        }).start();
    }

    private static JSONObject post(JSONObject body) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(RELAY).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(25000);
        h.setInstanceFollowRedirects(true);
        h.setRequestMethod("POST");
        h.setDoOutput(true);
        h.setRequestProperty("Content-Type", "text/plain;charset=UTF-8");
        OutputStream os = h.getOutputStream();
        os.write(body.toString().getBytes("UTF-8"));
        os.close();
        InputStream in = h.getInputStream();
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            bo.write(buf, 0, n);
        }
        in.close();
        return new JSONObject(bo.toString("UTF-8"));
    }

    static String errText(String e) {
        if ("limit".equals(e) || "busy".equals(e)) {
            return "وصلت للحد المسموح الآن. جرّب بعد قليل";
        }
        if ("short".equals(e)) {
            return "اكتب رسالة أطول قليلًا";
        }
        if ("auth".equals(e) || "notoken".equals(e)) {
            return "هذا الجزء للمشرف فقط (التوكن غير مضبوط أو غير صالح)";
        }
        return "تعذر الإرسال. اتأكد من النت وجرب تاني";
    }
}
