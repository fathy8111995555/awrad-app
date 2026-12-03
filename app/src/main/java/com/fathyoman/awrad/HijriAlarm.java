package com.fathyoman.awrad;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

/** Real (system) alarms for the Hijri occasion reminders set in the tools page.
 *  The page sends the full list of upcoming reminders [{id, ts, title, text}]; each one is armed
 *  with AlarmManager and posts a notification even when the app is closed. Re-armed after reboot. */
public class HijriAlarm {

    static final String PREF = "hjalarms";
    static final String ACTION = "com.fathyoman.awrad.HIJRI_ALARM";
    static final int MAX = 60;

    private static PendingIntent pi(Context c, String id, String title, String text, long ts, int flags) {
        Intent i = new Intent(c, HijriAlarmReceiver.class);
        i.setAction(ACTION);
        i.setData(Uri.parse("awhj://" + Uri.encode(id)));
        i.putExtra("id", id);
        i.putExtra("title", title);
        i.putExtra("text", text);
        i.putExtra("ts", ts);
        int f = flags;
        if (Build.VERSION.SDK_INT >= 23) {
            f |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(c, id.hashCode(), i, f);
    }

    public static boolean canExact(Context c) {
        if (Build.VERSION.SDK_INT < 31) {
            return true;
        }
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        return am != null && am.canScheduleExactAlarms();
    }

    /** Replaces every armed Hijri alarm with the list in json. Returns "exact" or "inexact". */
    public static synchronized String set(Context c, String json) {
        try {
            cancelAll(c);
            c.getSharedPreferences(PREF, 0).edit().putString("list", json == null ? "[]" : json).apply();
            return arm(c);
        } catch (Throwable e) {
            Data.log("hijri alarm set: " + e);
            return "error";
        }
    }

    public static synchronized void rescheduleAll(Context c) {
        try {
            arm(c);
        } catch (Throwable e) {
            Data.log("hijri alarm resched: " + e);
        }
    }

    private static void cancelAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        String old = c.getSharedPreferences(PREF, 0).getString("list", "[]");
        try {
            JSONArray a = new JSONArray(old);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                PendingIntent p = pi(c, o.getString("id"), "", "", 0, PendingIntent.FLAG_UPDATE_CURRENT);
                if (am != null) {
                    am.cancel(p);
                }
                p.cancel();
            }
        } catch (Throwable ignored) {
        }
    }

    private static String arm(Context c) throws Exception {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return "error";
        }
        JSONArray a = new JSONArray(c.getSharedPreferences(PREF, 0).getString("list", "[]"));
        long now = System.currentTimeMillis();
        boolean exact = canExact(c);
        int n = 0;
        for (int i = 0; i < a.length() && n < MAX; i++) {
            JSONObject o = a.getJSONObject(i);
            long ts = o.getLong("ts");
            if (ts <= now) {
                continue;
            }
            PendingIntent p = pi(c, o.getString("id"), o.optString("title", ""), o.optString("text", ""), ts,
                    PendingIntent.FLAG_UPDATE_CURRENT);
            if (Build.VERSION.SDK_INT >= 23) {
                if (exact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ts, p);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ts, p);
                }
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, ts, p);
            }
            n++;
        }
        return exact ? "exact" : "inexact";
    }
}
