package com.fathyoman.awrad;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * «إرشاد» progress store (Fathy 42694639). Each stage unlocks when every task
 * of the previous stage reached its required number of distinct days; regular
 * users see only stages up to the current one, the rest are fully locked.
 * Check tasks record done dates; count tasks record per-day totals toward a
 * daily target. Admin overrides (stage title, quote text, task days/target)
 * layer on the bundled content; the admin can also jump manually without
 * touching the logs.
 */
final class Irshad {

    private Irshad() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("awrad_irshad", Context.MODE_PRIVATE);
    }

    // ------------------------------------------------------------ admin overrides

    static String title(Context c, int s) {
        String o = sp(c).getString("title_" + s, "");
        return o != null && o.trim().length() > 0 ? o.trim() : IrshadContent.stage(c, s).title;
    }

    static String quoteText(Context c, int s, int k) {
        String o = sp(c).getString("q_" + s + "_" + k, "");
        return o != null && o.trim().length() > 0 ? o.trim() : IrshadContent.stage(c, s).quotes[k].text;
    }

    static int taskDays(Context c, int s, int t) {
        int o = sp(c).getInt("tdays_" + s + "_" + t, -1);
        return o > 0 ? o : IrshadContent.stage(c, s).tasks[t].days;
    }

    static int taskTarget(Context c, int s, int t) {
        int o = sp(c).getInt("ttarget_" + s + "_" + t, -1);
        return o > 0 ? o : IrshadContent.stage(c, s).tasks[t].target;
    }

    static void put(Context c, String field, String v) {
        sp(c).edit().putString(field, v == null ? "" : v).apply();
    }

    static String override(Context c, String field) {
        String o = sp(c).getString(field, "");
        return o == null ? "" : o;
    }

    static void putInt(Context c, String field, int v) {
        sp(c).edit().putInt(field, v).apply();
    }

    // ------------------------------------------------------------ progress logs

    private static String today() {
        return new SimpleDateFormat("yyyy/MM/dd", Locale.US).format(new Date());
    }

    /** Done dates of a check task. */
    static JSONArray doneDates(Context c, int s, int t) {
        try {
            return new JSONArray(sp(c).getString("done_" + s + "_" + t, "[]"));
        } catch (Throwable e) {
            return new JSONArray();
        }
    }

    /** Marks a check task done today; returns the distinct-day count. */
    static int markDone(Context c, int s, int t) {
        JSONArray a = doneDates(c, s, t);
        String d = today();
        for (int k = 0; k < a.length(); k++) {
            if (d.equals(a.optString(k))) {
                return a.length();
            }
        }
        a.put(d);
        sp(c).edit().putString("done_" + s + "_" + t, a.toString()).apply();
        return a.length();
    }

    static boolean doneToday(Context c, int s, int t) {
        JSONArray a = doneDates(c, s, t);
        String d = today();
        for (int k = 0; k < a.length(); k++) {
            if (d.equals(a.optString(k))) {
                return true;
            }
        }
        return false;
    }

    static void unmarkToday(Context c, int s, int t) {
        JSONArray a = doneDates(c, s, t);
        JSONArray b = new JSONArray();
        String d = today();
        for (int k = 0; k < a.length(); k++) {
            String v = a.optString(k);
            if (!d.equals(v)) {
                b.put(v);
            }
        }
        sp(c).edit().putString("done_" + s + "_" + t, b.toString()).apply();
    }

    /** Per-day totals of a count task: {"yyyy/MM/dd": n}. */
    private static JSONObject dayCounts(Context c, int s, int t) {
        try {
            return new JSONObject(sp(c).getString("cnt_" + s + "_" + t, "{}"));
        } catch (Throwable e) {
            return new JSONObject();
        }
    }

    static int todayCount(Context c, int s, int t) {
        return dayCounts(c, s, t).optInt(today(), 0);
    }

    static int addCount(Context c, int s, int t, int n) {
        JSONObject o = dayCounts(c, s, t);
        String d = today();
        int now = o.optInt(d, 0) + Math.max(0, n);
        try {
            o.put(d, now);
            sp(c).edit().putString("cnt_" + s + "_" + t, o.toString()).apply();
        } catch (Throwable e) {
            Data.log("irshad count: " + e);
        }
        return now;
    }

    /** Days on which a count task reached its daily target. */
    static int qualifiedDays(Context c, int s, int t) {
        JSONObject o = dayCounts(c, s, t);
        int target = taskTarget(c, s, t);
        int n = 0;
        JSONArray keys = o.names();
        if (keys == null) {
            return 0;
        }
        for (int k = 0; k < keys.length(); k++) {
            if (o.optInt(keys.optString(k), 0) >= Math.max(1, target)) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------ progression

    static boolean taskDone(Context c, int s, int t) {
        IrshadContent.Task task = IrshadContent.stage(c, s).tasks[t];
        int need = taskDays(c, s, t);
        int have = task.count ? qualifiedDays(c, s, t) : doneDates(c, s, t).length();
        return have >= need;
    }

    static int taskHave(Context c, int s, int t) {
        IrshadContent.Task task = IrshadContent.stage(c, s).tasks[t];
        return task.count ? qualifiedDays(c, s, t) : doneDates(c, s, t).length();
    }

    static boolean stageDone(Context c, int s) {
        IrshadContent.Task[] tasks = IrshadContent.stage(c, s).tasks;
        for (int t = 0; t < tasks.length; t++) {
            if (!taskDone(c, s, t)) {
                return false;
            }
        }
        return tasks.length > 0;
    }

    /** First unfinished stage; the page resumes here. Admin jump overrides. */
    static int current(Context c) {
        int manual = sp(c).getInt("cur", -1);
        int n = IrshadContent.count(c);
        if (manual >= 0 && manual < n) {
            return manual;
        }
        for (int i = 0; i < n; i++) {
            if (!stageDone(c, i)) {
                return i;
            }
        }
        return Math.max(0, n - 1);
    }

    /** Admin-only manual jump; never touches the logs. */
    static void setCurrent(Context c, int i) {
        sp(c).edit().putInt("cur", i).apply();
    }

    static void clearCurrent(Context c) {
        sp(c).edit().remove("cur").apply();
    }

    /** Regular users: only stages up to the current one open; the rest are
     *  fully locked — no entry, no preview. */
    static boolean unlocked(Context c, int i) {
        return i <= current(c);
    }
}
