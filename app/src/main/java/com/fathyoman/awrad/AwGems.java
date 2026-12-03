package com.fathyoman.awrad;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.widget.RemoteViews;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The 11 "ودجتات الإخلاصية" home-screen widgets (sheet v2 design). Each widget is one bitmap drawn natively (premium muted dark with
 * gold/emerald) plus invisible click zones. All religious text is read from the
 * app's own assets (tools/adhkar_data.js, quran, awliya/idx.js) at runtime;
 * nothing is typed here. Every build is wrapped so a widget never fails to load.
 */
public final class AwGems {
    private AwGems() {
    }

    // sheet v2 "green" theme
    static final int TOP = 0xFF1E4237, BOT = 0xFF0B1E1B, EDGE = 0xFFC4A85C, EDGE2 = 0xFF705E34;
    static final int ACCENT = 0xFFE2C46C, TEXT = 0xFFEEE9D6, DIM = 0xFF98B0A4, GLOW = 0xFF46966E;
    // widget 8 night theme
    static final int NTOP = 0xFF0E1430, NBOT = 0xFF030510, NEDGE = 0xFF828CBE, NEDGE2 = 0xFF464E78;
    static final int NACCENT = 0xFFE2D4A0, NDIM = 0xFF8A94BC, NGLOW = 0xFF505AC8;

