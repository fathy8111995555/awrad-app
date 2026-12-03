package com.fathyoman.awrad;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Consent flow for NEW read-aloud audio. The audio index (awrad-audio index.json) already lists every page
 * with its size and version. A page counts as "new" when it is listed, not on the phone, and was not answered
 * before (key id@version). The first scan only records what exists today, so nobody gets asked about the
 * whole library. Nothing downloads without the user's yes; "no" keeps the page's own speaker button working.
 */
final class NarrNew {

    private static final String PREF = "awrad";

    private NarrNew() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    private static String key(String id, JSONObject e) {
        return id + "@" + (e == null ? 1 : e.optInt("v", 1));
    }

    private static java.util.Set<String> acked(Context c) {
        java.util.HashSet<String> s = new java.util.HashSet<String>();
        try {
            JSONArray a = new JSONArray(sp(c).getString("narr_ack", "[]"));
            for (int i = 0; i < a.length(); i++) {
                s.add(a.optString(i));
            }
        } catch (Throwable ignored) {
        }
        return s;
    }

    private static void saveAcked(Context c, java.util.Set<String> s) {
        JSONArray a = new JSONArray();
        for (String k : s) {
            a.put(k);
        }
        sp(c).edit().putString("narr_ack", a.toString()).apply();
    }

    /** Blocking. Refreshes the index and returns the ids waiting for the user's answer. */
    static List<String> scan(Context c) {
        Narr.refreshIndexBlocking(c);
        JSONObject ix = Narr.index(c);
        JSONObject pages = ix == null ? null : ix.optJSONObject("pages");
        List<String> out = new ArrayList<String>();
        if (pages == null) {
            return out;
        }
        java.util.Set<String> ack = acked(c);
        boolean first = !sp(c).getBoolean("narr_init", false);
        Iterator<String> it = pages.keys();
        boolean changed = false;
        while (it.hasNext()) {
            String id = it.next();
            JSONObject e = pages.optJSONObject(id);
            String k = key(id, e);
            if (first) {
                ack.add(k);
                changed = true;
                continue;
            }
            if (!ack.contains(k) && !Narr.downloaded(c, id)) {
                out.add(id);
            }
        }
        if (first) {
            sp(c).edit().putBoolean("narr_init", true).apply();
        }
        if (changed) {
            saveAcked(c, ack);
        }
        JSONArray pend = new JSONArray();
        for (String id : out) {
            pend.put(id);
        }
        sp(c).edit().putString("narr_pending", pend.toString()).apply();
        return out;
    }

    /** Pending ids from the last scan that are still not answered or downloaded. */
    static List<String> pending(Context c) {
        List<String> out = new ArrayList<String>();
        try {
            JSONArray a = new JSONArray(sp(c).getString("narr_pending", "[]"));
            java.util.Set<String> ack = acked(c);
            for (int i = 0; i < a.length(); i++) {
                String id = a.optString(i);
                JSONObject e = Narr.entry(c, id);
                if (e != null && !ack.contains(key(id, e)) && !Narr.downloaded(c, id)) {
                    out.add(id);
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /** Marks the pages as answered (yes or no) so they are not asked about again. */
    static void answer(Context c, List<String> ids) {
        java.util.Set<String> ack = acked(c);
        for (String id : ids) {
            ack.add(key(id, Narr.entry(c, id)));
        }
        saveAcked(c, ack);
        sp(c).edit().putString("narr_pending", "[]").apply();
    }

    /** One notification per new set of pages. */
    static void notifyIfNew(Context c, List<String> ids) {
        if (ids.isEmpty()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            sb.append(key(id, Narr.entry(c, id))).append(',');
        }
        String sig = Integer.toHexString(sb.toString().hashCode());
        if (sig.equals(sp(c).getString("narr_notified", ""))) {
            return;
        }
        sp(c).edit().putString("narr_notified", sig).apply();
        UpdateJob.notifyNarr(c, "أُضيف صوت جديد لبعض الأوراد، حجم التحديث "
                + Narr.size(Narr.missingBytesIn(c, ids)) + ". اضغط لتوافق على التنزيل أو ترفض");
    }

    /** Dialog with the size and approve / decline. Safe to call whenever an activity is up. */
    static void ask(final Activity a) {
        final List<String> ids = pending(a);
        if (ids.isEmpty() || a.isFinishing()) {
            return;
        }
        final long bytes = Narr.missingBytesIn(a, ids);
        new ImgBuilder(a)
                .setTitle("صوت جديد")
                .setMessage("أُضيف صوت جديد لـ " + ids.size() + " من الأوراد. حجم التحديث " + Narr.size(bytes)
                        + ". هل توافق على تنزيل الصوت الجديد؟\n(لو رفضت يبقى زر السماعة في كل صفحة لتنزيل صوتها وقت ما تحب)")
                .setPositiveButton("موافق", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        approve(a, ids, bytes);
                    }
                })
                .setNegativeButton("رفض", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        answer(a, ids);
                    }
                })
                .show();
    }

    private static void approve(final Activity a, final List<String> ids, long bytes) {
        if (!UpdateJob.onWifi(a) && !UpdateJob.autoData(a)) {
            new ImgBuilder(a)
                    .setMessage("أنت على بيانات الجوال والتنزيل بالبيانات غير مفعّل في الإعدادات. تنزّل الآن ("
                            + Narr.size(bytes) + ") بالبيانات؟")
                    .setPositiveButton("نعم، نزّل", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            start(a, ids);
                        }
                    })
                    .setNegativeButton("لاحقًا على الواي فاي", null)
                    .show();
            return;
        }
        start(a, ids);
    }

    private static void start(Activity a, List<String> ids) {
        answer(a, ids);
        NarrService.startDownloadIds(a, ids);
        android.widget.Toast.makeText(a, "بدأ تنزيل الصوت الجديد في الخلفية", android.widget.Toast.LENGTH_LONG).show();
    }
}
