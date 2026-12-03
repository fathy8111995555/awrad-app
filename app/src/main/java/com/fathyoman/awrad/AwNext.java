package com.fathyoman.awrad;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.RemoteViews;

/**
 * أداة «الصلاة القادمة»: اسم الصلاة، وقتها، وعدّاد تنازلي حي (Chronometer يحدّثه النظام بلا إيقاظ للتطبيق).
 * التحديث الفعلي مرة عند كل صلاة (منبّه واحد)، والأوقات من PrayerTimes (الهيئة المصرية) لمدينة الإعدادات.
 */
public class AwNext extends AppWidgetProvider {
    static final String ACT = "com.fathyoman.awrad.PN_TICK";
    static final String[] NAMES = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
    static final int GOLD = 0xFFE2C46C, DIM = 0xFF98B0A4;

    /** {index of next prayer in the 15 instants, instants}. */
    static RemoteViews build(Context c, boolean tall) {
        AwWidgets.init(c);
        long now = System.currentTimeMillis();
        long[] t = AwDial.instants();
        int ni = 0;
        for (int i = 0; i < t.length; i++) {
            if (t[i] > now) {
                ni = i;
                break;
            }
        }
        int cur = ni % 5;
        long next = t[ni];
        RemoteViews r = new RemoteViews(c.getPackageName(), tall ? R.layout.w_pn2 : R.layout.w_pn1);
        r.setTextViewText(R.id.t, "التالي  " + NAMES[cur]);
        r.setTextViewText(R.id.s, AwDial.fmt12(next));
        r.setInt(R.id.ic, "setColorFilter", GOLD);
        if (Build.VERSION.SDK_INT >= 24) {
            r.setChronometerCountDown(R.id.ch, true);
        }
        r.setChronometer(R.id.ch, SystemClock.elapsedRealtime() + (next - now), null, true);
        if (tall) {
            int day = ni / 5;
            int[] ids = {R.id.p0, R.id.p1, R.id.p2, R.id.p3, R.id.p4};
            for (int k = 0; k < 5; k++) {
                r.setTextViewText(ids[k], NAMES[k] + "\n" + AwDial.fmt12(t[day * 5 + k]));
                r.setTextColor(ids[k], k == cur ? GOLD : DIM);
            }
        }
        r.setOnClickPendingIntent(R.id.root, AwWidgets.openWeb(c, 50, "sidebarGo('plus');AWP.go('pray')"));
        arm(c, next);
        return r;
    }

    /** One alarm at the next prayer so the widget flips to the following one. */
    static void arm(Context c, long at) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            Intent i = new Intent(c, AwNext.class).setAction(ACT);
            PendingIntent pi = PendingIntent.getBroadcast(c, 51, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
            if (exact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at + 1500, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at + 1500, pi);
            }
        } catch (Throwable ignored) {
        }
    }

    static boolean tall(Context c, AppWidgetManager m, int id) {
        try {
            Bundle o = m.getAppWidgetOptions(id);
            return o != null && o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) >= 100;
        } catch (Throwable e) {
            return false;
        }
    }

    static void refreshAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, AwNext.class));
        for (int id : ids) {
            try {
                m.updateAppWidget(id, build(c, tall(c, m, id)));
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        refreshAll(c);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) {
        refreshAll(c);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        String a = i == null ? null : i.getAction();
        if (ACT.equals(a) || Intent.ACTION_TIME_CHANGED.equals(a) || "android.intent.action.TIME_SET".equals(a)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(a)) {
            refreshAll(c);
            PrayerNotif.update(c);
            return;
        }
        super.onReceive(c, i);
    }
}