    static final String ACT_TICK = "com.fathyoman.awrad.GEM_TICK";
    static final String ACT_COUNT = "com.fathyoman.awrad.GEM_COUNT";
    static final String ACT_STEP = "com.fathyoman.awrad.GEM_STEP";
    static final String ACT_TOG = "com.fathyoman.awrad.GEM_TOG";
    static final String ACT_NEXT = "com.fathyoman.awrad.GEM_NEXT";
    static final String ACT_COPY = "com.fathyoman.awrad.GEM_COPY";
    static final String ACT_SHARE = "com.fathyoman.awrad.GEM_SHARE";

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("awrad_gems", Context.MODE_PRIVATE);
    }

    static String dayKey() {
        Calendar k = Calendar.getInstance();
        return k.get(Calendar.YEAR) + "-" + k.get(Calendar.DAY_OF_YEAR);
    }

    // ------------------------------------------------------------------ data

    static JSONArray adhkar;

    /** The app's own adhkar list (assets/tools/adhkar_data.js). */
    static JSONArray adhkar(Context c) {
        if (adhkar != null) {
            return adhkar;
        }
        try {
            InputStream in = c.getAssets().open("tools/adhkar_data.js");
            byte[] b = new byte[in.available()];
            int n = 0;
            while (n < b.length) {
                int r = in.read(b, n, b.length - n);
                if (r < 0) {
                    break;
                }
                n += r;
            }
            in.close();
            String s = new String(b, 0, n, "UTF-8");
            adhkar = new JSONArray(s.substring(s.indexOf('['), s.lastIndexOf(']') + 1));
        } catch (Throwable e) {
            adhkar = new JSONArray();
        }
        return adhkar;
    }

    /** A dhikr for the period ("m"/"e"), rotating by slot. Never null. */
    static JSONObject dhikrFor(Context c, String period, int slot) {
        JSONArray all = adhkar(c);
        List<JSONObject> list = new ArrayList<>();
        for (int i = 0; i < all.length(); i++) {
            JSONObject o = all.optJSONObject(i);
            if (o == null || o.optString("text").isEmpty()) {
                continue;
            }
            String p = o.optString("period", "any");
            if ("any".equals(p) || p.equals(period)) {
                list.add(o);
            }
        }
        if (list.isEmpty()) {
            for (int i = 0; i < all.length(); i++) {
                JSONObject o = all.optJSONObject(i);
                if (o != null && !o.optString("text").isEmpty()) {
                    list.add(o);
                }
            }
        }
        if (list.isEmpty()) {
            return new JSONObject();
        }
        return list.get(Math.floorMod(slot, list.size()));
    }

    static String period() {
        return Calendar.getInstance().get(Calendar.HOUR_OF_DAY) < 12 ? "m" : "e";
    }

    static List<String[]> awliya;

    /** [name, desc, imagePrefix] of every wali with a shipped photo (awliya/idx.js). */
    static List<String[]> awliya(Context c) {
        if (awliya != null) {
            return awliya;
        }
        List<String[]> out = new ArrayList<>();
        try {
            InputStream in = Data.assetOpen(c, "awliya/idx.js");
            byte[] b = new byte[in.available()];
            int n = 0;
            while (n < b.length) {
                int r = in.read(b, n, b.length - n);
                if (r < 0) {
                    break;
                }
                n += r;
            }
            in.close();
            String s = new String(b, 0, n, "UTF-8");
            JSONObject awl = new JSONObject(s.substring(s.indexOf('{'), s.lastIndexOf('}') + 1));
            JSONArray secs = awl.optJSONArray("secs");
            java.util.Set<String> gone = AwlDeleted.ids(c);
            for (int i = 0; secs != null && i < secs.length(); i++) {
                JSONArray groups = secs.optJSONObject(i) != null ? secs.optJSONObject(i).optJSONArray("g") : null;
                for (int j = 0; groups != null && j < groups.length(); j++) {
                    JSONArray cards = groups.optJSONObject(j) != null ? groups.optJSONObject(j).optJSONArray("c") : null;
                    for (int k = 0; cards != null && k < cards.length(); k++) {
                        JSONArray card = cards.optJSONArray(k);
                        if (card == null || card.length() < 4) {
                            continue;
                        }
                        if (gone.contains(card.optString(0, ""))) {
                            continue;
                        }
                        String img = card.optString(3, "");
                        if (img.isEmpty()) {
                            continue;
                        }
                        try {
                            InputStream t = Data.assetOpen(c, "awliya/img/" + img + ".webp");
                            t.close();
                            out.add(new String[]{card.optString(1), card.optString(2), img});
                        } catch (Throwable missing) {
                            // photo not shipped; skip
                        }
                    }
                }
            }
        } catch (Throwable e) {
            // keep what we have
        }
        awliya = out;
        return out;
    }

    // ------------------------------------------------------------------ art helpers

    static TextPaint tp(Typeface tf, float size, int color, boolean bold) {
        return AwDial.tp(tf, size, color, bold);
    }

    static void txt(Canvas cv, String s, float rightX, float topY, TextPaint p, Layout.Alignment al, float width) {
        AwDial.txt(cv, s, rightX, topY, p, al, width);
    }

    /** Wrapped, line-limited RTL text block; returns the drawn height. */
    static float block(Canvas cv, String s, float rightX, float topY, TextPaint p, float width, int maxLines) {
        int w = (int) Math.ceil(width);
        // fit inside the card: Arabic with tashkeel has a tall line box, so shrink the text until it ends above the bottom edge
        float room = cv.getClipBounds().bottom - 14 - topY;
        float size = p.getTextSize();
        StaticLayout sl = null;
        for (int tries = 0; tries < 40; tries++) {
            p.setTextSize(size);
            sl = mk(s, p, w, maxLines);
            if (sl.getHeight() <= room || size <= 7f * 1f) {
                break;
            }
            size -= 0.5f;
        }
        if (sl.getHeight() > room && maxLines > 1) {
            sl = mk(s, p, w, Math.max(1, maxLines - 1));
        }
        cv.save();
        cv.translate(rightX - w, topY);
        sl.draw(cv);
        cv.restore();
        return sl.getHeight();
    }

    private static StaticLayout mk(String s, TextPaint p, int w, int maxLines) {
        if (Build.VERSION.SDK_INT >= 23) {
            return StaticLayout.Builder.obtain(s, 0, s.length(), p, w).setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setTextDirection(android.text.TextDirectionHeuristics.RTL)
                    .setMaxLines(maxLines).setEllipsize(android.text.TextUtils.TruncateAt.END)
                    .setIncludePad(false).build();
        }
        return new StaticLayout(s, p, w, Layout.Alignment.ALIGN_NORMAL, 1f, 0f, false);
    }

    static Path star(float cx, float cy, float r, float inner) {
        Path p = new Path();
        for (int i = 0; i < 16; i++) {
            double a = Math.PI / 8 * i - Math.PI / 2;
            float rr = (i % 2 == 0) ? r : r * inner;
            float x = cx + (float) (rr * Math.cos(a)), y = cy + (float) (rr * Math.sin(a));
            if (i == 0) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        p.close();
        return p;
    }

    static void glow(Canvas cv, float cx, float cy, float r, int color, int alpha) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(cx, cy, r, (color & 0xFFFFFF) | (alpha << 24),
                0x00000000, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, r, p);
    }

    /** The premium card: rounded gradient, lattice, glow, double gold border, corner stars, sheen. */
    static void card(Canvas cv, float W, float H, boolean night) {
        int top = night ? NTOP : TOP, bot = night ? NBOT : BOT;
        int edge = night ? NEDGE : EDGE, edge2 = night ? NEDGE2 : EDGE2;
        int accent = night ? NACCENT : ACCENT, gl = night ? NGLOW : GLOW;
        float r = 26;
        RectF box = new RectF(0, 0, W, H);
        Path clip = new Path();
        clip.addRoundRect(box, r, r, Path.Direction.CW);
        cv.save();
        cv.clipPath(clip);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0, 0, 0, H, top, bot, Shader.TileMode.CLAMP));
        cv.drawRect(box, bg);
        // lattice
        Paint lp = new Paint(Paint.ANTI_ALIAS_FLAG);
        lp.setStyle(Paint.Style.STROKE);
        lp.setStrokeWidth(0.8f);
        lp.setColor((edge & 0xFFFFFF) | 0x24000000);
        for (float x = 0; x < W + 46; x += 46) {
            for (float y = 0; y < H + 46; y += 46) {
                cv.save();
                cv.rotate(45, x + 11, y + 11);
                cv.drawRect(x + 2, y + 2, x + 20, y + 20, lp);
                cv.restore();
            }
        }
        glow(cv, W * 0.85f, -H * 0.05f, W * 0.7f, gl, 70);
        // top sheen
        Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        sh.setShader(new LinearGradient(0, 0, 0, 34, 0x16FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        cv.drawRect(new RectF(0, 0, W, 34), sh);
        cv.restore();
        // double border
        Paint fr = new Paint(Paint.ANTI_ALIAS_FLAG);
        fr.setStyle(Paint.Style.STROKE);
        fr.setStrokeWidth(1.6f);
        fr.setColor(edge);
        cv.drawRoundRect(new RectF(0.8f, 0.8f, W - 0.8f, H - 0.8f), r, r, fr);
        fr.setStrokeWidth(1f);
        fr.setColor(edge2);
        cv.drawRoundRect(new RectF(7, 7, W - 7, H - 7), r - 6, r - 6, fr);
        // corner stars
        Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        st.setColor(accent);
        for (float[] c : new float[][]{{7, 7}, {W - 7, 7}, {7, H - 7}, {W - 7, H - 7}}) {
            cv.drawPath(star(c[0], c[1], 7, 0.5f), st);
        }
    }

    static void divider(Canvas cv, float x0, float x1, float y, boolean night) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(night ? NEDGE2 : EDGE2);
        p.setStrokeWidth(1f);
        float mid = (x0 + x1) / 2;
        cv.drawLine(x0, y, mid - 12, y, p);
        cv.drawLine(mid + 12, y, x1, y, p);
        p.setColor(night ? NACCENT : ACCENT);
        cv.drawPath(star(mid, y, 6, 0.55f), p);
    }

    /** A pill chip; returns its left edge x. */
    static float chip(Canvas cv, float xRight, float y, String s, TextPaint p, boolean filled, boolean night) {
        float wd = p.measureText(s) + 22, h = 26;
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF r = new RectF(xRight - wd, y, xRight, y + h);
        if (filled) {
            bg.setColor(night ? NACCENT : ACCENT);
            cv.drawRoundRect(r, h / 2, h / 2, bg);
        }
        bg.setStyle(Paint.Style.STROKE);
        bg.setStrokeWidth(1.3f);
        bg.setColor(night ? NEDGE : EDGE);
        cv.drawRoundRect(r, h / 2, h / 2, bg);
        TextPaint t = new TextPaint(p);
        t.setColor(filled ? (night ? NBOT : BOT) : (night ? NACCENT : ACCENT));
        txt(cv, s, xRight - wd / 2 + t.measureText(s) / 2, y + h / 2 - t.getTextSize() * 0.62f, t, Layout.Alignment.ALIGN_NORMAL, 0);
        return xRight - wd - 8;
    }

    static void bead(Canvas cv, float cx, float cy, float r, boolean on, boolean night) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int accent = night ? NACCENT : ACCENT, bot = night ? NBOT : BOT, edge2 = night ? NEDGE2 : EDGE2;
        if (on) {
            p.setColor(darken(accent, 0.35f));
            cv.drawCircle(cx, cy, r, p);
            p.setColor(accent);
            cv.drawCircle(cx - 0.3f, cy - 0.3f, r - 1.4f, p);
            p.setColor(mix(accent, 0xFFFFFFFF, 0.65f));
            cv.drawCircle(cx - r * 0.32f, cy - r * 0.38f, r * 0.28f, p);
        } else {
            p.setColor(darken(bot, 0.3f));
            cv.drawCircle(cx, cy, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.2f);
            p.setColor(edge2);
            cv.drawCircle(cx, cy, r, p);
        }
    }

    static int darken(int color, float f) {
        return mix(color, 0xFF000000, f);
    }

    static int mix(int a, int b, float f) {
        int A = (int) (((a >>> 24) & 0xFF) * (1 - f) + ((b >>> 24) & 0xFF) * f);
        int R = (int) (((a >> 16) & 0xFF) * (1 - f) + ((b >> 16) & 0xFF) * f);
        int G = (int) (((a >> 8) & 0xFF) * (1 - f) + ((b >> 8) & 0xFF) * f);
        int B = (int) ((a & 0xFF) * (1 - f) + (b & 0xFF) * f);
        return (A << 24) | (R << 16) | (G << 8) | B;
    }

    static Bitmap bmp(float wDp, float hDp) {
        return Bitmap.createBitmap((int) (wDp * 2.6f), (int) (hDp * 2.6f), Bitmap.Config.ARGB_8888);
    }

    static Canvas begin(Bitmap bm) {
        Canvas cv = new Canvas(bm);
        cv.scale(2.6f, 2.6f);
        return cv;
    }

    static RemoteViews views(Context c, int layout, Bitmap bm) {
        RemoteViews r = new RemoteViews(c.getPackageName(), layout);
        r.setImageViewBitmap(R.id.bg, bm);
        return r;
    }

    static PendingIntent self(Context c, Class<?> cls, String action, int req) {
        Intent i = new Intent().setClassName(c, cls.getName()).setAction(action);
        return PendingIntent.getBroadcast(c, req, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // ------------------------------------------------------------------ refresh + tick

    static final Class<?>[] GEMS = {
            W1HourWird.class, W2Beads.class, W3Arc.class, W4Wali.class, W5Quran.class,
            W6Wazefa.class, W7Hijri.class, W8Third.class, W9Muh.class, W10Salawat.class, W11Dua.class};

    static void refreshAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (Class<?> k : GEMS) {
            try {
                Gem g = (Gem) k.newInstance();
                int[] ids = m.getAppWidgetIds(new ComponentName(c, k));
                for (int id : ids) {
                    try {
                        m.updateAppWidget(id, g.build(c));
                    } catch (Throwable e) {
                        // keep the last good widget
                    }
                }
            } catch (Throwable e) {
                // skip this widget
            }
        }
    }

    static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent().setClassName(c, W3Arc.class.getName()).setAction(ACT_TICK);
        PendingIntent pi = PendingIntent.getBroadcast(c, 60, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 600000L, 600000L, pi);
    }

    // ------------------------------------------------------------------ base

    public abstract static class Gem extends AppWidgetProvider {
        abstract RemoteViews build(Context c);

        @Override
        public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
            for (int id : ids) {
                try {
                    m.updateAppWidget(id, build(c));
                } catch (Throwable e) {
                    // keep the last good widget
                }
            }
        }

        @Override
        public void onEnabled(Context c) {
            schedule(c);
        }

        @Override
        public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            try {
                if (ACT_TICK.equals(a)) {
                    refreshAll(c);
                    return;
                }
                if (a != null && a.startsWith("com.fathyoman.awrad.GEM_")) {
                    AwWidgets.init(c);
                    onAction(c, i);
                    AppWidgetManager m = AppWidgetManager.getInstance(c);
                    onUpdate(c, m, m.getAppWidgetIds(new ComponentName(c, getClass())));
                    return;
                }
            } catch (Throwable e) {
                // never crash a widget broadcast
            }
            super.onReceive(c, i);
        }

        void onAction(Context c, Intent i) {
        }
    }

    static Typeface serif() {
        return Data.typeface();
    }

    static Typeface sans() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    // ------------------------------------------------------------- 1 · وِرد هذه الساعة

    public static class W1HourWird extends Gem {
        @Override
        RemoteViews build(Context c) {
            AwWidgets.init(c);
            int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            JSONObject it = dhikrFor(c, period(), hour);
            float W = 250, H = 110;
            Bitmap bm = bmp(W, H);
            Canvas cv = begin(bm);
            card(cv, W, H, false);
            float rx = W - 24;
            float cx = rx - 16, cy = 34;
            glow(cv, cx, cy, 40, ACCENT, 110);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(ACCENT);
            cv.drawCircle(cx, cy, 13, p);
            p.setStrokeWidth(2f);
            for (int i = 0; i < 12; i++) {
                double a = Math.PI / 6 * i;
                cv.drawLine(cx + 17 * (float) Math.cos(a), cy + 17 * (float) Math.sin(a),
                        cx + 22 * (float) Math.cos(a), cy + 22 * (float) Math.sin(a), p);
            }
            txt(cv, "وِرد هذه الساعة", rx - 46, 16, tp(serif(), 17, ACCENT, true), Layout.Alignment.ALIGN_NORMAL, 0);
            txt(cv, "m".equals(period()) ? "أذكار الصباح" : "أذكار المساء", rx - 46, 40, tp(sans(), 10, DIM, false), Layout.Alignment.ALIGN_NORMAL, 0);
            divider(cv, 26, W - 26, 62, false);
            block(cv, it.optString("text"), W / 2 + (W - 60) / 2, 66, tp(serif(), 14f, TEXT, false), W - 60, 2);
            int count = Math.max(1, it.optInt("count", 1));
            String cnt = count > 1 ? AwWidgets.ar(count) + " مرات" : "مرة واحدة";
            TextPaint cp = tp(sans(), 10, ACCENT, false);
            chip(cv, 26 + cp.measureText(cnt) + 22, 14, cnt, cp, true, false);
            RemoteViews r = views(c, R.layout.w_gem, bm);
            r.setOnClickPendingIntent(R.id.root, AwWidgets.openWeb(c, 101, "sidebarGo('plus');AWP.go('ad')"));
            return r;
        }
    }

    // ------------------------------------------------------------- 2 · مسبحة اليوم

    public static class W2Beads extends Gem {
        @Override
        RemoteViews build(Context c) {
            AwWidgets.init(c);
            float W = 110, H = 110;
            Bitmap bm = bmp(W, H);
            Canvas cv = begin(bm);
            card(cv, W, H, false);
            List<String> ids = Tasbeeh.ids();
            float cx = W / 2, cy = H / 2 + 4, RR = Math.min(W, H) * 0.34f;
            glow(cv, cx, cy, RR * 1.6f, ACCENT, 60);
            int done = 0, target = 33, count = 0;
            String name = "";
            if (!ids.isEmpty()) {
                JSONObject o = Tasbeeh.find(ids.get(0));
                if (o != null) {
                    name = o.optString("name", "");
                    count = o.optInt("count", 0);
                    target = Math.max(1, o.optInt("target", 33));
                    done = Math.round(33f * Math.min(count, target) / target);
                }
            }
            for (int i = 0; i < 33; i++) {
                double a = -Math.PI / 2 + 2 * Math.PI * (i + 0.5) / 33;
                bead(cv, cx + RR * (float) Math.cos(a), cy + RR * (float) Math.sin(a), 3.4f, i < done, false);
            }
            bead(cv, cx, cy - RR - 6, 4.4f, true, false);
            if (ids.isEmpty()) {
                txt(cv, "افتح التسبيح", W / 2, cy - 8, tp(serif(), 13, DIM, false), Layout.Alignment.ALIGN_CENTER, W - 20);
            } else {
                txt(cv, AwWidgets.ar(count), W / 2, cy - 17, tp(serif(), 22, TEXT, true), Layout.Alignment.ALIGN_CENTER, 0);
                txt(cv, "من " + AwWidgets.ar(target), W / 2, cy + 7, tp(sans(), 9, DIM, false), Layout.Alignment.ALIGN_CENTER, 0);
                txt(cv, name, W / 2, H - 22, tp(serif(), 11, ACCENT, false), Layout.Alignment.ALIGN_CENTER, W - 16);
            }
            RemoteViews r = views(c, R.layout.w_gem, bm);
            r.setOnClickPendingIntent(R.id.root, ids.isEmpty()
                    ? AwWidgets.open(c, 102, TasbeehActivity.class, null) : self(c, getClass(), ACT_COUNT, 102));
            return r;
        }

        @Override
        void onAction(Context c, Intent i) {
            if (ACT_COUNT.equals(i.getAction())) {
                List<String> ids = Tasbeeh.ids();
                if (!ids.isEmpty()) {
                    Tasbeeh.tap(ids.get(0), new boolean[1]);
                }
            }
        }
    }

    // ------------------------------------------------------------- 3 · بين صلاتين

    public static class W3Arc extends Gem {
        @Override
        RemoteViews build(Context c) {
            AwWidgets.init(c);
            float W = 250, H = 110;
            Bitmap bm = bmp(W, H);
            Canvas cv = begin(bm);
            card(cv, W, H, false);
            long[] ins = AwDial.instants();
            long now = System.currentTimeMillis();
            int pi = 0;
            for (int i = 0; i < ins.length; i++) {
                if (ins[i] <= now) {
                    pi = i;
                }
            }
            int ni = Math.min(pi + 1, ins.length - 1);
            float prog = ins[ni] > ins[pi] ? (float) (now - ins[pi]) / (ins[ni] - ins[pi]) : 0;
            prog = Math.max(0, Math.min(1, prog));
            float cx = W / 2, baseY = H - 34, RR = Math.min(W * 0.38f, H * 0.62f);
            Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeWidth(2f);
            arc.setColor(EDGE2);
            RectF oval = new RectF(cx - RR, baseY - RR, cx + RR, baseY + RR);
            cv.drawArc(oval, 180, 180, false, arc);
            arc.setStrokeWidth(4f);
            arc.setColor(ACCENT);
            arc.setStrokeCap(Paint.Cap.ROUND);
            cv.drawArc(oval, 180, 180 * prog, false, arc);
            float sx = cx - RR * (float) Math.cos(Math.PI * prog), sy = baseY - RR * (float) Math.sin(Math.PI * prog);
            glow(cv, sx, sy, 26, ACCENT, 150);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(ACCENT);
            cv.drawCircle(sx, sy, 6, p);
            p.setColor(EDGE2);
            p.setStrokeWidth(1.2f);
            cv.drawLine(26, baseY, W - 26, baseY, p);
            String pn = AwDial.PN5[pi % 5], nn = AwDial.PN5[ni % 5];
            for (float[] e : new float[][]{{W - 34, 0}, {34, 1}}) {
                boolean first = e[1] == 0;
                p.setStyle(Paint.Style.FILL);
                p.setColor(BOT);
                cv.drawCircle(e[0], baseY, 5, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setColor(ACCENT);
                cv.drawCircle(e[0], baseY, 5, p);
                txt(cv, first ? pn : nn, e[0], baseY + 8, tp(sans(), 10, TEXT, false), Layout.Alignment.ALIGN_CENTER, 0);
                txt(cv, AwDial.fmt12(ins[first ? pi : ni]), e[0], baseY + 21, tp(sans(), 9, DIM, false), Layout.Alignment.ALIGN_CENTER, 0);
            }
            txt(cv, "بين صلاتين", W - 24, 14, tp(serif(), 16, ACCENT, true), Layout.Alignment.ALIGN_NORMAL, 0);
            txt(cv, AwWidgets.left((int) Math.max(0, (ins[ni] - now) / 60000)), cx, baseY - RR * 0.52f,
                    tp(serif(), 15, TEXT, true), Layout.Alignment.ALIGN_CENTER, 0);
            RemoteViews r = views(c, R.layout.w_gem, bm);
            r.setOnClickPendingIntent(R.id.root, AwWidgets.openWeb(c, 103, "sidebarGo('plus');AWP.go('pray')"));
            return r;
        }
    }

    // ------------------------------------------------------------- 4 · ولي اليوم

    public static class W4Wali extends Gem {
        @Override
        RemoteViews build(Context c) {
            AwWidgets.init(c);
            float W = 250, H = 110;
            Bitmap bm = bmp(W, H);
            Canvas cv = begin(bm);
            card(cv, W, H, false);
            List<String[]> list = awliya(c);
            if (list.isEmpty()) {
                txt(cv, "ولي اليوم", W - 24, 14, tp(serif(), 16, ACCENT, true), Layout.Alignment.ALIGN_NORMAL, 0);
                txt(cv, "افتح صفحة الأولياء", W - 24, 44, tp(sans(), 12, DIM, false), Layout.Alignment.ALIGN_NORMAL, 0);
            } else {
                String[] w = list.get(Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % list.size());
                int ph = (int) (H - 34), pw = (int) (ph * 0.82f);
                float px0 = W - 20 - pw, py0 = 17;
                try {
                    InputStream in = Data.assetOpen(c, "awliya/img/" + w[2] + ".webp"); // محتوى-فقط: صور الأولياء الجدد تصل بالحزم
                    Bitmap photo = BitmapFactory.decodeStream(in);
                    in.close();
                    if (photo != null) {
                        float t = (float) pw / ph;
                        int iw = photo.getWidth(), ih = photo.getHeight();
                        Bitmap crop;
                        if ((float) iw / ih > t) {
                            int nw = (int) (ih * t);
                            crop = Bitmap.createBitmap(photo, (iw - nw) / 2, 0, nw, ih);
                        } else {
                            int nh = (int) (iw / t);
                            crop = Bitmap.createBitmap(photo, 0, (ih - nh) / 2, iw, nh);
                        }
                        Bitmap scaled = Bitmap.createScaledBitmap(crop, pw, ph, true);
                        cv.save();
                        Path mihrab = new Path();
                        mihrab.moveTo(px0, py0 + ph);
                        mihrab.lineTo(px0, py0 + pw / 2f);
                        mihrab.addArc(new RectF(px0, py0, px0 + pw, py0 + pw), 180, 180);
                        mihrab.lineTo(px0 + pw, py0 + ph);
                        mihrab.close();
                        cv.clipPath(mihrab);
                        cv.drawBitmap(scaled, px0, py0, null);
                        Paint tint = new Paint();
                        tint.setColor(0x2E0B1E1B);
                        cv.drawRect(px0, py0, px0 + pw, py0 + ph, tint);
                        cv.restore();
                        Paint fr = new Paint(Paint.ANTI_ALIAS_FLAG);
                        fr.setStyle(Paint.Style.STROKE);
                        fr.setStrokeWidth(2.4f);
                        fr.setColor(ACCENT);
                        cv.drawArc(new RectF(px0, py0, px0 + pw, py0 + pw), 180, 180, false, fr);
                        cv.drawLine(px0, py0 + pw / 2f, px0, py0 + ph, fr);
                        cv.drawLine(px0 + pw, py0 + pw / 2f, px0 + pw, py0 + ph, fr);
                        cv.drawLine(px0, py0 + ph, px0 + pw, py0 + ph, fr);
                    }
                } catch (Throwable e) {
                    // no photo: text only
                }
                float tx = px0 - 16;
                txt(cv, "ولي اليوم", tx, 12, tp(sans(), 11, ACCENT, true), Layout.Alignment.ALIGN_NORMAL, 0);
                block(cv, w[0], tx, 30, tp(serif(), 17, TEXT, true), tx - 20, 2);
                divider(cv, 22, tx, H - 40, false);
                txt(cv, w[1], tx, H - 34, tp(sans(), 10, DIM, false), Layout.Alignment.ALIGN_NORMAL, tx - 20);
            }
            RemoteViews r = views(c, R.layout.w_gem, bm);
            r.setOnClickPendingIntent(R.id.root, AwWidgets.open(c, 104, AwliyaActivity.class, null));
            return r;
        }
    }

    // ------------------------------------------------------------- 5 · أكمل القراءة

    public static class W5Quran extends Gem {
        @Override
        RemoteViews build(Context c) {
            AwWidgets.init(c);
            float W = 250, H = 110;
            Bitmap bm = bmp(W, H);
            Canvas cv = begin(bm);
            card(cv, W, H, false);
            int[] pos = Quran.position();
            int s = pos != null ? pos[0] : 18, a = pos != null ? pos[1] : 1;
            // mini mushaf page on the right
            int tw = (int) (W * 0.34f), th = (int) (H - 30);
            float tx0 = W - 18 - tw, ty0 = 15;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(0xFFF0E8D0);
            cv.drawRoundRect(new RectF(tx0, ty0, tx0 + tw, ty0 + th), 8, 8, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f);
            p.setColor(0xFF206E54);
            cv.drawRoundRect(new RectF(tx0 + 4, ty0 + 4, tx0 + tw - 4, ty0 + th - 4), 5, 5, p);
            p.setStrokeWidth(1f);
            p.setColor(0xFFC4A050);
            cv.drawRoundRect(new RectF(tx0 + 8, ty0 + 8, tx0 + tw - 8, ty0 + th - 8), 3, 3, p);
            StringBuilder ay = new StringBuilder();
            for (int k = a; k < a + 3 && k <= Quran.surahAyat(s); k++) {
                String t = Quran.ayah(s, k);
                if (t == null) {
                    continue;
                }
                if (ay.length() > 0) {
                    ay.append(" ");
                }
                ay.append(t);
            }
            block(cv, ay.toString(), tx0 + tw - 11, ty0 + 13, tp(serif(), 7.5f, 0xFF221E16, false), tw - 22, 6);
            float rx = tx0 - 14;
            txt(cv, "أكمل القراءة", rx, 16, tp(sans(), 11, ACCENT, true), Layout.Alignment.ALIGN_NORMAL, 0);
            txt(cv, "سورة " + Quran.surahName(s), rx, 34, tp(serif(), 20, TEXT, true), Layout.Alignment.ALIGN_NORMAL, rx - 20);
            txt(cv, "الآية " + AwWidgets.ar(a) + " من " + AwWidgets.ar(Quran.surahAyat(s)), rx, 62, tp(sans(), 10, DIM, false), Layout.Alignment.ALIGN_NORMAL, 0);
            float bx0 = 22, bx1 = rx, by = H - 26;
            p.setStyle(Paint.Style.FILL);
            p.setColor(darken(BOT, 0.3f));
            cv.drawRoundRect(new RectF(bx0, by, bx1, by + 7), 3.5f, 3.5f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1f);
            p.setColor(EDGE2);
            cv.drawRoundRect(new RectF(bx0, by, bx1, by + 7), 3.5f, 3.5f, p);
            float frac = Math.min(1f, Quran.absoluteOf(s, a) / (float) Quran.AYAT_TOTAL);
            p.setStyle(Paint.Style.FILL);
            p.setColor(ACCENT);
            cv.drawRoundRect(new RectF(bx1 - (bx1 - bx0) * frac, by, bx1, by + 7), 3.5f, 3.5f, p);
            RemoteViews r = views(c, R.layout.w_gem, bm);
            r.setOnClickPendingIntent(R.id.root, AwWidgets.open(c, 105, QuranActivity.class, null));
            return r;
        }
    }

    // ------------------------------------------------------------- 6 · الوظيفة الإخلاصية

    static final int WAZEFA_PARTS = 8; // text/wazefa/s0..s7

    public static class W6Wazefa extends Gem {
        @Override
        RemoteViews build(Context c) {
            AwWidgets.init(c);
            SharedPreferences sp = prefs(c);
            int n = dayKey().equals(sp.getString("wz_day", "")) ? sp.getInt("wz_n", 0) : 0;
            float frac = Math.min(1f, n / (float) WAZEFA_PARTS);
            float W = 110, H = 110;
            Bitmap bm = bmp(W, H);
            Canvas cv = begin(bm);
            card(cv, W, H, false);
            float cx = W / 2, cy = H / 2 - 2, RR = Math.min(W, H) * 0.30f;
            glow(cv, cx, cy, RR * 1.7f, ACCENT, 70);
            // fill level
            cv.save();
            Path clip = new Path();
            clip.addCircle(cx, cy, RR, Path.Direction.CW);
            cv.clipPath(clip);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(mix(ACCENT, 0xFFFFFFFF, 0.15f));
            float topY = cy + RR - 2 * RR * frac;
            cv.drawRect(cx - RR, topY, cx + RR, cy + RR + 2, p);
            cv.restore();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f);
            p.setColor(ACCENT);
            cv.drawCircle(cx, cy, RR, p);
            p.setStrokeWidth(1f);
            p.setColor(EDGE2);
            cv.drawCircle(cx, cy, RR + 6, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(darken(BOT, 0.2f));
            cv.drawPath(star(cx, cy, RR * 0.42f, 0.55f), p);
            txt(cv, "الوظيفة الإخلاصية", cx, 10, tp(serif(), 12, ACCENT, true), Layout.Alignment.ALIGN_CENTER, 0);
            txt(cv, "اليوم " + AwWidgets.ar(Math.round(frac * 100)) + "٪", cx, H - 40, tp(sans(), 11, TEXT, false), Layout.Alignment.ALIGN_CENTER, 0);
            // تمت button (bottom-left)
            Paint b = new Paint(Paint.ANTI_ALIAS_FLAG);
            b.setColor(n >= WAZEFA_PARTS ? EDGE2 : ACCENT);
            cv.drawRoundRect(new RectF(16, H - 30, 62, H - 10), 10, 10, b);
            txt(cv, n >= WAZEFA_PARTS ? "تمّت" : "تمت", 39, H - 27, tp(sans(), 10, BOT, true), Layout.Alignment.ALIGN_CENTER, 0);
            RemoteViews r = views(c, R.layout.w_gem_b1, bm);
            r.setOnClickPendingIntent(R.id.root, pageIntent(c, 106, "wazefa"));
            r.setOnClickPendingIntent(R.id.b1, self(c, getClass(), ACT_STEP, 107));
            return r;
        }

        @Override
        void onAction(Context c, Intent i) {
            if (ACT_STEP.equals(i.getAction())) {
                SharedPreferences sp = prefs(c);
                int n = dayKey().equals(sp.getString("wz_day", "")) ? sp.getInt("wz_n", 0) : 0;
                sp.edit().putString("wz_day", dayKey()).putInt("wz_n", Math.min(WAZEFA_PARTS, n + 1)).apply();
            }
        }
    }

    static PendingIntent pageIntent(Context c, int req, String page) {
        Intent i = new Intent(c, PageActivity.class);
        i.putExtra("page", page);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, req, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // ------------------------------------------------------------- 7 · الصفحة الهجرية

    public static class W7Hijri extends Gem {
        @Override
        RemoteViews build(Context c) {
            AwWidgets.init(c);
            float W = 250, H = 110;
            Bitmap bm = bmp(W, H);
            Canvas cv = begin(bm);
            card(cv, W, H, false);
            int[] h = Hijri.today();
            float cx = W - 56, cy = 52, rr = 34;
            glow(cv, cx, cy, 60, ACCENT, 90);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(mix(BOT, TOP, 0.5f));
            cv.drawPath(star(cx, cy, rr, 0.8f), p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f);
            p.setColor(ACCENT);
            cv.drawPath(star(cx, cy, rr, 0.8f), p);
            p.setStrokeWidth(1f);
            p.setColor(EDGE2);
            cv.drawPath(star(cx, cy, rr - 6, 0.8f), p);
            txt(cv, AwWidgets.ar(h[0]), cx, cy - 13, tp(serif(), 24, TEXT, true), Layout.Alignment.ALIGN_CENTER, 0);
            float rx = cx - rr - 14;
            txt(cv, Hijri.MONTHS[h[1] - 1], rx, 16, tp(serif(), 22, ACCENT, true), Layout.Alignment.ALIGN_NORMAL, 0);
            txt(cv, AwWidgets.ar(h[2]) + " هجرية · " + Hijri.WEEKDAYS[Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1],
                    rx, 46, tp(sans(), 10, DIM, false), Layout.Alignment.ALIGN_NORMAL, 0);
            divider(cv, 22, rx, 74, false);
            String occ = Hijri.occasionToday();
            if (occ.isEmpty()) {
                occ = Hijri.nextOccasion();
            }
            txt(cv, occ.isEmpty() ? Hijri.gregorianLine() : occ, rx, 82, tp(sans(), 11, TEXT, false), Layout.Alignment.ALIGN_NORMAL, rx - 22);
            float cxr = W - 22;
            if (h[0] >= 13 && h[0] <= 15) {
                cxr = chip(cv, cxr, H - 26, "الأيام البيض", tp(sans(), 9, ACCENT, false), true, false);
            }
            int wk = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
            if (wk == Calendar.MONDAY || wk == Calendar.THURSDAY) {
                chip(cv, cxr, H - 26, "يوم صيام", tp(sans(), 9, ACCENT, false), false, false);
            }
            RemoteViews r = views(c, R.layout.w_gem, bm);
            r.setOnClickPendingIntent(R.id.root, AwWidgets.open(c, 108, CalendarActivity.class, null));
            return r;
        }
    }

    // ------------------------------------------------------------- 8 · ثلث الليل الأخير

    public static class W8Third extends Gem {
        @Override
        RemoteViews build(Context c) {
            AwWidgets.init(c);
            float W = 250, H = 110;
            Bitmap bm = bmp(W, H);
            Canvas cv = begin(bm);
            card(cv, W, H, true);
            // stars
            java.util.Random rnd = new java.util.Random(3);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            for (int i = 0; i < 24; i++) {
                float sx = 20 + rnd.nextFloat() * (W - 40), sy = 12 + rnd.nextFloat() * H * 0.55f;
                p.setColor(mix(NACCENT, NBOT, rnd.nextFloat() * 0.6f));
                cv.drawCircle(sx, sy, 0.8f + rnd.nextFloat() * 0.9f, p);
            }
            // moon
            float mx = W - 52, my = 46;
            glow(cv, mx, my, 60, NACCENT, 120);
            p.setColor(NACCENT);
            cv.drawCircle(mx, my, 20, p);
            p.setColor(mix(NTOP, NBOT, 0.4f));
            cv.drawCircle(mx + 9, my - 5, 17, p);
            // skyline
            p.setColor(NBOT);
            float by = H - 8;
            cv.drawRect(8, by - 18, W - 8, by, p);
            Path dome = new Path();
            dome.addArc(new RectF(W * 0.16f - 16, by - 34, W * 0.16f + 16, by - 2), 180, 180);
            cv.drawPath(dome, p);
            Path dome2 = new Path();
            dome2.addArc(new RectF(W * 0.32f - 10, by - 28, W * 0.32f + 10, by - 8), 180, 180);
            cv.drawPath(dome2, p);
            cv.drawRect(W * 0.06f, by - 44, W * 0.06f + 6, by - 16, p);
            Path mn1 = new Path();
            mn1.moveTo(W * 0.06f - 1, by - 44);
            mn1.lineTo(W * 0.06f + 7, by - 44);
            mn1.lineTo(W * 0.06f + 3, by - 52);
            mn1.close();
            cv.drawPath(mn1, p);
            cv.drawRect(W * 0.44f, by - 40, W * 0.44f + 6, by - 16, p);
            Path mn2 = new Path();
            mn2.moveTo(W * 0.44f - 1, by - 40);
            mn2.lineTo(W * 0.44f + 7, by - 40);
            mn2.lineTo(W * 0.44f + 3, by - 48);
            mn2.close();
            cv.drawPath(mn2, p);
            // times
            long[] ins = AwDial.instants();
            long maghrib = ins[8], fajr = ins[10]; // today maghrib, tomorrow fajr
            long start = fajr - (fajr - maghrib) / 3;
            float rx = mx - 40;
            txt(cv, "الثلث الأخير", rx, 16, tp(serif(), 19, NACCENT, true), Layout.Alignment.ALIGN_NORMAL, 0);
            txt(cv, "من " + AwDial.fmt12(start) + " حتى الفجر " + AwDial.fmt12(fajr), rx, 46, tp(sans(), 10, NDIM, false), Layout.Alignment.ALIGN_NORMAL, 0);
            txt(cv, "وقت التهجد والدعاء", rx, 64, tp(sans(), 11, 0xFFF2EED8, false), Layout.Alignment.ALIGN_NORMAL, 0);
            RemoteViews r = views(c, R.layout.w_gem, bm);
            r.setOnClickPendingIntent(R.id.root, AwWidgets.openWeb(c, 109, "sidebarGo('plus');AWP.go('pray')"));
            return r;
        }
    }

    // ------------------------------------------------------------- 9 · محاسبة اليوم

    static final String[] MUH = {"الوِرد", "الصلاة", "السكون"};

    public static class W9Muh extends Gem {
        @Override
        RemoteViews build(Context c) {
            AwWidgets.init(c);
            SharedPreferences sp = prefs(c);
            boolean today = dayKey().equals(sp.getString("mu_day", ""));
            float W = 110, H = 110;
            Bitmap bm = bmp(W, H);
            Canvas cv = begin(bm);
            card(cv, W, H, false);
            txt(cv, "محاسبة اليوم", W / 2, 10, tp(serif(), 13, ACCENT, true), Layout.Alignment.ALIGN_CENTER, 0);
            float gap = (W - 24) / 3;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            for (int i = 0; i < 3; i++) {
                boolean on = today && sp.getBoolean("mu_" + i, false);
                float cx = W - 12 - gap * (i + 0.5f), cy = H * 0.55f;
                if (on) {
                    glow(cv, cx, cy, 22, ACCENT, 110);
                }
                p.setStyle(Paint.Style.FILL);
                p.setColor(on ? ACCENT : darken(BOT, 0.25f));
                cv.drawPath(star(cx, cy, 13, 0.82f), p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.2f);
                p.setColor(EDGE);
                cv.drawPath(star(cx, cy, 13, 0.82f), p);
                if (on) {
                    p.setStrokeWidth(2.4f);
                    p.setColor(BOT);
                    cv.drawLine(cx - 5, cy, cx - 1.5f, cy + 4, p);
                    cv.drawLine(cx - 1.5f, cy + 4, cx + 6, cy - 4.5f, p);
                }
                txt(cv, MUH[i], cx, cy + 17, tp(sans(), 9, TEXT, false), Layout.Alignment.ALIGN_CENTER, 0);
            }
            RemoteViews r = views(c, R.layout.w_gem_m3, bm);
            for (int i = 0; i < 3; i++) {
                Intent t = new Intent().setClassName(c, getClass().getName()).setAction(ACT_TOG).putExtra("i", i);
                int zone = i == 0 ? R.id.b1 : i == 1 ? R.id.b2 : R.id.b3; // RTL layout: b1 is rightmost
                r.setOnClickPendingIntent(zone, PendingIntent.getBroadcast(c, 110 + i, t, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            }
            return r;
        }

        @Override
        void onAction(Context c, Intent i) {
            if (ACT_TOG.equals(i.getAction())) {
                int k = i.getIntExtra("i", 0);
                SharedPreferences sp = prefs(c);
                boolean today = dayKey().equals(sp.getString("mu_day", ""));
                boolean cur = today && sp.getBoolean("mu_" + k, false);
                SharedPreferences.Editor e = sp.edit().putString("mu_day", dayKey()).putBoolean("mu_" + k, !cur);
                if (!today) {
                    for (int j = 0; j < 3; j++) {
                        if (j != k) {
                            e.putBoolean("mu_" + j, false);
                        }
                    }
                }
                e.apply();
            }
        }
    }

    // ------------------------------------------------------------- 10 · عدّاد الصلوات

    static final int SALAWAT_GOAL = 100;

    public static class W10Salawat extends Gem {
        @Override
        RemoteViews build(Context c) {
            AwWidgets.init(c);
            SharedPreferences sp = prefs(c);
            int n = dayKey().equals(sp.getString("sal_day", "")) ? sp.getInt("sal_n", 0) : 0;
            float W = 110, H = 110;
            Bitmap bm = bmp(W, H);
            Canvas cv = begin(bm);
            card(cv, W, H, false);
            txt(cv, "عدّاد الصلوات", W / 2, 10, tp(serif(), 13, ACCENT, true), Layout.Alignment.ALIGN_CENTER, 0);
            txt(cv, AwWidgets.ar(n), W / 2, H * 0.30f, tp(serif(), 26, TEXT, true), Layout.Alignment.ALIGN_CENTER, 0);
            JSONObject salawat = dhikrById(c, "sbh-22");
            block(cv, salawat.optString("text"), W / 2 + (W - 30) / 2, H * 0.56f, tp(serif(), 10, DIM, false), W - 30, 1);
            float x0 = 20, x1 = W - 20, ly = H - 24;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(darken(BOT, 0.3f));
            cv.drawRoundRect(new RectF(x0, ly, x1, ly + 6), 3, 3, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1f);
            p.setColor(EDGE2);
            cv.drawRoundRect(new RectF(x0, ly, x1, ly + 6), 3, 3, p);
            float frac = Math.min(1f, n / (float) SALAWAT_GOAL);
            float ex = x1 - (x1 - x0) * frac;
            p.setStyle(Paint.Style.FILL);
            p.setColor(ACCENT);
            cv.drawRoundRect(new RectF(ex, ly, x1, ly + 6), 3, 3, p);
            glow(cv, ex, ly + 3, 16, ACCENT, 170);
            p.setColor(mix(ACCENT, 0xFFFFFFFF, 0.5f));
            cv.drawCircle(ex, ly + 3, 4, p);
            RemoteViews r = views(c, R.layout.w_gem, bm);
            r.setOnClickPendingIntent(R.id.root, self(c, getClass(), ACT_COUNT, 113));
            return r;
        }

        @Override
        void onAction(Context c, Intent i) {
            if (ACT_COUNT.equals(i.getAction())) {
                SharedPreferences sp = prefs(c);
                int n = dayKey().equals(sp.getString("sal_day", "")) ? sp.getInt("sal_n", 0) : 0;
                sp.edit().putString("sal_day", dayKey()).putInt("sal_n", n + 1)
                        .putInt("sal_total", sp.getInt("sal_total", 0) + 1).apply();
            }
        }
    }

    static JSONObject dhikrById(Context c, String id) {
        JSONArray all = adhkar(c);
        for (int i = 0; i < all.length(); i++) {
            JSONObject o = all.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) {
                return o;
            }
        }
        return new JSONObject();
    }

    // ------------------------------------------------------------- 11 · رفيق الدعاء

    public static class W11Dua extends Gem {
        @Override
        RemoteViews build(Context c) {
            AwWidgets.init(c);
            SharedPreferences sp = prefs(c);
            int slot = sp.getInt("dua_idx", Calendar.getInstance().get(Calendar.HOUR_OF_DAY));
            JSONObject it = dhikrFor(c, period(), slot);
            String text = it.optString("text");
            float W = 250, H = 250;
            Bitmap bm = bmp(W, H);
            Canvas cv = begin(bm);
            card(cv, W, H, false);
            // arch header
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.4f);
            p.setColor(ACCENT);
            float ax = W / 2;
            cv.drawArc(new RectF(ax - 46, 10, ax + 46, 102), 180, 180, false, p);
            glow(cv, ax, 44, 60, ACCENT, 90);
            p.setStyle(Paint.Style.FILL);
            cv.drawPath(star(ax, 50, 18, 0.55f), p);
            txt(cv, "رفيق الدعاء", W - 26, 20, tp(serif(), 18, ACCENT, true), Layout.Alignment.ALIGN_NORMAL, 0);
            txt(cv, "m".equals(period()) ? "أذكار الصباح" : "أذكار المساء", 26, 26, tp(sans(), 10, DIM, false), Layout.Alignment.ALIGN_OPPOSITE, 0);
            divider(cv, 26, W - 26, 78, false);
            block(cv, text, W / 2 + (W - 64) / 2, 92, tp(serif(), 16, TEXT, false), W - 64, 5);
            int count = Math.max(1, it.optInt("count", 1));
            String src = (count > 1 ? AwWidgets.ar(count) + " مرات" : "مرة واحدة") + " · " + it.optString("source");
            txt(cv, src, W / 2, H - 92, tp(sans(), 10, DIM, false), Layout.Alignment.ALIGN_CENTER, W - 40);
            // buttons: نسخ · مشاركة · التالي
            float gap = (W - 48) / 3;
            String[] labels = {"نسخ", "مشاركة", "التالي"};
            for (int i = 0; i < 3; i++) {
                float bx1 = W - 24 - gap * i, bx0 = bx1 - gap + 10;
                p.setStyle(Paint.Style.FILL);
                p.setColor(mix(BOT, TOP, 0.4f));
                cv.drawRoundRect(new RectF(bx0, H - 56, bx1, H - 20), 14, 14, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.4f);
                p.setColor(EDGE);
                cv.drawRoundRect(new RectF(bx0, H - 56, bx1, H - 20), 14, 14, p);
                txt(cv, labels[i], (bx0 + bx1) / 2, H - 49, tp(sans(), 11, TEXT, false), Layout.Alignment.ALIGN_CENTER, 0);
            }
            RemoteViews r = views(c, R.layout.w_gem_b3, bm);
            Intent nx = new Intent().setClassName(c, getClass().getName()).setAction(ACT_NEXT);
            r.setOnClickPendingIntent(R.id.b3, PendingIntent.getBroadcast(c, 114, nx, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            Intent cp = new Intent().setClassName(c, getClass().getName()).setAction(ACT_COPY).putExtra("t", text);
            r.setOnClickPendingIntent(R.id.b1, PendingIntent.getBroadcast(c, 115, cp, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            Intent sh = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
            Intent ch = Intent.createChooser(sh, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            r.setOnClickPendingIntent(R.id.b2, PendingIntent.getActivity(c, 116, ch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            return r;
        }

        @Override
        void onAction(Context c, Intent i) {
            String a = i.getAction();
            if (ACT_NEXT.equals(a)) {
                SharedPreferences sp = prefs(c);
                sp.edit().putInt("dua_idx", sp.getInt("dua_idx",
                        Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) + 1).apply();
            } else if (ACT_COPY.equals(a)) {
                try {
                    android.content.ClipboardManager cm = (android.content.ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("dua", i.getStringExtra("t")));
                    Toast.makeText(c, "نُسخ الذكر", Toast.LENGTH_SHORT).show();
                } catch (Throwable e) {
                    // ignore
                }
            }
        }
    }

}
