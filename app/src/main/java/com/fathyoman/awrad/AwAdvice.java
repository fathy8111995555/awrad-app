package com.fathyoman.awrad;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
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

import java.util.ArrayList;
import java.util.List;

/**
 * "نصيحة الشيخ" widget (Fathy's design 34706822). One entry per hour, taken
 * from the app's own shipped text only. Source: assets/advice.txt (one entry
 * per line) when it exists, otherwise the verse blocks of the page
 * "النصيحة" (a3333) which already ships in the app. Nothing is typed here.
 */
public class AwAdvice extends AppWidgetProvider {
    static final String ACT_TICK = "com.fathyoman.awrad.ADVICE_TICK";
    static final String ACT_COPY = "com.fathyoman.awrad.ADVICE_COPY";
    private static final int GOLD = 0xFFE9D39A, CREAM = 0xFFFFF6E0, MUTE = 0xFFB8CDB4, BLUE = 0xFFB9D0E8;

    /** Pages of the verse sections, in Fathy's order (35702039): with himself,
     *  with his sheikh (three wasl pages), with his brothers, conditions of
     *  the sheikhood. All read from the app's own text, never typed. */
    static final String[] VERSE_PAGES = {"wast6", "awlea2", "wasla3", "wasla4", "wast5", "tanm7"};
    static final int MAXC = 200;
    static List<String> cache;

    static List<String> entries(Context c) {
        if (cache != null) {
            return cache;
        }
        List<String> out = new ArrayList<>();
        try {
            // 1) every advice (nasiha) of the page "النصيحة", from the first one, each starting at its marker line
            String t = Data.text("a3333", 0);
            if (t != null) {
                StringBuilder cur = null;
                for (String l : t.split("\\n")) {
                    String s = l.replaceAll("[\\s\\u00A0]+", " ").trim();
                    if (l.indexOf('\uD83D') >= 0 && l.indexOf("\uD83D\uDFE2") >= 0) {
                        if (cur != null) {
                            addChunks(out, cur.toString());
                        }
                        cur = new StringBuilder();
                        s = s.replace("\uD83D\uDFE2", "").trim();
                    }
                    if (cur != null && s.length() > 0) {
                        cur.append(cur.length() > 0 ? " " : "").append(s);
                    }
                }
                if (cur != null) {
                    addChunks(out, cur.toString());
                }
            }
        } catch (Throwable e) {
            // keep what we have
        }
        // 2) verse sections: two verses (bayt) at a time, in order
        for (String pg : VERSE_PAGES) {
            try {
                List<String> bayts = bayts(Data.text(pg, 0));
                for (int i = 0; i < bayts.size(); i += 2) {
                    out.add(i + 1 < bayts.size() ? bayts.get(i) + "\n" + bayts.get(i + 1) : bayts.get(i));
                }
            } catch (Throwable e) {
                // skip page
            }
        }
        cache = out;
        return out;
    }

    /** one verse = its two halves: either two source lines (second one indented) or one line. */
    static List<String> bayts(String t) {
        List<String> r = new ArrayList<>();
        if (t == null) {
            return r;
        }
        String prev = null;
        for (String l : t.split("\\n")) {
            String s = l.replaceAll("[\\s\\u00A0]+", " ").trim();
            if (s.length() == 0) {
                continue;
            }
            int lead = 0;
            while (lead < l.length() && (l.charAt(lead) == ' ' || l.charAt(lead) == '\u00A0')) {
                lead++;
            }
            boolean head = s.startsWith("#") || s.indexOf('_') >= 0 || s.startsWith("من ديوان") || s.startsWith("الوصل")
                    || s.startsWith("تتمة") || s.startsWith("أداب") || s.startsWith("اداب") || s.startsWith("آداب")
                    || s.replaceAll("[0-9]", "").length() == 0;
            if (head) {
                continue;
            }
            if (lead >= 8 && prev != null) {
                r.add(prev + "   " + s);
                prev = null;
            } else {
                if (prev != null) {
                    r.add(prev);
                }
                prev = s;
            }
        }
        if (prev != null) {
            r.add(prev);
        }
        return r;
    }

    /** a long advice is cut at its own punctuation into consecutive parts so each part fits the card. */
    static void addChunks(List<String> out, String s) {
        s = s.trim();
        while (s.length() > MAXC) {
            int cut = -1;
            for (int i = MAXC; i > MAXC * 6 / 10; i--) {
                char ch = s.charAt(i - 1);
                if (ch == '\u060C' || ch == '.' || ch == ':' || ch == '\u061F') {
                    cut = i;
                    break;
                }
            }
            if (cut < 0) {
                cut = s.lastIndexOf(' ', MAXC);
                if (cut < 1) {
                    cut = MAXC;
                }
            }
            out.add(s.substring(0, cut).trim());
            s = s.substring(cut).trim();
        }
        if (s.length() > 0) {
            out.add(s);
        }
    }

