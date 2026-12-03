package com.fathyoman.awrad;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

/**
 * Prayer notifications (Fathy 34721648): a spoken / adhan / plain alert a
 * set number of minutes before each prayer, and the adhan at prayer time.
 * Everything is a setting. Alarms use the same exact-alarm approach as
 * HijriAlarm (inexact fallback when the permission is off).
 */
public final class PrayerAlerts {
    private PrayerAlerts() {
    }

    static final String PREF = "pralert";
    static final String ACTION = "com.fathyoman.awrad.PRAYER_ALERT";
    static final String[] NAMES = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
    /** sound types for the early alert */
    static final int T_SPOKEN = 0, T_ADHAN = 1, T_PLAIN = 2, T_SILENT = 3;
    /** audio streams */
    static final int S_ALARM = 0, S_MEDIA = 1, S_NOTIF = 2;

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(PREF, 0);
    }

    static boolean on(Context c) {
        return sp(c).getBoolean("on", false);
    }

    static boolean prayerOn(Context c, int k) {
        return sp(c).getBoolean("p" + k, false);
    }

    static int lead(Context c) {
        return sp(c).getInt("lead", 15);
    }

    static int type(Context c) {
        return sp(c).getInt("type", T_SPOKEN);
    }

    static final String SPK_DEFAULT = "اقتربت صلاة {الصلاة}. لا خير في أمر ضيع الصلاة";

    /** Editable spoken early-alert sentence ({الصلاة} = prayer name). Local TTS only. */
    static String spokenText(Context c, int k) {
        String t = sp(c).getString("spk", SPK_DEFAULT);
        if (t == null || t.trim().length() == 0) {
            t = SPK_DEFAULT;
        }
        return t.replace("{الصلاة}", NAMES[k < 0 || k > 4 ? 0 : k]);
    }

    static boolean early(Context c) {
        return sp(c).getBoolean("early", false);
    }

    static boolean post(Context c) {
        return sp(c).getBoolean("post", false);
    }

    static int postMin(Context c) {
        return sp(c).getInt("postmin", 15);
    }

    /** One hour after each prayer: "فتحي، انت صليت العصر؟" (Fathy, 40611804). */
    static boolean postHour(Context c) {
        return sp(c).getBoolean("posthr", false);
    }

    static boolean atTime(Context c) {
        return sp(c).getBoolean("attime", false);
    }

    static int stream(Context c) {
        return sp(c).getInt("stream", S_ALARM);
    }

    static String adhanUri(Context c, boolean fajr) {
        SharedPreferences p = sp(c);
        if (fajr) {
            String f = p.getString("adhan_fajr", "");
            if (f.length() > 0) {
                return f;
            }
            String v = AdhanSheet.uriOf(c, p.getString("adhan_v_fajr", ""));
            if (v.length() > 0) {
                return v;
            }
        }
        String g = p.getString("adhan", "");
        if (g.length() > 0) {
            return g;
        }
        return AdhanSheet.uriOf(c, p.getString("adhan_v", ""));
    }

    static PendingIntent pi(Context c, int code, int k, boolean pre, long ts, int flags) {
        Intent i = new Intent(c, PrayerAlertReceiver.class);
        i.setAction(ACTION);
        i.setData(Uri.parse("awpr://" + code));
        i.putExtra("k", k);
        i.putExtra("pre", pre);
        i.putExtra("post", code >= 20 && code < 40);
        i.putExtra("hr", code >= 40);
        i.putExtra("ts", ts);
        int f = flags;
        if (Build.VERSION.SDK_INT >= 23) {
            f |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(c, 7000 + code, i, f);
    }

    /** Cancels everything and arms the coming alerts (today + tomorrow). */
    public static synchronized void schedule(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) {
                return;
            }
            for (int code = 0; code < 50; code++) {
                PendingIntent p = pi(c, code, 0, false, 0, PendingIntent.FLAG_UPDATE_CURRENT);
                am.cancel(p);
                p.cancel();
            }
            if (!on(c)) {
                return;
            }
            AwWidgets.init(c);
            long[] t = AwDial.instants();
            long now = System.currentTimeMillis();
            boolean exact = HijriAlarm.canExact(c);
            int lead = lead(c);
            for (int d = 1; d <= 2; d++) {
                for (int k = 0; k < 5; k++) {
                    if (!prayerOn(c, k)) {
                        continue;
                    }
                    long at = t[d * 5 + k];
                    int code = (d - 1) * 10 + k * 2;
                    if (early(c) && lead > 0 && at - lead * 60000L > now) {
                        arm(am, pi(c, code, k, true, at, PendingIntent.FLAG_UPDATE_CURRENT), at - lead * 60000L, exact);
                    }
                    long pt = at + postMin(c) * 60000L;
                    if (post(c) && pt > now) {
                        arm(am, pi(c, 20 + (d - 1) * 5 + k, k, false, at, PendingIntent.FLAG_UPDATE_CURRENT), pt, exact);
                    }
                    long ht = at + 60 * 60000L;
                    if (postHour(c) && ht > now) {
                        arm(am, pi(c, 40 + (d - 1) * 5 + k, k, false, at, PendingIntent.FLAG_UPDATE_CURRENT), ht, exact);
                    }
                    if (atTime(c) && at > now) {
                        arm(am, pi(c, code + 1, k, false, at, PendingIntent.FLAG_UPDATE_CURRENT), at, exact);
                    }
                }
            }
        } catch (Throwable e) {
            Data.log("prayer alerts schedule: " + e);
        }
    }

    private static void arm(AlarmManager am, PendingIntent p, long ts, boolean exact) {
        if (Build.VERSION.SDK_INT >= 23) {
            if (exact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ts, p);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ts, p);
            }
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, ts, p);
        }
    }
}