    static RemoteViews build(Context c) {
        AwWidgets.init(c);
        List<String> list = entries(c);
        long now = System.currentTimeMillis();
        long hour = now / 3600000L;
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        long local = now + tz.getOffset(now);
        long hr = local / 3600000L;
        int n = Math.max(1, list.size());
        int idx = (int) (hr % n);
        String text = list.isEmpty() ? "" : list.get(idx);
        int minsLeft = (int) (60 - ((local / 60000L) % 60));
        float frac = ((local / 60000L) % 60) / 60f;
        Bitmap bm = render(text, idx + 1, n, minsLeft, frac);
        RemoteViews r = new RemoteViews(c.getPackageName(), R.layout.w_advice);
        r.setImageViewBitmap(R.id.bg, bm);
        r.setOnClickPendingIntent(R.id.root, AwWidgets.openWeb(c, 33, "sidebarGo('plus')"));
        Intent cp = new Intent().setClassName(c, "com.fathyoman.awrad.AwAdvice").setAction(ACT_COPY);
        cp.putExtra("t", text);
        r.setOnClickPendingIntent(R.id.cp, PendingIntent.getBroadcast(c, 34, cp, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        Intent sh = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
        Intent ch = Intent.createChooser(sh, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        r.setOnClickPendingIntent(R.id.sh, PendingIntent.getActivity(c, 35, ch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return r;
    }

    static Bitmap render(String text, int k, int n, int minsLeft, float frac) {
        final float W = 370, H = 250, sc = 2f;
        Bitmap bm = Bitmap.createBitmap((int) (W * sc), (int) (H * sc), Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        cv.scale(sc, sc);
        Typeface serif = Data.typeface();
        Typeface sans = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        RectF box = new RectF(0, 0, W, H);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0, 0, W, H, new int[]{0xFF3F5B45, 0xFF2D4533, 0xFF223727}, new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP));
        cv.drawRoundRect(box, 30, 30, bg);
        // faint watermark: nested diamonds + circle behind the text
        Paint w = new Paint(Paint.ANTI_ALIAS_FLAG);
        w.setStyle(Paint.Style.STROKE);
        w.setStrokeWidth(1f);
        w.setColor(0x1CFFFFFF);
        cv.drawCircle(W / 2, 128, 62, w);
        for (int i = 0; i < 2; i++) {
            cv.save();
            cv.rotate(45 * i, W / 2, 128);
            cv.drawRect(W / 2 - 52, 128 - 52, W / 2 + 52, 128 + 52, w);
            cv.restore();
        }
        Paint fr = new Paint(Paint.ANTI_ALIAS_FLAG);
        fr.setStyle(Paint.Style.STROKE);
        fr.setStrokeWidth(2f);
        fr.setColor(0xFFC9B27A);
        cv.drawRoundRect(new RectF(1.5f, 1.5f, W - 1.5f, H - 1.5f), 29, 29, fr);
        // header: emblem (right), title, subtitle, counter pill (left)
        Paint em = new Paint(Paint.ANTI_ALIAS_FLAG);
        em.setStyle(Paint.Style.STROKE);
        em.setStrokeWidth(1.4f);
        em.setColor(GOLD);
        float ex = W - 36, ey = 42;
        cv.save();
        cv.rotate(45, ex, ey);
        cv.drawRect(ex - 17, ey - 17, ex + 17, ey + 17, em);
        cv.drawRect(ex - 13, ey - 13, ex + 13, ey + 13, em);
        cv.restore();
        AwDial.star(cv, ex, ey);
        TextPaint t1 = AwDial.tp(serif, 20, CREAM, true);
        String title = "نصيحة الشيخ";
        float tw = t1.measureText(title);
        AwDial.txt(cv, title, W - 70, 14, t1, Layout.Alignment.ALIGN_OPPOSITE, tw + 6);
        TextPaint t2 = AwDial.tp(sans, 11.5f, MUTE, false);
        String sub = "تتجدد كل ساعة";
        float sw = t2.measureText(sub);
        AwDial.txt(cv, sub, W - 88, 41, t2, Layout.Alignment.ALIGN_OPPOSITE, sw + 6);
        Paint pill = new Paint(Paint.ANTI_ALIAS_FLAG);
        pill.setColor(0x26FFFFFF);
        cv.drawRoundRect(new RectF(12, 25, 67, 55), 15, 15, pill);
        pill.setStyle(Paint.Style.STROKE);
        pill.setStrokeWidth(1f);
        pill.setColor(0x66C9B27A);
        cv.drawRoundRect(new RectF(12, 25, 67, 55), 15, 15, pill);
        TextPaint cp = AwDial.tp(sans, 12, GOLD, true);
        String cnt = AwWidgets.ar2(k + " / " + n);
        float cw = cp.measureText(cnt);
        AwDial.txt(cv, cnt, 39.5f + cw / 2, 32, cp, Layout.Alignment.ALIGN_CENTER, cw + 4);
        // divider with a centre star
        Paint dl = new Paint(Paint.ANTI_ALIAS_FLAG);
        dl.setColor(0x66C9B27A);
        dl.setStrokeWidth(1f);
        cv.drawLine(12, 85, W / 2 - 10, 85, dl);
        cv.drawLine(W / 2 + 10, 85, W - 12, 85, dl);
        AwDial.star(cv, W / 2, 85);
        // advice text, fitted into the middle band
        float size = 22;
        StaticLayout sl = null;
        for (; size >= 11; size -= 1) {
            TextPaint p = AwDial.tp(serif, size, CREAM, false);
            sl = layout(text, p, (int) (W - 44));
            if (sl.getHeight() <= 92 && (sl.getLineCount() <= 4 || size <= 15)) {
                break;
            }
        }
        if (sl != null) {
            cv.save();
            cv.translate(22, 100 + (92 - sl.getHeight()) / 2f);
            sl.draw(cv);
            cv.restore();
        }
        // footer: share + copy circles, progress bar, next text
        Paint ci = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 0; i < 2; i++) {
            float cx = 27 + 40 * i, cy = 219;
            ci.setStyle(Paint.Style.FILL);
            ci.setColor(0x26FFFFFF);
            cv.drawRoundRect(new RectF(cx - 15, cy - 15, cx + 15, cy + 15), 12, 12, ci);
            ci.setStyle(Paint.Style.STROKE);
            ci.setStrokeWidth(1f);
            ci.setColor(0x66C9B27A);
            cv.drawRoundRect(new RectF(cx - 15, cy - 15, cx + 15, cy + 15), 12, 12, ci);
            Paint ic = new Paint(Paint.ANTI_ALIAS_FLAG);
            ic.setColor(GOLD);
            ic.setStyle(Paint.Style.STROKE);
            ic.setStrokeWidth(1.6f);
            ic.setStrokeJoin(Paint.Join.ROUND);
            if (i == 0) { // share: three nodes
                ic.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx - 5, cy, 2.4f, ic);
                cv.drawCircle(cx + 5, cy - 5.5f, 2.4f, ic);
                cv.drawCircle(cx + 5, cy + 5.5f, 2.4f, ic);
                ic.setStyle(Paint.Style.STROKE);
                cv.drawLine(cx - 5, cy, cx + 5, cy - 5.5f, ic);
                cv.drawLine(cx - 5, cy, cx + 5, cy + 5.5f, ic);
            } else { // copy: two sheets
                cv.drawRoundRect(new RectF(cx - 3, cy - 6, cx + 6, cy + 5), 2, 2, ic);
                cv.drawRoundRect(new RectF(cx - 6, cy - 3, cx + 3, cy + 7), 2, 2, ic);
            }
        }
        Paint tr = new Paint(Paint.ANTI_ALIAS_FLAG);
        tr.setColor(0x2EFFFFFF);
        RectF track = new RectF(92, 217, 207, 221);
        cv.drawRoundRect(track, 2, 2, tr);
        Paint fl = new Paint(Paint.ANTI_ALIAS_FLAG);
        float fx = 207 - 115 * Math.max(0.05f, frac);
        fl.setShader(new LinearGradient(fx, 0, 207, 0, 0xFFFFF0C8, 0xFFC9A24A, Shader.TileMode.CLAMP));
        cv.drawRoundRect(new RectF(fx, 217, 207, 221), 2, 2, fl);
        TextPaint nx = AwDial.tp(sans, 12, BLUE, false);
        String nt = AwWidgets.ar2("النصيحة التالية بعد " + minsLeft + " دقيقة");
        float nw = nx.measureText(nt);
        AwDial.txt(cv, nt, W - 22, 211, nx, Layout.Alignment.ALIGN_OPPOSITE, nw + 6);
        return bm;
    }

    private static StaticLayout layout(String s, TextPaint p, int w) {
        if (Build.VERSION.SDK_INT >= 23) {
            return StaticLayout.Builder.obtain(s, 0, s.length(), p, w).setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setTextDirection(android.text.TextDirectionHeuristics.RTL).setIncludePad(false)
                    .setLineSpacing(0, 1.25f).build();
        }
        return new StaticLayout(s, p, w, Layout.Alignment.ALIGN_CENTER, 1.25f, 0f, false);
    }

    static void schedule(Context c, boolean on) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent().setClassName(c, "com.fathyoman.awrad.AwAdvice").setAction(ACT_TICK);
        PendingIntent pi = PendingIntent.getBroadcast(c, 41, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (on) {
            am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 600000L, 600000L, pi);
        } else {
            am.cancel(pi);
        }
    }

    static void refreshAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, AwAdvice.class))) {
            try {
                m.updateAppWidget(id, build(c));
            } catch (Throwable e) {
                // keep last good
            }
        }
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) {
            try {
                m.updateAppWidget(id, build(c));
            } catch (Throwable e) {
                // keep last good
            }
        }
    }

    @Override
    public void onEnabled(Context c) {
        schedule(c, true);
    }

    @Override
    public void onDisabled(Context c) {
        schedule(c, false);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (ACT_TICK.equals(a)) {
            refreshAll(c);
            return;
        }
        if (ACT_COPY.equals(a)) {
            try {
                ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("advice", i.getStringExtra("t")));
                Toast.makeText(c, "تم النسخ", Toast.LENGTH_SHORT).show();
            } catch (Throwable e) {
                // ignore
            }
            return;
        }
        super.onReceive(c, i);
    }
}
